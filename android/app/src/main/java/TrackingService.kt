package fr.rayane.tpmmistral

import android.app.*
import android.content.Intent
import android.content.pm.ServiceInfo
import android.location.*
import android.os.*
import java.time.LocalDate
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.time.ZonedDateTime
import java.util.concurrent.Executors

// All session changes and callbacks run on the main looper. Neither a map
// nor an Activity is needed to continue after removal from Recents.
class TrackingService:Service(),LocationListener {
    inner class Local:Binder() { val service get()=this@TrackingService }
    override fun onBind(intent:Intent)=Local()
    override fun onStartCommand(intent:Intent?,flags:Int,startId:Int):Int {
        if(intent?.action=="stop" || guide==null) finish()
        return START_NOT_STICKY
    }
    private val timer=Handler(Looper.getMainLooper())
    private val io=Executors.newFixedThreadPool(3)
    private val planner=Executors.newSingleThreadExecutor()
    private val gps by lazy { getSystemService(LocationManager::class.java) }
    private val notifications by lazy { getSystemService(NotificationManager::class.java) }
    private val positions=PositionFeed()
    private var foreground=false
    private var previousText=""
    private var observer:(()->Unit)?=null
    private var epoch=0
    private var revision=0
    private var errors=0
    private var lastChoiceAt=0L
    private var lastStage=-1
    private var lastNext:Int?=null
    private var lastPulse=-1
    private var live=Timetable()
    private var disrupted=emptySet<String>()
    private lateinit var options:Options
    lateinit var net:Network
        private set
    lateinit var day:LocalDate
        private set
    var guide:Guidance?=null
        private set
    var bus:Car?=null
        private set
    var point:Stop?=null
        private set
    var accuracy=0f
        private set
    var bearing:Double?=null
        private set
    var cue:Cue?=null
        private set
    var choices=listOf<Choice>()
        private set
    var calculating=false
        private set
    var status="Recherche de votre position…"
        private set
    val time:Int get() {
        val now=ZonedDateTime.now(paris)
        return now.toLocalTime().toSecondOfDay()+86400*(now.toLocalDate().toEpochDay()-day.toEpochDay()).toInt()
    }
    val condition get()=cue?.let { guide?.condition(it,live,disrupted) }
    val suggestion get():String? {
        val state=condition?:return null
        val better=choices.filterNot { it.disrupted }.minOfOrNull { it.plan.arrival }
        return state.reason?:better?.takeIf { it<=state.arrival-60 }?.let { "Gagnez ${minutes(state.arrival-it)}" }
    }
    private val measuredAt=DateTimeFormatter.ofPattern("HH:mm:ss").withZone(paris)
    val source get():String {
        bus?.let { return "Mesure à ${measuredAt.format(Instant.ofEpochSecond(it.time))}" }
        val g=guide?:return ""
        val leg=g.stages.drop(g.index).firstNotNullOfOrNull { it.ride }?:return ""
        return if(leg.trip.id in live.revised) "Horaire actualisé" else "Horaire théorique"
    }

    override fun onCreate() {
        super.onCreate()
        notifications.createNotificationChannel(NotificationChannel("guidance","Suivi en cours",
            NotificationManager.IMPORTANCE_DEFAULT).apply {
            setSound(null,null)
            enableVibration(false)
            lockscreenVisibility=Notification.VISIBILITY_PUBLIC
        })
    }

