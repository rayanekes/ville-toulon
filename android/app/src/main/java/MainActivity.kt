package fr.rayane.tpmmistral

import android.app.*
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import android.graphics.Color
import android.graphics.RectF
import android.os.*
import android.text.*
import android.view.*
import android.widget.*
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.*
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.*
import java.io.File
import java.time.ZonedDateTime
import java.util.concurrent.Executors

class MainActivity:Activity() {
    private lateinit var trace:Trace
    private lateinit var top:LinearLayout
    private lateinit var controls:LinearLayout
    private lateinit var cards:LinearLayout
    private lateinit var launch:Button
    private lateinit var nav:LinearLayout
    private lateinit var instruction:TextView
    private lateinit var detail:TextView
    private lateinit var summary:TextView
    private lateinit var reroute:Button
    private var active:Guidance?=null
    private var follow=true
    private var demo=false
    private var current:Stop?=null
    private var serviceDay=ZonedDateTime.now(paris).toLocalDate()
    private val night by lazy {
        resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK ==
            android.content.res.Configuration.UI_MODE_NIGHT_YES
    }
    private fun tone(day:String,dark:String)=Color.parseColor(if(night) dark else day)
    private val paper by lazy { tone("#FFFFFF","#192432") }
    private val inset by lazy { tone("#F1F5F8","#263444") }
    private val ink by lazy { tone("#152D40","#F1F6FC") }
    private val muted by lazy { tone("#546A7A","#B3C4D5") }
    private val accent by lazy { tone("#1260B2","#91C7FF") }
    private val sea by lazy { tone("#007268","#71D4C0") }
    private val caution by lazy { tone("#975008","#FFC173") }
    private val blue=Color.rgb(25,97,181)
    private val satellite=Satellite()
    private lateinit var satelliteButton:ImageButton
    private lateinit var guideSatellite:ImageButton
    private lateinit var wayfinder:Wayfinder
    private val credits=mutableListOf<TextView>()
    private fun credit()=label("© OpenStreetMap · Protomaps").apply {
        credits.add(this)
        textSize=10.5f
        setTextColor(muted)
        gravity=Gravity.END
        setPadding(0,dp(3),dp(8),dp(4))
    }
    private fun primary(title:String,action:()->Unit)=button(title,action).apply {
        background=surface(17,blue)
        setTextColor(Color.WHITE)
        textSize=16f
        setTypeface(typeface,1)
    }
    private fun glyph(path:String,color:Int=ink,size:Int=22):android.graphics.drawable.Drawable {
        val bitmap=android.graphics.Bitmap.createBitmap(dp(size),dp(size),android.graphics.Bitmap.Config.ARGB_8888)
        val canvas=android.graphics.Canvas(bitmap)
        canvas.scale(bitmap.width/24f,bitmap.height/24f)
        val paint=android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            this.color=color
            strokeWidth=1.9f
            strokeCap=android.graphics.Paint.Cap.ROUND
            strokeJoin=android.graphics.Paint.Join.ROUND
            style=android.graphics.Paint.Style.STROKE
        }
        canvas.drawPath(androidx.core.graphics.PathParser.createPathFromPathData(path)!!,paint)
        return android.graphics.drawable.BitmapDrawable(resources,bitmap)
    }
    private val closeIcon="M6 6L18 18M6 18L18 6"
    private val layersIcon="M3 8L12 3L21 8L12 13Z M3 12L12 17L21 12M3 16L12 21L21 16"
    private val settingsIcon="M3 7H7M11 7H21M3 17H13M17 17H21M7 7a2 2 0 1 0 4 0a2 2 0 1 0 -4 0 M13 17a2 2 0 1 0 4 0a2 2 0 1 0 -4 0"
    private fun tool(title:String,path:String,action:()->Unit)=ImageButton(this).apply {
        contentDescription=title
        setImageDrawable(glyph(path))
        background=surface()
        setPadding(0,0,0,0)
        foreground=android.graphics.drawable.RippleDrawable(
            android.content.res.ColorStateList.valueOf(0x302C83DA),null,surface(18))
        setOnClickListener { if(::net.isInitialized) action() }
        tooltipText=title
    }
    private fun clearRoute() {
        launch.visibility=View.GONE
        cards.removeAllViews()
        trace.route=null
        trace.invalidate()
    }
    private fun installNavigation(root:FrameLayout) {
        launch=primary("Démarrer"){ begin(false) }.apply {
            visibility=View.GONE
            setOnLongClickListener {
                AlertDialog.Builder(this@MainActivity).setTitle("Simuler ce trajet ?")
                    .setMessage("La position et l’heure seront simulées. Aucun suivi réel.")
                    .setPositiveButton("Simuler"){_,_->begin(true)}.setNegativeButton("Annuler",null).show()
                true
            }
        }
        panel.addView(launch,LinearLayout.LayoutParams(-1,-2).apply { topMargin=dp(6) })
        nav=LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL
            visibility=View.GONE
        }
        val banner=LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL
            background=surface(21)
            elevation=dp(4).toFloat()
            setPadding(dp(6),dp(8),dp(6),dp(8))
        }
        instruction=label("").apply { textSize=21f; setTypeface(typeface,1) }
        detail=label("").apply { textSize=14f; setTextColor(sea); setPadding(dp(12),0,dp(12),dp(2)) }
        banner.addView(instruction)
        banner.addView(detail)
        approach=label("Afficher les véhicules").apply {
            textSize=13f
            setTextColor(accent)
            setOnClickListener { vehicles.toggle() }
        }
        banner.addView(approach)
        nav.addView(banner)
        wayfinder=Wayfinder(this,ink,sea).apply {
            background=surface(22)
            elevation=dp(4).toFloat()
        }
        guideSatellite=tool("Satellite · photos en ligne",layersIcon){ toggleSatellite() }.apply {
            elevation=dp(4).toFloat()
        }
        nav.addView(LinearLayout(this).apply {
            gravity=Gravity.CENTER_VERTICAL
            clipChildren=false
            addView(FrameLayout(context).apply { addView(wayfinder,layer(-2,-2,Gravity.START)) },
                LinearLayout.LayoutParams(0,-2,1f).apply { rightMargin=dp(6) })
            addView(guideSatellite,dp(48),dp(48))
        },LinearLayout.LayoutParams(-1,-2).apply { topMargin=dp(10) })
        nav.addView(View(this),LinearLayout.LayoutParams(-1,0,1f))
        val footer=LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL
            background=surface(21)
            elevation=dp(4).toFloat()
            setPadding(dp(10),dp(6),dp(10),0)
        }
        summary=label("").apply { textSize=17f; setTypeface(typeface,1) }
        footer.addView(summary)
        reroute=button("Recalculer"){ recalculate() }
        footer.addView(reroute)
        footer.addView(row(button("Recentrer"){ follow=true; centerFix() },
            button("Arrêter"){ stopGuide() }.apply {
                background=surface(16,tone("#FCEBED","#442833"))
                setTextColor(tone("#A52B40","#FF9DB2"))
            }))
        footer.addView(credit())
        nav.addView(footer)
        root.addView(nav,layer(-1,-1,Gravity.TOP,12,10).apply { bottomMargin=dp(10) })
    }
    private fun choose(g:Guidance) {
        trace.route=g
        trace.invalidate()
        val p=g.plan
        heading.text="Arrivée ${clock(p.arrival)}  ·  "+if(p.legs.isEmpty()) "Piéton · estimation" else p.legs.joinToString(" → "){net.lines[it.trip.line].orEmpty()}
        if(!searching && prefs.visibility!=View.VISIBLE) launch.visibility=View.VISIBLE
        map?.style?.getSourceAs<GeoJsonSource>("chosen")?.setGeoJson(FeatureCollection.fromFeatures(emptyList<Feature>()))
        fitRoute()
    }
    private fun fitRoute() {
        val g=trace.route?:return
        val m=map?:return
        if(searching || prefs.visibility==View.VISIBLE || active!=null || view.height<dp(330)) return
        val bounds=LatLngBounds.Builder()
        for(stage in g.stages) for(point in stage.path) bounds.include(LatLng(point.lat,point.lon))
        val bottom=minOf(level(detent)+dp(26),view.height-dp(210))
        m.moveCamera(CameraUpdateFactory.newLatLngBounds(bounds.build(),dp(26),dp(130),dp(70),bottom))
    }
    private fun displayPlans(journeys:Journeys,a:Stop,b:Stop,t:Int,issues:List<Notice>?,selected:Plan?=null) {
        val items=journeys.plans
        val excluded=issues.orEmpty().flatMap { it.lines }.toSet()
        fun affected(p:Plan)=p.legs.any { it.trip.line in excluded }
        clearRoute()
        val chosenPlan=selected?:items.firstOrNull()
        if(chosenPlan==null) {
            heading.text="Votre trajet"
            result.text=when {
                a.distance(b)<1 -> "Choisissez deux lieux différents."
                mode==Mode.FOOT -> "Aucun chemin à pied trouvé ici. Essayez un point plus proche (30 km maximum)."
                else -> "Aucun trajet trouvé aujourd’hui dès ${clock(t)}. Changez d’heure ou vérifiez les préférences."
            }
            return
        }
        val g=Guidance(chosenPlan,a,b,net.lines)
        choose(g)
        if(mode==Mode.FOOT) {
            result.text="À pied · ${chosenPlan.exit.details()}\nVérifiez les accès et la signalisation sur place."
            return
        }
        val hasIssues=items.any(::affected)
        result.text=listOfNotNull(journeys.explanation?.takeIf { chosenPlan===items.first() },
            if(affected(chosenPlan)) "Ligne perturbée · consultez les alertes" else if(hasIssues) "Ce trajet évite les lignes perturbées." else null,
            "Horaires prévus · accès à vérifier").joinToString("\n")
        val p=chosenPlan
        val card=LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL
            background=surface(18,inset)
            setPadding(dp(4),dp(6),dp(4),dp(8))
        }
        cards.addView(card)
        card.addView(label("${minutes(p.arrival-t)} · attente comprise").apply {
            setTextColor(sea); textSize=17f; setTypeface(typeface,1)
        })
        fun walk(w:Walk,name:String) {
            if(w.seconds<=0) return
            card.addView(label("Vers $name\n${w.details()}").apply {
                setTextColor(muted); textSize=14f
                setCompoundDrawablesWithIntrinsicBounds(modeIcon(Mode.FOOT,muted),null,null,null)
                compoundDrawablePadding=dp(12)
            })
        }
        walk(p.access,p.legs.first().from.stop.name)
        p.legs.forEachIndexed { i,l->
            if(i>0) {
                val wait=l.from.dep-p.legs[i-1].to.arr-p.change
                walk(p.transfer,l.from.stop.name)
                card.addView(label("Changement · ${minutes(wait)} d’attente").apply { textSize=13f; setTextColor(muted) })
            }
            val id=l.trip.line
            val color=runCatching { Color.parseColor(net.colors[id]) }.getOrDefault(blue)
            val vehicle=when(id) { "8M","18M","28M"->"Bateau"; "T"->"Téléphérique"; else->"Bus" }
            card.addView(LinearLayout(this).apply {
                gravity=Gravity.CENTER_VERTICAL
                setPadding(dp(10),dp(4),0,0)
                addView(label(net.lines[id].orEmpty()).apply {
                    background=surface(10,color)
                    setTextColor(if(Color.luminance(color)>0.18) Color.BLACK else Color.WHITE)
                    setTypeface(typeface,1)
                    textSize=16f
                })
                addView(label("$vehicle vers ${l.trip.direction}").apply { setTypeface(typeface,1) })
            })
            card.addView(label("${clock(l.from.dep)}    ${l.from.stop.name}\n${clock(l.to.arr)}    ${l.to.stop.name}").apply {
                setLineSpacing(dp(5).toFloat(),1f)
            })
            card.addView(label("${minutes(l.to.arr-l.from.dep)} · ${distanceLabel(g.stages[2*i+1].total)} environ").apply {
                textSize=13f; setTextColor(muted)
            })
        }
        walk(p.exit,b.name)
        val others=(items.take(5)+items.filter { it.legs.size==1 }+items.filter(::affected).take(2)).distinct()-p
        if(others.isNotEmpty()) cards.addView(label("Autres trajets").apply {
            textSize=17f; setTypeface(typeface,1); setPadding(dp(10),dp(18),0,dp(6))
        })
        for(other in others) {
            val lines=other.legs.joinToString(" → "){net.lines[it.trip.line].orEmpty()}
            val note=if(affected(other)) " · perturbé" else ""
            val item=button("$lines    ·    ${minutes(other.arrival-t)}    ·    ${clock(other.arrival)}$note") {
                displayPlans(journeys,a,b,t,issues,other)
                scroll.smoothScrollTo(0,routeControls.height+modes.height)
            }.apply {
                if(affected(other)) setTextColor(caution)
                setCompoundDrawablesWithIntrinsicBounds(null,null,glyph("M9 6L15 12L9 18",currentTextColor,18),null)
                setPadding(dp(12),0,dp(12),0)
            }
            cards.addView(item,LinearLayout.LayoutParams(-1,-2).apply { bottomMargin=dp(6) })
        }
    }
    private val gps get()=getSystemService(android.location.LocationManager::class.java)
    private val finePermission=android.Manifest.permission.ACCESS_FINE_LOCATION
    private val notifyPermission=android.Manifest.permission.POST_NOTIFICATIONS
    private fun begin(simulate:Boolean) {
        val g=trace.route?:return
        if(!simulate && checkSelfPermission(finePermission)!=0) {
            AlertDialog.Builder(this).setTitle("Suivre votre trajet")
                .setMessage("Votre position précise sert à suivre les étapes et à vous prévenir avant la descente. Elle reste sur le téléphone. Gardez cette fenêtre ouverte.")
                .setPositiveButton("Continuer"){_,_->requestPermissions(arrayOf(finePermission,android.Manifest.permission.ACCESS_COARSE_LOCATION),8)}
                .setNegativeButton("Consulter seulement",null).show()
            return
        }
        if(!simulate && !gps.isProviderEnabled("gps")) { message("Activez la localisation pour suivre ce trajet."); return }
        cancel?.cancel()
        generation++
        active=g
        demo=simulate
        refreshCars()
        follow=true
        current=null
        anchor=null
        course=null
        wayfinder.show(null)
        panel.visibility=View.GONE
        top.visibility=View.GONE
        controls.visibility=View.GONE
        snapMotion?.cancel()
        nav.visibility=View.VISIBLE
        nav.keepScreenOn=true
        instruction.text="Recherche de votre position…"
        detail.text="Gardez l’application ouverte · sortez si nécessaire"
        summary.text="Arrivée prévue ${clock(g.plan.arrival)} · ${distanceLabel(g.stages.sumOf { it.total })} env."
        reroute.visibility=View.GONE
        if(simulate) {
            val l=g.plan.legs.firstOrNull()
            val frames=mutableListOf(g.origin to ((l?.from?.dep?:g.plan.arrival-g.plan.after)-g.plan.before))
            for((j,leg) in g.plan.legs.withIndex()) {
                val walk=g.stages[2*j].path
                val duration=if(j==0) g.plan.before else g.plan.change
                if(duration>0) for(i in 1..4)
                    frames.add(walk[i*walk.lastIndex/5] to leg.from.dep-duration*(5-i)/5)
                frames.add(leg.from.stop to leg.from.dep)
                for((a,b) in leg.calls.zipWithNext()) {
                    for(i in 1..5) {
                        val f=i/5.0
                        frames.add(pin(a.stop.lat+(b.stop.lat-a.stop.lat)*f,a.stop.lon+(b.stop.lon-a.stop.lon)*f) to
                            (a.dep+((b.arr-a.dep)*f).toInt()))
                    }
                }
            }
            val last=g.stages.last().path
            val samples=if(g.plan.legs.isEmpty()) 24 else 5
            if(g.plan.after>0) for(i in 1 until samples)
                frames.add(last[i*last.lastIndex/samples] to g.plan.arrival-g.plan.after*(samples-i)/samples)
            frames.add(g.destination to g.plan.arrival)
            frames.forEachIndexed { i,(p,t)->timer.postDelayed({
                if(active===g && running) progress(p,t,24f)
            },if(i==0) 0L else 4000L+i*1400L) }
        } else {
            listen()
            if(Build.VERSION.SDK_INT>=33 && checkSelfPermission(notifyPermission)!=0)
                requestPermissions(arrayOf(notifyPermission),9)
        }
    }
    private val lost=Runnable {
        if(active!=null && !demo) { wayfinder.show(null); detail.text="Position indisponible · suivi en pause" }
    }
    private fun listen() {
        if(active==null || demo) return
        try {
            timer.removeCallbacks(lost)
            timer.postDelayed(lost,20000)
            gps.requestLocationUpdates("gps",1500L,0f,listener)
        } catch(e:SecurityException) { stopGuide(); message("Position précise nécessaire au suivi.") }
    }
    private val listener=object:android.location.LocationListener {
        override fun onLocationChanged(l:android.location.Location) {
            if(active==null || demo || !running) return
            if(SystemClock.elapsedRealtimeNanos()-l.elapsedRealtimeNanos>15000000000L) return
            val p=Stop("","Ma position",l.latitude,l.longitude)
            val now=ZonedDateTime.now(paris)
            val t=now.toLocalTime().toSecondOfDay()+86400*(now.toLocalDate().toEpochDay()-serviceDay.toEpochDay()).toInt()
            if(!l.hasAccuracy() || l.accuracy>45) { wayfinder.show(null); detail.text="Position imprécise · étapes en pause"; return }
            timer.removeCallbacks(lost)
            timer.postDelayed(lost,20000)
            progress(p,t,l.accuracy,if(l.hasBearing() && l.speed>=0.65f &&
                (!l.hasBearingAccuracy() || l.bearingAccuracyDegrees<=35)) l.bearing.toDouble() else null)
        }
        override fun onProviderDisabled(provider:String) { wayfinder.show(null); detail.text="Localisation désactivée · suivi en pause" }
        override fun onProviderEnabled(provider:String) {}
        override fun onStatusChanged(provider:String,status:Int,extras:Bundle?) {}
    }
    private fun centerFix() {
        val p=current?:return
        map?.moveCamera(CameraUpdateFactory.newLatLngZoom(LatLng(p.lat,p.lon),16.0))
    }
    private var anchor:Stop?=null
    private var course:Double?=null
    private fun progress(p:Stop,t:Int,accuracy:Float,bearing:Double?=null) {
        val g=active?:return
        current=p
        trace.fix=p
        trace.accuracy=accuracy
        trace.invalidate()
        if(follow) centerFix()
        val index=g.index
        val c=g.update(p,t)
        if(index!=g.index) { showCars(); anchor=null; course=null }
        val last=anchor
        if(last==null) anchor=p
        if(bearing!=null) { course=bearing; anchor=p }
        else if(last!=null && last.distance(p)>=if(demo) 1.0 else maxOf(5.0,accuracy*.7)) {
            course=heading(last,p)
            anchor=p
        }
        wayfinder.show(if(accuracy<=30 && c.problem==null) g.marker(p,course) else null)
        instruction.text=c.title
        detail.text=(if(demo) "Simulation · " else "")+c.detail+
            if(wayfinder.visibility==View.VISIBLE) " · Suivez les passages autorisés" else ""
        val affected=g.plan.legs.any { l->notices.orEmpty().any { l.trip.line in it.lines } }
        val reason=c.problem?:if(affected) "Perturbation signalée" else null
        reroute.visibility=if(reason!=null && !demo && !c.done) View.VISIBLE else View.GONE
        reroute.text="$reason · Recalculer"
        summary.text="${distanceLabel(c.meters)} env.  ·  ${minutes(maxOf(0,c.eta-t))}\nArrivée prévue ${clock(c.eta)}"
        if(!demo && c.warning!=null) warn(c.warning)
    }
    private fun warn(text:String) {
        message(text)
        val manager=getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel("exit","Descente",NotificationManager.IMPORTANCE_HIGH).apply { enableVibration(true) })
        if(Build.VERSION.SDK_INT<33 || checkSelfPermission(notifyPermission)==0) {
            manager.notify(8,Notification.Builder(this,"exit").setSmallIcon(android.R.drawable.ic_dialog_map)
                .setContentTitle("Prochain arrêt").setContentText(text).setStyle(Notification.BigTextStyle().bigText(text))
                .setTimeoutAfter(60000).build())
        }
        getSystemService(Vibrator::class.java).vibrate(VibrationEffect.createWaveform(longArrayOf(0,350,150,350),-1))
    }
    private fun recalculate() {
        val p=current?:return
        val old=active?:return
        val now=ZonedDateTime.now(paris)
        val t=now.toLocalTime().toSecondOfDay()
        val issues=notices
        reroute.isEnabled=false
        worker.execute {
            val plans=net.journeys(p,old.destination,now.toLocalDate(),t,if(noBoat) setOf("8M","18M","28M") else emptySet(),noSteps,preference,mode,issues.orEmpty().flatMap { it.lines }.toSet())
            runOnUiThread {
                if(isDestroyed || active!==old) return@runOnUiThread
                reroute.isEnabled=true
                if(plans.plans.isEmpty()) message("Aucun autre départ trouvé. Suivi conservé.")
                else {
                    stopGuide(false)
                    hour=null
                    time.text="Maintenant"
                    start=p
                    origin.text=p.name
                    serviceDay=now.toLocalDate()
                    displayPlans(plans,p,old.destination,t,issues)
                    scroll.scrollTo(0,0)
                }
            }
        }
    }
    private fun stopGuide(reload:Boolean=true) {
        wayfinder.show(null)
        active=null
        if(demo) refreshCars() else showCars()
        timer.removeCallbacks(lost)
        gps.removeUpdates(listener)
        getSystemService(NotificationManager::class.java).cancel(8)
        nav.keepScreenOn=false
        nav.visibility=View.GONE
        reroute.isEnabled=true
        top.visibility=View.VISIBLE
        panel.visibility=View.VISIBLE
        controls.visibility=View.VISIBLE
        trace.fix=null
        trace.route=null
        snap(1)
        if(reload) render()
    }
    private val worker=Executors.newSingleThreadExecutor()
    private val web=Executors.newFixedThreadPool(3)
    private val timer=Handler(Looper.getMainLooper())
    private lateinit var view:MapView
    private var map:MapLibreMap?=null
    private lateinit var net:Network
    private lateinit var result:TextView
    private lateinit var scroll:ScrollView
    private lateinit var alerts:TextView
    private lateinit var vehicles:CheckBox
    private lateinit var origin:Button
    private lateinit var dest:Button
    private lateinit var time:Button
    private var start:Stop?=null
    private var end:Stop?=null
    private var hour:Int?=null
    private var routing=false
    private var notices:List<Notice>?=null
    private var generation=0
    private var carRequest=0
    private var alertRequest=0
    private var running=false
    private fun dp(n:Int)=(n*resources.displayMetrics.density).toInt()
    private fun label(title:String)=TextView(this).apply {
        text=title
        textSize=15f
        setTextColor(ink)
        setPadding(dp(12),dp(6),dp(12),dp(6))
    }
    private fun button(title:String,action:()->Unit)=Button(this).apply {
        text=title
        isAllCaps=false
        background=surface(16,inset)
        stateListAnimator=null
        setTextColor(accent)
        setPadding(dp(4),0,dp(4),0)
        minHeight=dp(48)
        textSize=14f
        maxLines=2
        foreground=android.graphics.drawable.RippleDrawable(
            android.content.res.ColorStateList.valueOf(0x302C83DA),null,surface(18))
        setOnClickListener { if(::net.isInitialized) action() }
    }
    private fun row(vararg buttons:View)=LinearLayout(this).apply {
        for(b in buttons) addView(b,LinearLayout.LayoutParams(0,-2,1f).apply { setMargins(dp(2),0,dp(2),0) })
    }
    override fun onCreate(state:Bundle?) {
        if(night) setTheme(android.R.style.Theme_Material_NoActionBar)
        super.onCreate(state)
        ranking=modeOrder(settings.getString("modes",null))
        mode=ranking.first()
        MapLibre.getInstance(this)
        view=MapView(this)
        view.onCreate(state)
        val root=FrameLayout(this).apply {
            setBackgroundColor(paper)
            ViewCompat.setOnApplyWindowInsetsListener(this) { v,i->
                val bars=i.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout() or WindowInsetsCompat.Type.ime())
                v.setPadding(bars.left,bars.top,bars.right,bars.bottom)
                i
            }
        }
        alerts=label("Chargement du réseau…").apply {
            setOnClickListener {
                AlertDialog.Builder(this@MainActivity).setTitle("Perturbations en cours")
                    .setMessage(notices?.joinToString("\n\n"){it.text}?.ifEmpty { "Aucune alerte en cours." }?:"Alertes indisponibles.")
                    .setPositiveButton("Fermer",null).show()
            }
        }
        origin=button("Départ"){focusSearch(true)}
        dest=button("Arrivée"){focusSearch(false)}
        time=button("Maintenant"){
            val now=ZonedDateTime.now(paris)
            val dialog=TimePickerDialog(this,{_,h,m->
                hour=h*3600+m*60
                time.text=clock(hour!!)
                if(routing) render()
            },now.hour,now.minute,true)
            dialog.setButton(-3,"Maintenant"){_,_->hour=null; time.text="Maintenant"; if(routing) render()}
            dialog.show()
        }
        layoutMap(root)
        setContentView(root)
        androidx.core.view.WindowCompat.getInsetsController(window,root).apply {
            isAppearanceLightStatusBars=!night
            isAppearanceLightNavigationBars=!night
        }
        connectivity.registerDefaultNetworkCallback(connection)
        worker.execute {
            try {
                val network=Network(assets.open("mistral-gtfs.zip"),Walking(assets.open("walk.bin")))
                val index=Places(assets.open("places.tsv"),network.stops.values,assets.open("boats.txt").bufferedReader().readLines().toSet())
                val archive=File(filesDir,"var-20261230.pmtiles")
                if(archive.length()!=78784458L) {
                    val tmp=File(filesDir,"var.tmp")
                    assets.open("var.pmtiles").use { input->tmp.outputStream().use { input.copyTo(it) } }
                    check(tmp.length()==78784458L && tmp.renameTo(archive))
                }
                val json=assets.open(if(night) "style-night.json" else "style.json").bufferedReader().use { it.readText() }.replace("VAR_PATH",archive.absolutePath)
                runOnUiThread {
                    if(isDestroyed) return@runOnUiThread
                    net=network
                    places=index
                    result.text="Maintenez le doigt sur la carte pour choisir un point."
                    alerts.text="Vérification des perturbations…"
                    setupMap(json)
                    if(running) tick.run()
                }
            } catch(e:Exception) {
                runOnUiThread { result.text="Impossible de charger les données locales. Vérifiez l’espace disponible." }
            }
        }
    }

    private val pinPath="M12 20Q5 13 5 10A7 7 0 1 1 19 10Q19 13 12 20ZM12 9V11"
    private val connectivity get()=getSystemService(android.net.ConnectivityManager::class.java)
    private fun online()=connectivity.getNetworkCapabilities(connectivity.activeNetwork)
        ?.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)==true
    private val connection=object:android.net.ConnectivityManager.NetworkCallback() {
        override fun onLost(network:android.net.Network) {
            runOnUiThread { if(!isDestroyed && !online()) satellite.source?.let { restorePlan(it,true) } }
        }
    }
    private var tileTimeout:Runnable?=null
    private fun satelliteState(on:Boolean) {
        for(b in listOf(satelliteButton,guideSatellite)) b.apply {
            background=if(on) surface(26,blue) else surface()
            setImageDrawable(glyph(layersIcon,if(on) Color.WHITE else ink))
            contentDescription=if(on) "Revenir au plan" else "Satellite · photos en ligne"
            tooltipText=contentDescription
        }
        for(text in credits) text.text=(if(on) "BD ORTHO® © IGN · " else "")+"© OpenStreetMap · Protomaps"
    }
    private fun restorePlan(id:String,error:Boolean) {
        if(!satellite.disable(id)) return
        tileTimeout?.let { timer.removeCallbacks(it) }
        map?.style?.apply {
            if(getLayer(id)!=null) removeLayer(id)
            if(getSource(id)!=null) removeSource(id)
        }
        satelliteState(false)
        if(error) message("Photos IGN indisponibles. Retour au plan.")
    }
    private fun toggleSatellite() {
        satellite.source?.let { restorePlan(it,false); return }
        val style=map?.style?:return
        if(!online()) { message("Connexion nécessaire pour les photos IGN. Plan conservé."); return }
        val id=satellite.enable()
        val tiles=org.maplibre.android.style.sources.TileSet("2.2.0",ORTHO).apply {
            minZoom=0f
            maxZoom=19f
        }
        try {
            satelliteState(true)
            tileTimeout=Runnable { restorePlan(id,true) }.also { timer.postDelayed(it,15000) }
            style.addSource(org.maplibre.android.style.sources.RasterSource(id,tiles,256))
            style.addLayerAbove(org.maplibre.android.style.layers.RasterLayer(id,id),"paths")
        } catch(e:RuntimeException) { restorePlan(id,true) }
    }
    private fun installMapImages(style:Style) {
        fun add(name:String,color:String,path:String) {
            style.addImage(name,badge(color,path))
            style.addImage("dot-$name",badge(color))
        }
        for(c in Category.entries) add(c.icon,c.color,c.path)
        style.addImage("bridge",badge("#0F807A","M5 17V6M19 17V6M4 10H20M5 17Q12 8 19 17M9 10V7M15 10V7M4 7H20"))
        style.addImage("crossing",badge("#0F807A","M5 17L8 7M10 17L11 7M14 17L14 7M19 17L17 7"))
        add("place","#6A819C",pinPath)
        add("health","#CA507B","M12 6V18M6 12H18")
        add("nature","#43935F","M12 4L5 16H19ZM12 16V20")
    }
    private fun setupMap(json:String) {
        view.addOnTileActionListener { op,_,_,_,_,_,source->
            if(source.startsWith("ign-")) timer.post {
                if(!isDestroyed && source==satellite.source) when(op) {
                    org.maplibre.android.tile.TileOperation.Error -> restorePlan(source,true)
                    org.maplibre.android.tile.TileOperation.LoadFromCache,
                    org.maplibre.android.tile.TileOperation.LoadFromNetwork,
                    org.maplibre.android.tile.TileOperation.EndParse -> tileTimeout?.let { timer.removeCallbacks(it) }
                    else -> Unit
                }
            }
        }
        view.addOnDidFailLoadingMapListener { result.text="Échec du chargement de la carte locale." }
        view.getMapAsync { m->
            map=m
            trace.map=m
            fleet.map=m
            fleet.colors=net.colors
            m.addOnCameraMoveListener { trace.invalidate(); fleet.invalidate() }
            m.addOnCameraMoveStartedListener { if(it==1) follow=false }
            m.setMinZoomPreference(8.0)
            m.setMaxZoomPreference(20.0)
            m.moveCamera(CameraUpdateFactory.newLatLngZoom(LatLng(43.116,5.935),13.1))
            m.setStyle(Style.Builder().fromJson(json)) {
                installMapImages(it)
                satelliteButton.isEnabled=true
                vehicles.isEnabled=true
                query.isEnabled=true
                m.addOnMapLongClickListener { if(active==null) select(pin(it.latitude,it.longitude)); true }
                m.addOnMapClickListener { point->
                    fleet.hit(m.projection.toScreenLocation(point))?.let {
                        vehicleCard(it)
                        return@addOnMapClickListener true
                    }
                    if(active!=null) return@addOnMapClickListener true
                    if(searching) { closeSearch(); return@addOnMapClickListener true }
                    val p=m.projection.toScreenLocation(point)
                    val d=dp(12)
                    val box=RectF(p.x-d,p.y-d,p.x+d,p.y+d)
                    val stop=m.queryRenderedFeatures(box,"stops").mapNotNull { net.stops[it.getStringProperty("sid")] }
                        .minByOrNull { it.distance(Stop("","",point.latitude,point.longitude)) }
                    if(stop!=null) select(stop)
                    else {
                        val place=m.queryRenderedFeatures(box,"near11","near12","near13","near14","near15","near16","near17","street-icons","dots","local-dots").firstOrNull()
                        val pt=place?.geometry() as? Point
                        if(place!=null && pt!=null) {
                            select(if(place.hasProperty("sid")) net.stops.getValue(place.getStringProperty("sid"))
                                else Stop("",place.getStringProperty("name"),pt.latitude(),pt.longitude(),place.getStringProperty("kind")))
                            return@addOnMapClickListener true
                        }
                        val lines=m.queryRenderedFeatures(box,"line3","line4","line6").map { it.getStringProperty("line") }.distinct()
                        if(lines.isNotEmpty()) Toast.makeText(this,"Lignes · "+lines.joinToString(),Toast.LENGTH_SHORT).show()
                    }
                    true
                }
            }
        }
    }
    private lateinit var places:Places
    private lateinit var query:EditText
    private lateinit var list:ListView
    private lateinit var panel:LinearLayout
    private lateinit var actions:LinearLayout
    private lateinit var heading:TextView
    private lateinit var routeControls:LinearLayout
    private var chosen:Stop?=null
    private var position:Stop?=null
    private var fixTime=0L
    private val settings by lazy { getSharedPreferences("routing",MODE_PRIVATE) }
    private lateinit var ranking:List<Mode>
    private var mode=Mode.TRANSIT
    private var preference=Preference.FAST
    private lateinit var modes:LinearLayout
    private var noBoat=false
    private var noSteps=false
    private var request=0
    private fun surface(radius:Int=24,color:Int=paper)=android.graphics.drawable.GradientDrawable().apply {
        cornerRadius=dp(radius).toFloat()
        setColor(color)
    }
    private fun message(s:String)=Toast.makeText(this,s,Toast.LENGTH_SHORT).show()
    private fun layer(w:Int,h:Int,g:Int,x:Int=0,y:Int=0)=FrameLayout.LayoutParams(w,h,g).apply {
        setMargins(dp(x),dp(y),dp(x),0)
    }
    private lateinit var dismiss:ImageButton
    private lateinit var prefs:ScrollView
    private lateinit var searchTitle:TextView
    private lateinit var homeStrip:View
    private lateinit var searchStrip:ScrollView
    private lateinit var optionsButton:ImageButton
    private var searching=false
    private var editing:Boolean?=null
    private var detent=1
    private var priorDetent=1
    private val isHome get()=chosen==null && start==null && end==null
    private fun layoutMap(root:FrameLayout) {
        root.addView(view)
        trace=Trace(this)
        root.addView(trace)
        fleet=FleetView(this)
        root.addView(fleet)
        top=LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL
            elevation=dp(8).toFloat()
            clipChildren=false
        }
        query=EditText(this).apply {
            hint="Lieu, rue ou arrêt"
            setCompoundDrawablesWithIntrinsicBounds(glyph("M17 10a7 7 0 1 1 -14 0a7 7 0 1 1 14 0M15 15L21 21",muted),null,null,null)
            compoundDrawablePadding=dp(10)
            setSingleLine()
            textSize=16f
            setTextColor(ink)
            setHintTextColor(muted)
            background=null
            setPadding(dp(16),0,0,0)
            isEnabled=false
            imeOptions=android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH
            addTextChangedListener(object:TextWatcher {
                override fun beforeTextChanged(s:CharSequence?,a:Int,b:Int,c:Int){}
                override fun onTextChanged(s:CharSequence?,a:Int,b:Int,c:Int){}
                override fun afterTextChanged(s:Editable?) { if(searching) filter(s.toString()) }
            })
            setOnFocusChangeListener { _,focused-> if(focused) openSearch() }
            setOnClickListener { if(!searching) openSearch() else filter(text.toString()) }
        }
        optionsButton=tool("Préférences",settingsIcon){ if(searching) closeSearch() else options() }
        val bar=LinearLayout(this).apply {
            background=surface(26)
            elevation=dp(4).toFloat()
            gravity=Gravity.CENTER_VERTICAL
            addView(query,LinearLayout.LayoutParams(0,-1,1f))
            addView(optionsButton,dp(50),dp(50))
        }
        top.addView(bar,-1,dp(52))
        alerts.apply {
            background=surface(18)
            elevation=dp(2).toFloat()
            textSize=13f
            setTextColor(muted)
            maxLines=1
            ellipsize=TextUtils.TruncateAt.END
            gravity=Gravity.CENTER_VERTICAL
            setCompoundDrawablesWithIntrinsicBounds(glyph("M4 17H20L18 14V10A6 6 0 0 0 6 10V14ZM10 20H14M12 4V2",caution,16),null,null,null)
            compoundDrawablePadding=dp(6)
        }
        top.addView(alerts,LinearLayout.LayoutParams(-2,dp(36)).apply { topMargin=dp(10); rightMargin=dp(56) })
        fleetInfo=label("").apply {
            visibility=View.GONE
            background=surface(15)
            textSize=12f
            maxLines=2
        }
        top.addView(fleetInfo,LinearLayout.LayoutParams(-2,-2).apply { rightMargin=dp(56); topMargin=dp(5) })
        root.addView(top,layer(-1,-2,Gravity.TOP,14,10))
        vehicles=CheckBox(this).apply {
            buttonDrawable=null
            setPadding(0,0,0,0)
            background=surface()
            foreground=glyph(Category.BUS.path)
            foregroundGravity=Gravity.CENTER
            contentDescription="Véhicules en direct"
            tooltipText=contentDescription
            isEnabled=false
            setOnCheckedChangeListener { _,on->
                background=if(on) surface(26,blue) else surface()
                foreground=glyph(Category.BUS.path,if(on) Color.WHITE else ink)
                message(if(on)"Véhicules en direct activés" else "Véhicules masqués")
                refreshCars()
            }
        }
        satelliteButton=tool("Satellite · photos en ligne",layersIcon){ toggleSatellite() }.apply { isEnabled=false }
        controls=LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL
            clipChildren=false
            val locate=tool("Ma position","M12 5A7 7 0 1 0 12 19A7 7 0 1 0 12 5 M12 2V5M12 19V22M2 12H5M19 12H22M12 11V13"){locate()}
            for(b in listOf(satelliteButton,vehicles,locate)) {
                b.elevation=dp(4).toFloat()
                addView(b,LinearLayout.LayoutParams(dp(48),dp(48)).apply { topMargin=dp(8) })
            }
        }
        root.addView(controls,layer(-2,-2,Gravity.END or Gravity.TOP,14,65))
        panel=LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL
            background=surface(25).apply {
                cornerRadii=FloatArray(8){ if(it<4) dp(25).toFloat() else 0f }
            }
            isClickable=true
            elevation=dp(7).toFloat()
            setPadding(dp(12),0,dp(12),0)
        }
        val handle=FrameLayout(this).apply {
            addView(View(context).apply { background=surface(3,tone("#B8C6CE","#63768A")) },layer(dp(42),dp(5),Gravity.CENTER))
            contentDescription="Agrandir ou réduire la fiche"
            var down=0f
            var heightAtStart=0
            setOnClickListener { snap(if(detent==2) 0 else detent+1) }
            setOnTouchListener { v,e->
                when(e.actionMasked) {
                    MotionEvent.ACTION_DOWN->{ snapMotion?.cancel(); down=e.rawY; heightAtStart=panel.height }
                    MotionEvent.ACTION_MOVE->setHeight((heightAtStart+down-e.rawY).toInt())
                    MotionEvent.ACTION_UP->{
                        val delta=down-e.rawY
                        if(kotlin.math.abs(delta)<dp(5)) v.performClick()
                        else {
                            val nearest=(0..2).minBy { kotlin.math.abs(level(it)-panel.layoutParams.height) }
                            snap(if(nearest==detent && kotlin.math.abs(delta)>dp(34))
                                (detent+if(delta>0) 1 else -1).coerceIn(0,2) else nearest)
                        }
                    }
                    MotionEvent.ACTION_CANCEL->snap(detent)
                }
                true
            }
        }
        panel.addView(handle,-1,dp(26))
        heading=label("À proximité").apply {
            textSize=20f
            setTypeface(typeface,1)
            maxLines=1
            ellipsize=TextUtils.TruncateAt.END
        }
        searchTitle=label("").apply { textSize=18f; setTypeface(typeface,1); visibility=View.GONE }
        dismiss=tool("Fermer",closeIcon){ onBackPressed() }.apply { visibility=View.GONE }
        val panelTitle=LinearLayout(this).apply {
            gravity=Gravity.CENTER_VERTICAL
            addView(heading,LinearLayout.LayoutParams(0,-2,1f))
            addView(searchTitle,LinearLayout.LayoutParams(0,-2,1f))
            addView(dismiss,dp(42),dp(42))
        }
        panel.addView(panelTitle)
        homeStrip=categories()
        actions=row(button("Départ"){chosen?.let { assign(it,true) }},
            button("Arrivée"){chosen?.let { assign(it,false) }},
            primary("Itinéraire"){
                chosen?.let { place->
                    if(SystemClock.elapsedRealtime()-fixTime<120000 && position!=null && place!==position) start=position
                    assign(place,false)
                }
            })
        actions.visibility=View.GONE
        routeControls=LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL
            background=surface(16,inset)
            for(b in listOf(origin,dest)) {
                b.background=null
                b.gravity=Gravity.CENTER_VERTICAL
                b.setPadding(dp(14),0,dp(10),0)
                b.setTextColor(ink)
                b.maxLines=1
                b.ellipsize=TextUtils.TruncateAt.END
                val color=if(b===origin) sea else tone("#B22751","#FF92AD")
                b.setCompoundDrawablesWithIntrinsicBounds(glyph(if(b===origin) "M12 5A7 7 0 1 0 12 19A7 7 0 1 0 12 5" else "M12 21Q4 13 5 9A7 7 0 1 1 19 9Q20 13 12 21M12 8V10",color,18),null,null,null)
                b.compoundDrawablePadding=dp(12)
                addView(b,-1,dp(44))
            }
            visibility=View.GONE
        }
        result=label("Préparation de la carte…").apply {
            textSize=14f
            setTextColor(muted)
            setLineSpacing(dp(3).toFloat(),1f)
        }
        cards=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL }
        modes=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; visibility=View.GONE }
        scroll=ScrollView(this).apply {
            addView(LinearLayout(this@MainActivity).apply {
                orientation=LinearLayout.VERTICAL
                for(child in listOf(homeStrip,actions,routeControls,modes,result,cards)) addView(child)
            })
        }
        searchStrip=ScrollView(this).apply { addView(categories()); visibility=View.GONE }
        list=ListView(this).apply {
            divider=null
            visibility=View.GONE
            setOnItemClickListener { parent,_,i,_->
                (parent.getItemAtPosition(i) as? Match)?.let { select(it.place) }
            }
        }
        prefs=ScrollView(this).apply { visibility=View.GONE }
        for(child in listOf(scroll,searchStrip,list,prefs)) panel.addView(child,LinearLayout.LayoutParams(-1,0,1f))
        installNavigation(root)
        panel.addView(credit())
        root.addView(panel,layer(-1,dp(252),Gravity.BOTTOM))
        view.addOnLayoutChangeListener { _,_,t,_,b,_,ot,_,ob->
            if(b-t!=ob-ot) snap(detent,false)
        }
        root.isFocusableInTouchMode=true
        root.requestFocus()
    }
    private var snapMotion:android.animation.ValueAnimator?=null
    private fun level(index:Int):Int {
        val space=(view.height-dp(if(searching) 72 else 114)).coerceAtLeast(dp(96))
        val maximum=if(isHome && !searching && prefs.visibility!=View.VISIBLE && homeStrip.measuredHeight>0)
            minOf(space,homeStrip.measuredHeight+dp(156)) else space
        val minimum=when {
            searching || prefs.visibility==View.VISIBLE -> dp(96)
            routing -> dp(144)
            else -> dp(90)
        }.coerceAtMost(maximum)
        val middle=when {
            searching || prefs.visibility==View.VISIBLE -> view.height*55/100
            routing -> maxOf(dp(390),view.height*56/100)
            chosen!=null -> dp(if(chosen?.id.isNullOrEmpty()) 208 else 330)
            !isHome -> dp(344)
            else -> dp(266)
        }
        return when(index) { 0->minimum; 2->maximum; else->middle.coerceIn(minimum,maximum) }
    }
    private fun setHeight(px:Int) {
        val h=px.coerceIn(level(0),level(2))
        panel.layoutParams=panel.layoutParams.apply { height=h }
        controls.visibility=if(!searching && active==null && view.height-h>=dp(240)) View.VISIBLE else View.GONE
    }
    private fun snap(index:Int,animate:Boolean=true) {
        detent=index
        snapMotion?.cancel()
        if(index<2 && routing) fitRoute()
        if(!animate || panel.height==0) { setHeight(level(index)); return }
        snapMotion=android.animation.ValueAnimator.ofInt(panel.height,level(index)).apply {
            duration=210
            interpolator=android.view.animation.DecelerateInterpolator()
            addUpdateListener { setHeight(it.animatedValue as Int) }
            start()
        }
    }
    private fun badge(category:Category):android.graphics.Bitmap = badge(category.color,category.path)
    private fun badge(color:String,path:String?=null):android.graphics.Bitmap {
        val size=dp(if(path==null) 12 else 36)
        val bitmap=android.graphics.Bitmap.createBitmap(size,size,android.graphics.Bitmap.Config.ARGB_8888)
        val canvas=android.graphics.Canvas(bitmap)
        canvas.scale(size/24f,size/24f)
        val paint=android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        paint.color=Color.parseColor(color)
        canvas.drawCircle(12f,12f,12f,paint)
        if(path==null) {
            paint.style=android.graphics.Paint.Style.STROKE
            paint.color=paper
            paint.strokeWidth=3f
            canvas.drawCircle(12f,12f,10.5f,paint)
        } else {
            paint.color=if(color==Category.MARKET.color) Color.rgb(98,66,8) else Color.WHITE
            paint.strokeWidth=1.65f
            paint.strokeCap=android.graphics.Paint.Cap.ROUND
            paint.strokeJoin=android.graphics.Paint.Join.ROUND
            paint.style=android.graphics.Paint.Style.STROKE
            canvas.drawPath(androidx.core.graphics.PathParser.createPathFromPathData(path)!!,paint)
        }
        return bitmap
    }
    private fun categories()=LinearLayout(this).apply {
        orientation=LinearLayout.VERTICAL
        val columns=if(resources.configuration.screenWidthDp>=376 && resources.configuration.fontScale<=1.1f) 2 else 1
        val ordered=listOf(Category.BUS,Category.BOAT,Category.MARKET,Category.FOOD,Category.COFFEE,
            Category.BREAD,Category.PARK,Category.HOTEL,Category.CAMPUS,Category.SHOP)
        for(pair in ordered.chunked(columns)) {
            val buttons=pair.map { c->
                label(c.title).apply {
                    background=surface(16,inset)
                    gravity=Gravity.CENTER_VERTICAL
                    textSize=13.5f
                    minHeight=dp(52)
                    setPadding(dp(9),dp(6),dp(5),dp(6))
                    compoundDrawablePadding=dp(8)
                    setCompoundDrawablesWithIntrinsicBounds(android.graphics.drawable.BitmapDrawable(resources,badge(c)),null,null,null)
                    setOnClickListener {
                        if(query.isEnabled) {
                            if(!searching) openSearch()
                            hideKeyboard()
                            filter("",c)
                        }
                    }
                }
            }
            addView(row(*buttons.toTypedArray()),LinearLayout.LayoutParams(-1,-2).apply { topMargin=dp(6) })
        }
    }
    private fun overlay(title:String?) {
        val open=title!=null
        searchTitle.text=title
        searchTitle.visibility=if(open) View.VISIBLE else View.GONE
        heading.visibility=if(open) View.GONE else View.VISIBLE
        dismiss.visibility=if(!searching && (!isHome || open)) View.VISIBLE else View.GONE
        scroll.visibility=heading.visibility
        launch.visibility=if(!open && trace.route!=null) View.VISIBLE else View.GONE
        alerts.visibility=if(searching) View.GONE else View.VISIBLE
        if(open) { priorDetent=detent; snap(2) } else snap(priorDetent)
    }
    private fun openSearch() {
        if(searching) return
        if(prefs.visibility==View.VISIBLE) closeOptions()
        searching=true
        optionsButton.apply {
            contentDescription="Fermer la recherche"
            tooltipText=contentDescription
            setImageDrawable(glyph(closeIcon))
        }
        overlay("À proximité")
        filter(query.text.toString())
    }
    private fun filter(text:String,category:Category?=null) {
        val id=++request
        if(!::places.isInitialized || !searching) return
        val short=category==null && text.trim().length<2
        searchStrip.visibility=if(short) View.VISIBLE else View.GONE
        list.visibility=if(short) View.GONE else View.VISIBLE
        searchTitle.text=category?.title?:when {
            text.isBlank()->"À proximité"
            short->"Encore une lettre…"
            else->"Résultats"
        }
        if(short) { searchStrip.scrollTo(0,0); return }
        fun info(s:String) {
            list.adapter=object:ArrayAdapter<String>(this,android.R.layout.simple_list_item_1,listOf(s)) {
                override fun getView(i:Int,reuse:View?,parent:ViewGroup)=label(s).apply { setTextColor(muted) }
            }
        }
        info("Recherche…")
        val c=map?.cameraPosition?.target?:LatLng(43.111,5.935)
        val here=position?.takeIf { category!=null && SystemClock.elapsedRealtime()-fixTime<120000 }
        if(category!=null) searchTitle.text=category.title+if(here==null) " · depuis la carte" else " · près de vous"
        val center=here?:pin(c.latitude,c.longitude)
        val stairs=noSteps
        timer.postDelayed({
            if(id==request && !isDestroyed) worker.execute {
                val matches=if(category==null) places.find(text,center) else places.nearby(category,center,net.walking,stairs)
                runOnUiThread {
                    if(id!=request || isDestroyed) return@runOnUiThread
                    if(matches.isEmpty()) info("Aucun résultat. Essayez un nom ou une rue sans numéro.")
                    else list.adapter=object:ArrayAdapter<Match>(this,android.R.layout.simple_list_item_2,matches) {
                        override fun getView(i:Int,reuse:View?,parent:ViewGroup):View {
                            val item=getItem(i)!!
                            val cat=places.category(item.place)
                            val line=(reuse as? LinearLayout)?:LinearLayout(context).apply {
                                gravity=Gravity.CENTER_VERTICAL
                                setPadding(dp(10),dp(10),dp(10),dp(10))
                                addView(ImageView(context),dp(36),dp(36))
                                addView(LinearLayout(context).apply {
                                    orientation=LinearLayout.VERTICAL
                                    addView(label("").apply { setTypeface(typeface,1); textSize=16f; setPadding(dp(12),0,0,dp(3)) })
                                    addView(label("").apply { setTextColor(muted); textSize=13f; setPadding(dp(12),0,0,0) })
                                })
                            }
                            (line.getChildAt(0) as ImageView).setImageBitmap(if(cat!=null) badge(cat) else badge("#6A819C",pinPath))
                            val titles=line.getChildAt(1) as LinearLayout
                            (titles.getChildAt(0) as TextView).text=item.place.name
                            (titles.getChildAt(1) as TextView).text="${item.place.type} · ${distanceLabel(item.distance)} ${item.bearing}"
                            return line
                        }
                    }
                }
            }
        },140)
    }
    private fun focusSearch(from:Boolean) {
        editing=from
        query.hint=if(from) "Départ" else "Arrivée"
        query.requestFocus()
        openSearch()
        getSystemService(android.view.inputmethod.InputMethodManager::class.java).showSoftInput(query,0)
    }
    private fun hideKeyboard() {
        getSystemService(android.view.inputmethod.InputMethodManager::class.java).hideSoftInputFromWindow(query.windowToken,0)
    }
    private fun closeSearch() {
        if(!searching) return
        searching=false
        request++
        editing=null
        query.hint="Lieu, rue ou arrêt"
        query.clearFocus()
        query.setText("")
        optionsButton.apply {
            contentDescription="Préférences"
            tooltipText=contentDescription
            setImageDrawable(glyph(settingsIcon))
        }
        searchStrip.visibility=View.GONE
        list.visibility=View.GONE
        hideKeyboard()
        overlay(null)
    }
    private fun select(s:Stop) {
        val endpoint=editing
        closeSearch()
        if(prefs.visibility==View.VISIBLE) closeOptions()
        dismiss.visibility=View.VISIBLE
        if(endpoint!=null) { assign(s,endpoint); return }
        generation++
        clearRoute()
        chosen=s
        homeStrip.visibility=View.GONE
        routing=false
        heading.text=s.name
        actions.visibility=View.VISIBLE
        routeControls.visibility=View.GONE; if(::modes.isInitialized) modes.visibility=View.GONE
        val marker=Feature.fromGeometry(Point.fromLngLat(s.lon,s.lat))
        map?.style?.getSourceAs<GeoJsonSource>("chosen")?.setGeoJson(marker)
        map?.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(s.lat,s.lon),16.0))
        scroll.scrollTo(0,0)
        snap(1)
        if(s.id.isNotEmpty()) render()
        else result.text=if(s.type=="Point") "Point choisi sur la carte" else s.type
    }
    private fun assign(s:Stop,from:Boolean) {
        clearRoute()
        if(from) start=s else end=s
        chosen=null
        generation++
        actions.visibility=View.GONE
        routeControls.visibility=View.VISIBLE
        showModes()
        scroll.scrollTo(0,0)
        origin.text=start?.name?:"Départ"
        dest.text=end?.name?:"Arrivée"
        routing=start!=null && end!=null
        heading.text=if(routing) "Votre trajet" else if(from) "Où allez-vous ?" else "D’où partez-vous ?"
        snap(1)
        if(routing) render() else result.text="Touchez « ${if(from) "Arrivée" else "Départ"} » ou maintenez le doigt sur la carte."
    }
    private fun modeIcon(m:Mode,color:Int)=getDrawable(when(m) {
        Mode.CAR -> R.drawable.mode_car
        Mode.FOOT -> R.drawable.mode_foot
        Mode.TRANSIT -> R.drawable.mode_transit
        Mode.BIKE -> R.drawable.mode_bike
    })!!.mutate().apply { setTint(color) }

    private fun showModes() {
        modes.visibility=View.VISIBLE
        (time.parent as? ViewGroup)?.removeView(time)
        modes.removeAllViews()
        val choices=ranking.map { m->
            val title=when(m) { Mode.TRANSIT->"Transports"; Mode.FOOT->"À pied"; else->m.title }
            button(title) {
                mode=m
                showModes()
                if(routing) render()
            }.apply {
                isSelected=mode==m
                contentDescription=m.title+if(m==ranking.first()) ", favori" else ""
                textSize=12f
                setPadding(0,dp(6),0,dp(6))
                setTextColor(if(isSelected) accent else muted)
                background=if(isSelected) surface(14,tone("#DFEEFF","#25446A")) else null
                setCompoundDrawablesWithIntrinsicBounds(null,modeIcon(m,currentTextColor),null,null)
                compoundDrawablePadding=dp(3)
            }
        }
        modes.addView(row(*choices.toTypedArray()),LinearLayout.LayoutParams(-1,-2).apply { topMargin=dp(8) })
        val prefsButton=button(if(mode==Mode.TRANSIT) preference.title else "Préférences"){ options() }.apply {
            background=null
            textSize=13f
            compoundDrawablePadding=dp(4)
            setCompoundDrawablesWithIntrinsicBounds(glyph(settingsIcon,accent,16),null,null,null)
        }
        time.background=null
        time.setCompoundDrawablesWithIntrinsicBounds(glyph("M12 3A9 9 0 1 1 12 21A9 9 0 1 1 12 3M12 7V12L16 14",accent,16),null,null,null)
        time.compoundDrawablePadding=dp(4)
        modes.addView(LinearLayout(this).apply {
            gravity=Gravity.CENTER_VERTICAL
            addView(time)
            addView(View(context),LinearLayout.LayoutParams(0,1,1f))
            addView(prefsButton)
        })
    }
    private fun closeOptions() {
        prefs.visibility=View.GONE
        overlay(null)
    }
    private fun options() {
        if(prefs.visibility==View.VISIBLE) { closeOptions(); return }
        val box=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL }
        fun section(name:String)=label(name).apply { setTypeface(typeface,1); textSize=16f }
        box.addView(section("Ordre des modes"))
        box.addView(label("Le premier mode est choisi par défaut.").apply { textSize=13f; setTextColor(muted) })
        val list=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; background=surface(16,inset) }
        box.addView(list)
        fun update() {
            if(routeControls.visibility==View.VISIBLE) showModes()
            if(routing) render()
        }
        fun refreshRanking() {
            list.removeAllViews()
            ranking.forEachIndexed { i,m ->
                fun arrow(delta:Int)=tool((if(delta<0) "Monter " else "Descendre ")+m.title,
                    if(delta<0) "M6 15L12 9L18 15" else "M6 9L12 15L18 9") {
                    val updated=ranking.toMutableList()
                    java.util.Collections.swap(updated,i,i+delta)
                    ranking=updated
                    settings.edit().putString("modes",ranking.joinToString(","){ it.name }).apply()
                    mode=ranking.first()
                    refreshRanking()
                    update()
                }.apply {
                    background=null
                    isEnabled=i+delta in ranking.indices
                    alpha=if(isEnabled) 1f else 0.2f
                }
                list.addView(LinearLayout(this).apply {
                    gravity=Gravity.CENTER_VERTICAL
                    addView(label("${i+1}").apply { setTextColor(muted); textSize=13f })
                    addView(label(m.title).apply {
                        setPadding(0,dp(6),0,dp(6))
                        setCompoundDrawablesWithIntrinsicBounds(modeIcon(m,if(i==0) accent else muted),null,null,null)
                        compoundDrawablePadding=dp(10)
                        if(i==0) { setTextColor(accent); setTypeface(typeface,1) }
                    },LinearLayout.LayoutParams(0,-2,1f))
                    addView(arrow(-1),dp(48),dp(48))
                    addView(arrow(1),dp(48),dp(48))
                })
            }
        }
        refreshRanking()
        box.addView(section("Transports en commun"))
        box.addView(RadioGroup(this).apply {
            for(pref in Preference.entries) addView(RadioButton(this@MainActivity).apply {
                id=View.generateViewId()
                text=pref.title
                setTextColor(ink)
                minHeight=dp(46)
                isChecked=preference==pref
                setOnClickListener { preference=pref; update() }
            })
        })
        fun toggle(title:String,value:Boolean,change:(Boolean)->Unit) {
            box.addView(CheckBox(this).apply {
                text=title; isChecked=value; minHeight=dp(48); setTextColor(ink)
                setOnCheckedChangeListener { _,on->change(on); update() }
            })
        }
        toggle("Éviter les bateaux-bus",noBoat){noBoat=it}
        toggle("Éviter les escaliers connus",noSteps){noSteps=it}
        box.addView(label("Sans escaliers, seuls les chemins connus sont proposés.").apply { textSize=13f; setTextColor(muted) })
        box.addView(primary("Terminé"){ closeOptions() })
        prefs.removeAllViews()
        prefs.addView(box)
        prefs.visibility=View.VISIBLE
        prefs.scrollTo(0,0)
        overlay("Préférences")
    }
    private var cancel:android.os.CancellationSignal?=null
    private fun locate() {
        val fine=android.Manifest.permission.ACCESS_FINE_LOCATION
        val coarse=android.Manifest.permission.ACCESS_COARSE_LOCATION
        if(checkSelfPermission(coarse)!=0) {
            requestPermissions(arrayOf(fine,coarse),7)
            return
        }
        val lm=getSystemService(android.location.LocationManager::class.java)
        val provider=listOf("gps","network").firstOrNull { lm.isProviderEnabled(it) && (it!="gps" || checkSelfPermission(fine)==0) }
        if(provider==null) { message("Activez la localisation ou choisissez un point sur la carte."); return }
        cancel?.cancel()
        val signal=android.os.CancellationSignal()
        cancel=signal
        message("Recherche de votre position…")
        androidx.core.location.LocationManagerCompat.getCurrentLocation(lm,provider,signal,
            androidx.core.content.ContextCompat.getMainExecutor(this)) { l->
            if(isDestroyed || signal.isCanceled) return@getCurrentLocation
            if(l==null) message("Position indisponible. Choisissez un point sur la carte.")
            else {
                fixTime=l.elapsedRealtimeNanos/1000000
                position=Stop("","Ma position",l.latitude,l.longitude,"Précision ± ${l.accuracy.toInt()} m")
                select(position!!)
            }
        }
    }
    override fun onRequestPermissionsResult(code:Int,permissions:Array<out String>,results:IntArray) {
        super.onRequestPermissionsResult(code,permissions,results)
        when(code) {
            7 -> if(results.contains(0)) locate() else message("Choisissez un point sur la carte.")
            8 -> if(checkSelfPermission(finePermission)==0) begin(false) else message("Suivi impossible sans position précise. Le trajet reste consultable.")
            9 -> if(!results.contains(0)) message("Alertes à l’écran uniquement. Gardez cette fenêtre ouverte.")
        }
    }
    private fun render(reset:Boolean=true) {
        val a=(if(routing) start else chosen?.takeIf { it.id.isNotEmpty() })?:return
        val b=end
        val id=++generation
        val now=ZonedDateTime.now(paris)
        val t=hour?:now.toLocalTime().toSecondOfDay()
        val issues=notices
        val boats=noBoat
        val stairs=noSteps
        if(reset) { scroll.scrollTo(0,0); result.text="Recherche…" }
        fun display(text:String)=runOnUiThread { if(id==generation && !isDestroyed) result.text=text }
        if(routing && b!=null) {
            val selectedMode=mode
            val priority=preference
            if(reset) { clearRoute(); heading.text="Votre trajet" }
            if(selectedMode==Mode.CAR || selectedMode==Mode.BIKE) {
                result.text="${selectedMode.title} indisponible pour le moment. Choisissez la marche ou les transports."
                return
            }
            worker.execute {
                val plans=if(a.distance(b)<1) Journeys() else net.journeys(a,b,now.toLocalDate(),t,
                    if(boats) setOf("8M","18M","28M") else emptySet(),stairs,priority,selectedMode,issues.orEmpty().flatMap { it.lines }.toSet())
                runOnUiThread {
                    if(id==generation && !isDestroyed) {
                        serviceDay=now.toLocalDate()
                        displayPlans(plans,a,b,t,issues)
                    }
                }
            }
        }
        else {
            if(reset) worker.execute { display(net.passages(a,now,null).substringAfter('\n')) }
            web.execute {
                val data=feed(UPDATES)
                runOnUiThread {
                    if(!isDestroyed && generation==id) worker.execute { display(net.passages(a,ZonedDateTime.now(paris),data).substringAfter('\n')) }
                }
            }
        }
    }

    @Suppress("DEPRECATION","OVERRIDE_DEPRECATION")
    override fun onBackPressed() {
        when {
            active!=null -> stopGuide()
            searching -> closeSearch()
            prefs.visibility==View.VISIBLE -> closeOptions()
            chosen!=null || start!=null || end!=null -> {
                generation++
                clearRoute()
                chosen=null
                mode=ranking.first()
                start=null
                end=null
                routing=false
                actions.visibility=View.GONE
                routeControls.visibility=View.GONE; if(::modes.isInitialized) modes.visibility=View.GONE
                heading.text="À proximité"
                result.text="Maintenez le doigt sur la carte pour choisir un point."
                scroll.scrollTo(0,0)
                homeStrip.visibility=View.VISIBLE
                dismiss.visibility=View.GONE
                snap(1)
                map?.style?.getSourceAs<GeoJsonSource>("chosen")?.setGeoJson(FeatureCollection.fromFeatures(emptyList<Feature>()))
            }
            else -> super.onBackPressed()
        }
    }
    private lateinit var fleet:FleetView
    private lateinit var fleetInfo:TextView
    private lateinit var approach:TextView
    private val paths by lazy { shapes(assets.open("mistral-gtfs.zip")) }
    private var forecast:Pair<Leg,Pair<Int,String>>?=null
    private var waiting=false
    private val polling=Runnable { refreshCars() }
    private val frames=Runnable { showCars() }

    private val positions=PositionFeed()
    private var busy=false
    private var nextPoll=0L
    private var errors=0
    private var forecastScheduled=false
    private val forecastPoll=Runnable { refreshForecast() }

    private fun refreshForecast() {
        timer.removeCallbacks(forecastPoll)
        if(!running || !vehicles.isChecked || demo && active!=null) return
        timer.postDelayed(forecastPoll,30000)
        val leg=active?.let { it.stages.getOrNull(it.index+1)?.ride } ?: return
        val day=serviceDay
        val request=carRequest
        web.execute {
            val rows=feed(UPDATES).orEmpty()
            val estimate=boarding(leg,day,System.currentTimeMillis()/1000,rows)
            runOnUiThread {
                if(running && request==carRequest) {
                    forecast=leg to estimate
                    showCars()
                }
            }
        }
    }

    private fun refreshCars() {
        timer.removeCallbacks(polling)

        if(!vehicles.isChecked || !running || demo && active!=null) {
            timer.removeCallbacks(forecastPoll)
            forecastScheduled=false
            carRequest++
            fleet.cars=emptyList()
            waiting=false
            forecast=null
            showCars()
            return
        }
        if(!forecastScheduled) {
            forecastScheduled=true
            refreshForecast()
        }
        if(busy) return
        val started=SystemClock.elapsedRealtime()
        if(started<nextPoll) {
            timer.postDelayed(polling,nextPoll-started)
            showCars()
            return
        }
        val request=carRequest
        busy=true
        val previous=fleet.cars
        waiting=true
        showCars()
        web.execute {
            val cars=runCatching {
                val rows=positions.read() ?: return@runCatching null
                val shapes=paths
                val ms=System.currentTimeMillis()
                net.fleet(rows,shapes,previous,ms/1000,ms/1000.0)
            }.getOrNull()
            runOnUiThread {
                busy=false
                errors=if(cars==null) (errors+1).coerceAtMost(5) else 0
                val end=SystemClock.elapsedRealtime()
                val delay=pollDelay(errors,end-started,positions.minimum)
                nextPoll=end+delay
                if(running && vehicles.isChecked && !(demo && active!=null)) {
                    waiting=false
                    if(request==carRequest && cars!=null) fleet.cars=cars
                    showCars()
                    timer.postDelayed(polling,delay)
                }
            }
        }
    }

    private fun showCars() {
        timer.removeCallbacks(frames)
        val enabled=vehicles.isChecked && running && !(demo && active!=null)
        val now=System.currentTimeMillis()/1000
        val cars=fleet.cars.filter { it.visible(now) }
        fleet.cars=cars
        val status=when {
            !enabled -> "Afficher les véhicules"
            cars.isNotEmpty() -> "Positions de ${cars.minOf { it.age(now) }.coerceAtLeast(0)} à ${cars.maxOf { it.age(now) }.coerceAtLeast(0)} s · ≈ estimées"
            waiting -> "Recherche des véhicules…"
            else -> "Positions indisponibles · horaires théoriques"
        }
        fleetInfo.visibility=if(enabled) View.VISIBLE else View.GONE
        fleetInfo.text=status
        val leg=active?.let { it.stages.getOrNull(it.index+1)?.ride }
        val exact=cars.filter { leg!=null && it.trip==leg.trip.id && it.route==leg.trip.line }
        val nearby=if(leg==null) emptyList() else cars.filter {
            it.route==leg.trip.line && it.measured.point.distance(leg.from.stop)<1500
        }
        fleet.targets=exact.ifEmpty { nearby }.map { it.key }.toSet()
        approach.visibility=if(demo && active!=null) View.GONE else View.VISIBLE
        approach.text=if(leg==null) status else {
            val (departure,source)=forecast?.takeIf { enabled && it.first===leg }?.second
                ?: (leg.from.dep to "théorique")
            val local=ZonedDateTime.now(paris)
            val left=departure-local.toLocalTime().toSecondOfDay()-86400*(local.toLocalDate().toEpochDay()-serviceDay.toEpochDay()).toInt()
            val timing=when {
                source=="annulé" || source=="arrêt non desservi" -> source
                left<0 -> "Départ prévu passé ($source)"
                else -> "Montée dans ${minutes(left)} ($source)"
            }
            val match=when {
                exact.isNotEmpty() -> "Course en or · mesure ${exact.first().age(now).coerceAtLeast(0)} s"
                nearby.isNotEmpty() -> "Ligne proche en or · course incertaine"
                else -> ""
            }
            listOf(timing,match,status).filter { it.isNotEmpty() }.joinToString(" · ")
        }
        fleet.invalidate()
        if(enabled) timer.postDelayed(frames,1000-System.currentTimeMillis()%1000)
    }

    private fun vehicleCard(car:Car) {
        val direction=net.trips[car.trip]?.direction?:"inconnue"
        val dialog=AlertDialog.Builder(this).setTitle("Ligne ${car.line} · direction $direction")
            .setMessage("…").setPositiveButton("Fermer",null).show()
        val update=object:Runnable {
            override fun run() {
                if(!dialog.isShowing) return
                val ms=System.currentTimeMillis()
                val current=fleet.cars.firstOrNull { it.key==car.key && it.trip==car.trip && it.visible(ms/1000) }
                if(current==null) dialog.setMessage("Position indisponible")
                else {
                    val state=if(current.pose(ms/1000.0).estimated) "Position estimée" else "Dernière mesure"
                    dialog.setMessage("${kind(current.line).title}\n$state · mesure il y a ${current.age(ms/1000).coerceAtLeast(0)} s\nRetrait après 60 s.")
                }
                timer.postDelayed(this,1000-ms%1000)
            }
        }
        dialog.setOnDismissListener { timer.removeCallbacks(update) }
        update.run()
    }

    private val tick=object:Runnable {
        override fun run() {
            if(!running || !::net.isInitialized) return
            timer.removeCallbacks(this)
            timer.postDelayed(this,30000)

            if(!routing) render(false)
            val request=++alertRequest
            web.execute {
                val news=feed(ALERTS)?.let { net.notices(it,System.currentTimeMillis()/1000) }
                runOnUiThread {
                    if(!running || request!=alertRequest) return@runOnUiThread
                    val changed=notices?.flatMap { it.lines }?.toSet()!=news?.flatMap { it.lines }?.toSet()
                    notices=news
                    alerts.setTextColor(if(news.isNullOrEmpty()) muted else caution)
                    alerts.text=when {
                        news==null -> "Alertes indisponibles · horaires théoriques"
                        news.isEmpty() -> "Aucune perturbation signalée"
                        else -> if(news.size==1) "1 perturbation  ›" else "${news.size} perturbations  ›"
                    }
                    if(routing && active==null && (trace.route==null || changed)) render(false)
                }
            }
        }
    }
    override fun onStart(){ super.onStart(); view.onStart(); running=true; listen(); tick.run(); if(vehicles.isChecked) refreshCars() }
    override fun onResume(){ super.onResume(); view.onResume() }
    override fun onPause(){ view.onPause(); super.onPause() }
    override fun onStop(){ wayfinder.show(null); running=false; refreshCars(); gps.removeUpdates(listener); timer.removeCallbacks(tick); view.onStop(); super.onStop() }
    override fun onDestroy(){ connectivity.unregisterNetworkCallback(connection); timer.removeCallbacksAndMessages(null); cancel?.cancel(); worker.shutdownNow(); web.shutdownNow(); view.onDestroy(); super.onDestroy() }
    override fun onLowMemory(){ super.onLowMemory(); view.onLowMemory() }
}