    // A regular started + bound service while visible. Promote synchronously
    // in onPause, while the app still has while-in-use location access.
    fun attach(callback:()->Unit) {
        observer=callback
        if(foreground) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            foreground=false
            previousText=""
        }
        callback()
    }
    fun detach(callback:()->Unit) {
        if(observer!==callback) return
        observer=null
        if(guide==null) return
        try {
            val type=when {
                bus==null -> ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
                Build.VERSION.SDK_INT>=34 -> ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                else -> 0
            }
            val n=notification()
            if(Build.VERSION.SDK_INT>=29) startForeground(13,n,type) else startForeground(13,n)
            foreground=true
        } catch(e:RuntimeException) {
            android.util.Log.w("Suivi","Suivi en arrière-plan indisponible",e)
            android.widget.Toast.makeText(this,"Suivi interrompu par Android. Vérifiez les autorisations.",android.widget.Toast.LENGTH_LONG).show()
            finish()
        }
    }

    fun begin(network:Network,g:Guidance,date:LocalDate,settings:Options,vehicle:Car?=null) {
        clear()
        startService(Intent(this,TrackingService::class.java))
        net=network
        guide=g
        day=date
        options=settings
        bus=vehicle
        status="Recherche de votre position…"
        if(vehicle==null) {
            try {
                gps.requestLocationUpdates(LocationManager.GPS_PROVIDER,1500L,0f,this)
                timer.postDelayed(lost,20000)
            } catch(e:SecurityException) { finish(); return }
        } else {
            acceptBus(vehicle)
            timer.postDelayed(pollBus,5000)
        }
        if(g.plan.legs.isNotEmpty()) refresh.run()
        publish()
    }
    private fun clear() {
        epoch++
        revision++
        timer.removeCallbacksAndMessages(null)
        gps.removeUpdates(this)
        guide=null
        bus=null
        cue=null
        point=null
        bearing=null
        choices=emptyList()
        live=Timetable()
        disrupted=emptySet()
        lastStage=-1
        lastPulse=-1
        errors=0
        calculating=false
        previousText=""
    }
    private fun finish() {
        clear()
        if(foreground) stopForeground(STOP_FOREGROUND_REMOVE)
        foreground=false
        stopSelf()
        observer?.invoke()
    }
    fun stop()=finish()
    override fun onDestroy() {
        clear()
        observer=null
        io.shutdownNow()
        planner.shutdownNow()
        super.onDestroy()
    }

    private val lost=Runnable {
        pause(if(bus==null) "GPS indisponible · suivi en pause" else "Bus sans mesure récente · suivi en pause")
    }
    private fun pause(message:String) {
        if(guide==null || cue?.done==true) return
        status=message
        point=null
        cue=null
        choices=emptyList()
        revision++
        calculating=false
        lastStage=-1
        publish()
    }
    override fun onProviderDisabled(provider:String)=pause("Localisation désactivée · suivi en pause")
    override fun onProviderEnabled(provider:String) {}
    @Suppress("OVERRIDE_DEPRECATION")
    override fun onStatusChanged(provider:String,status:Int,extras:Bundle?) {}
    override fun onLocationChanged(l:Location) {
        if(bus!=null || guide==null || SystemClock.elapsedRealtimeNanos()-l.elapsedRealtimeNanos>15000000000L) return
        if(!l.hasAccuracy() || l.accuracy>45) { pause("Position imprécise · suivi en pause"); return }
        timer.removeCallbacks(lost)
        timer.postDelayed(lost,20000)
        bearing=if(l.hasBearing() && l.speed>=.65f && (!l.hasBearingAccuracy() || l.bearingAccuracyDegrees<=35))
            l.bearing.toDouble() else null
        accuracy=l.accuracy
        progress(Stop("","Ma position",l.latitude,l.longitude))
    }
    private fun acceptBus(car:Car) {
        val age=car.age(System.currentTimeMillis()/1000)
        if(!car.visible(System.currentTimeMillis()/1000)) { lost.run(); return }
        val previous=bus
        bus=car
        timer.removeCallbacks(lost)
        timer.postDelayed(lost,(61-age)*1000)
        accuracy=0f
        // Never trigger an alert from the extrapolated icon position.
        val g=guide?:return
        val target=g.plan.legs.single().to
        val crossed=previous!=null && car.passedStop(previous,target)
        progress(if(crossed) target.stop else car.measured.point)
    }
    private val pollBus:Runnable=object:Runnable {
        override fun run() {
            val car=bus?:return
            val g=guide?:return
            val network=net
            val started=SystemClock.elapsedRealtime()
            io.execute {
                val rows=positions.read()
                val now=System.currentTimeMillis()/1000
                val match=rows?.let { network.fleet(it,g.tracks,listOf(car),now) }
                    ?.firstOrNull { it.key==car.key && it.trip==car.trip && it.route==car.route }
                timer.post {
                    if(guide!==g || cue?.done==true) return@post
                    errors=if(rows==null) minOf(5,errors+1) else 0
                    if(match!=null && match.time>car.time) acceptBus(match)
                    if(cue?.done!=true) timer.postDelayed(this,pollDelay(errors,SystemClock.elapsedRealtime()-started,positions.minimum))
                }
            }
        }
    }
    private fun progress(p:Stop) {
        val g=guide?:return
        if(cue?.done==true) return
        point=p
        val raw=g.update(p,time,live)
        val c=when {
            bus==null -> raw
            raw.done -> raw.copy(title="Bus ${bus?.line} · arrêt atteint")
            raw.remaining>0 && !raw.alighting -> raw.copy(title="Bus ${bus?.line} vers ${g.destination.name}")
            else -> raw
        }
        cue=c
        if(c.warning!=null && lastPulse!=g.index) {
            lastPulse=g.index
            getSystemService(Vibrator::class.java).vibrate(VibrationEffect.createWaveform(longArrayOf(0,320,160,320),-1))
        }
        if(c.done) {
            gps.removeUpdates(this)
            timer.removeCallbacksAndMessages(null)
            revision++
            choices=emptyList()
            timer.postDelayed({finish()},15000)
        } else if(lastStage!=g.index || lastNext!=c.nextStop?.seq || SystemClock.elapsedRealtime()-lastChoiceAt>=60000) {
            lastStage=g.index
            lastNext=c.nextStop?.seq
            recalculate()
        }
        publish()
    }
    private val refresh:Runnable=object:Runnable {
        override fun run() {
            val id=epoch
            val network=net
            val date=day
            timer.postDelayed(this,30000)
            io.execute {
                val rows=feed(UPDATES)
                val table=network.timetable(rows.orEmpty(),date,System.currentTimeMillis()/1000)
                timer.post {
                    if(id==epoch && cue?.done!=true) {
                        live=table
                        // A skipped stop or cancellation changes the instruction
                        // even if the tracked vehicle has not moved.
                        point?.let { progress(it) }
                        recalculate()
                        publish()
                    }
                }
            }
            io.execute {
                val lines=feed(ALERTS)?.let { network.notices(it,System.currentTimeMillis()/1000) }
                    .orEmpty().flatMap { it.lines }.toSet()
                timer.post {
                    if(id==epoch && cue?.done!=true && lines!=disrupted) {
                        disrupted=lines
                        recalculate()
                        publish()
                    }
                }
            }
        }
    }

    fun recalculate() {
        val g=guide?:return
        val p=point?:return
        val c=cue?:return
        if(c.done || g.plan.legs.isEmpty()) return
        val id=++revision
        val network=net
        val date=day
        val now=time
        val prefs=options
        val alerts=disrupted
        val timetable=live
        // Snapshot the remaining stages on the main thread.
        val stage=g.index
        choices=emptyList()
        calculating=true
        lastChoiceAt=SystemClock.elapsedRealtime()
        planner.execute {
            val result=network.alternatives(g,c,p,date,now,prefs,alerts,timetable,stage)
            timer.post {
                if(id!=revision || g!==guide) return@post
                calculating=false
                choices=result
                publish()
            }
        }
    }
    fun choose(choice:Choice):Boolean {
        val g=guide?:return false
        val first=choice.plan.legs[if(choice.aboard) 1 else 0]
        if(choice !in choices || first.from.dep<time+choice.plan.before ||
            choice.aboard && first.from.dep<time+120+choice.plan.change) return false
        val revised=Guidance(choice.plan,choice.origin,g.destination,net.lines,g.tracks)
        if(choice.aboard) revised.aboard()
        val p=point?:return false
        if(!choice.aboard && p.distance(choice.origin)>75) { recalculate(); return false }
        if(bus!=null) {
            // The user explicitly switched to GPS for the connection.
            begin(net,revised,day,options)
        } else {
            guide=revised
            lastStage=-1
            lastPulse=-1
            progress(p)
        }
        return true
    }

    private fun content():Pair<String,String> {
        val c=cue?:return status to "Reprendre le suivi"
        if(c.done) return c.title to c.detail
        val eta=condition?.arrival?:c.eta
        val hint=suggestion?.let { if(choices.isEmpty()) it else "$it · alternatives" }
        val ride=guide?.let { it.stages.getOrNull(it.index)?.ride }
        val stop=c.alighting && "STOP" in c.title
        val title=when {
            stop -> "Appuyez sur STOP"
            c.alighting -> c.title
            c.remaining>0 -> "${bus?.let { "Bus ${it.line}" }?:c.title} · ${c.remaining} arrêt${if(c.remaining>1) "s" else ""}"
            else -> c.title
        }
        val detail=when {
            stop -> "Descendez à ${ride?.to?.stop?.name} · prochain arrêt"
            c.remaining>0 && c.nextStop!=null && ride!=null && !c.alighting ->
                "Prochain arrêt · ${c.nextStop.stop.name} · Descente · ${ride.to.stop.name}"
            else -> c.detail
        }
        return title to listOfNotNull(detail,hint,"Arrivée ${clock(eta)}",source.takeIf { it.isNotBlank() }).joinToString(" · ")
    }
    private fun notification():Notification {
        val (title,text)=content()
        previousText=title+text
        val flags=PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        val open=PendingIntent.getActivity(this,0,Intent(this,MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),flags)
        val stop=PendingIntent.getService(this,1,Intent(this,TrackingService::class.java).setAction("stop"),flags)
        return Notification.Builder(this,"guidance").setSmallIcon(R.drawable.mode_transit)
            .setCategory(Notification.CATEGORY_NAVIGATION).setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOngoing(true).setOnlyAlertOnce(true).setShowWhen(false).setColor(MAJORELLE)
            .setContentTitle(title).setContentText(text).setStyle(Notification.BigTextStyle().bigText(text))
            .setContentIntent(open).addAction(Notification.Action.Builder(null,"Arrêter",stop).build())
            .apply {
                if(Build.VERSION.SDK_INT>=31) setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
                // API 36.1 public Notification.EXTRA_REQUEST_PROMOTED_ONGOING, compileSdk 35.
                if(Build.VERSION.SDK_INT>=36) addExtras(Bundle().apply { putBoolean("android.requestPromotedOngoing",true) })
            }.build()
    }
    private fun publish() {
        observer?.invoke()
        if(foreground && notifications.areNotificationsEnabled()) {
            val (a,b)=content()
            if(a+b!=previousText) notifications.notify(13,notification())
        }
    }
}
