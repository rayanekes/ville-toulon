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
    private val sea=Color.rgb(0,94,83)
    private fun primary(title:String,action:()->Unit)=button(title,action).apply {
        background=surface(30,blue)
        setTextColor(Color.WHITE)
        textSize=19f
        setTypeface(typeface,1)
        minHeight=dp(56)
    }
    private fun clearRoute() {
        launch.visibility=View.GONE
        cards.removeAllViews()
        trace.route=null
        trace.invalidate()
    }
    private fun installNavigation(root:FrameLayout) {
        launch=primary("▶   Démarrer"){ begin(false) }.apply {
            visibility=View.GONE
            setOnLongClickListener {
                AlertDialog.Builder(this@MainActivity).setTitle("Simuler ce trajet ?")
                    .setMessage("La position et l’heure seront simulées. Aucun suivi réel.")
                    .setPositiveButton("Simuler"){_,_->begin(true)}.setNegativeButton("Annuler",null).show()
                true
            }
        }
        panel.addView(launch)
        nav=LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL
            visibility=View.GONE
        }
        val banner=LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL
            background=surface(22,sea)
            elevation=dp(6).toFloat()
            setPadding(dp(6),dp(8),dp(6),dp(8))
        }
        instruction=label("").apply { textSize=24f; setTextColor(Color.WHITE); setTypeface(typeface,1) }
        detail=label("").apply { textSize=17f; setTextColor(Color.WHITE) }
        banner.addView(instruction)
        banner.addView(detail)
        approach=label("Afficher les véhicules").apply {
            textSize=13f
            setTextColor(Color.WHITE)
            setOnClickListener { vehicles.toggle() }
        }
        banner.addView(approach)
        nav.addView(banner)
        nav.addView(View(this),LinearLayout.LayoutParams(-1,0,1f))
        val footer=LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL
            background=surface()
            elevation=dp(6).toFloat()
            setPadding(dp(10),dp(8),dp(10),dp(10))
        }
        summary=label("").apply { textSize=19f; setTypeface(typeface,1) }
        footer.addView(summary)
        reroute=button("Recalculer"){ recalculate() }
        footer.addView(reroute)
        footer.addView(row(button("◎  Recentrer"){ follow=true; centerFix() },
            primary("Arrêter"){ stopGuide() }.apply { background=surface(28,Color.rgb(174,35,53)) }))
        footer.addView(label("© OpenStreetMap · Protomaps").apply { textSize=11f; gravity=Gravity.END })
        nav.addView(footer)
        root.addView(nav,layer(-1,-1,Gravity.TOP,10,10))
    }
    private fun choose(g:Guidance) {
        trace.route=g
        trace.invalidate()
        val p=g.plan
        heading.text="Arrivée ${clock(p.arrival)}  ·  "+if(p.legs.isEmpty()) "Piéton · estimation" else p.legs.joinToString(" → "){net.lines[it.trip.line].orEmpty()}
        launch.visibility=View.VISIBLE
        map?.style?.getSourceAs<GeoJsonSource>("chosen")?.setGeoJson(FeatureCollection.fromFeatures(emptyList<Feature>()))
        val s=g.origin
        map?.let { m->
            m.moveCamera(CameraUpdateFactory.newLatLngZoom(LatLng(s.lat,s.lon),15.0))
            val center=m.projection.toScreenLocation(LatLng(s.lat,s.lon))
            center.y+=(panel.layoutParams.height-dp(116))/2f
            m.moveCamera(CameraUpdateFactory.newLatLng(m.projection.fromScreenLocation(center)))
        }
    }
    private fun displayPlans(items:List<Plan>,a:Stop,b:Stop,t:Int,issues:List<Notice>?) {
        val excluded=issues.orEmpty().flatMap { it.lines }.toSet()
        fun affected(p:Plan)=p.legs.any { it.trip.line in excluded }
        val ordered=items.sortedBy { affected(it) }
        val previous=trace.route?.plan?.legs?.map { it.trip.id }
        clearRoute()
        if(mode==Mode.FOOT) {
            heading.text="À pied"
            val plan=items.firstOrNull()
            result.text=when {
                a.distance(b)<1 -> "Choisissez deux lieux différents."
                plan==null -> "Aucun chemin piéton confirmé sur le graphe local (30 km maximum)."
                else -> "Marche estimée · "+plan.exit.details()+"\nAccès aux extrémités à vérifier."
            }
            if(plan!=null) choose(Guidance(plan,a,b,net.lines))
            return
        }
        if(items.isEmpty()) {
            heading.text="Votre trajet"
            result.text=if(a.distance(b)<1) "Choisissez deux lieux différents." else "Aucun trajet trouvé aujourd’hui dès ${clock(t)}. Vérifiez les options ou changez d’heure."
            return
        }
        result.text="Horaires prévus · accès à vérifier sur place"+if(items.any(::affected)) "\n⚠ Lignes perturbées signalées ci-dessous" else ""
        val shown=(ordered.take(5)+ordered.filter { it.legs.size==1 }+ordered.filter(::affected).take(2)).distinct()
        val selected=shown.firstOrNull { it.legs.map { l->l.trip.id }==previous }?:shown.first()
        for(p in shown) {
            val g=Guidance(p,a,b,net.lines)
            val card=LinearLayout(this).apply {
                orientation=LinearLayout.VERTICAL
                background=surface(18,Color.rgb(241,246,252))
                setPadding(dp(4),dp(4),dp(4),dp(8))
            }
            cards.addView(card,LinearLayout.LayoutParams(-1,-2).apply { bottomMargin=dp(12) })
            card.addView(label("⚑  ${clock(p.arrival)}    ·    ${minutes(p.arrival-t)} avec attente").apply {
                setTextColor(sea); textSize=18f; setTypeface(typeface,1)
            })
            if(affected(p)) card.addView(label("⚠ Perturbation · vérifiez les alertes").apply { setTextColor(Color.RED) })
            fun walk(w:Walk,name:String) {
                if(w.seconds>0) card.addView(label("🚶  Vers $name\n${w.details()}"))
            }
            walk(p.access,p.legs.first().from.stop.name)
            p.legs.forEachIndexed { i,l->
                if(i>0) walk(p.transfer,l.from.stop.name)
                val id=l.trip.line
                val color=runCatching { Color.parseColor(net.colors[id]) }.getOrDefault(blue)
                val line=LinearLayout(this).apply { gravity=Gravity.CENTER_VERTICAL }
                val icon=when(id) { "8M","18M","28M"->"⛴"; "T"->"🚡"; else->"🚍" }
                line.addView(label(net.lines[id].orEmpty()).apply {
                    background=surface(12,color)
                    setTextColor(if(Color.luminance(color)>0.18) Color.BLACK else Color.WHITE)
                    setTypeface(typeface,1); textSize=18f; gravity=Gravity.CENTER
                })
                line.addView(label("$icon  Vers ${l.trip.direction}\n${minutes(l.to.arr-l.from.dep)} · ${distanceLabel(g.stages[2*i+1].total)} env."))
                card.addView(line)
                card.addView(label("●  ${clock(l.from.dep)}   ${l.from.stop.name}\n↓  ${clock(l.to.arr)}   ${l.to.stop.name}").apply { textSize=16f })
            }
            walk(p.exit,b.name)
            if(p===selected) choose(g)
            card.addView(button(if(p===selected) "✓ Trajet choisi" else "Choisir ce trajet") {
                choose(g)
                displayPlans(items,a,b,t,issues)
            })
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
        panel.visibility=View.GONE
        top.visibility=View.GONE
        controls.visibility=View.GONE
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
            if(g.plan.after>0) for(i in 1..4)
                frames.add(last[i*last.lastIndex/5] to g.plan.arrival-g.plan.after*(5-i)/5)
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
        if(active!=null && !demo) detail.text="Position indisponible · suivi en pause"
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
            if(!l.hasAccuracy() || l.accuracy>45) { detail.text="Position imprécise · étapes en pause"; return }
            timer.removeCallbacks(lost)
            timer.postDelayed(lost,20000)
            progress(p,t,l.accuracy)
        }
        override fun onProviderDisabled(provider:String) { detail.text="Localisation désactivée · suivi en pause" }
        override fun onProviderEnabled(provider:String) {}
        override fun onStatusChanged(provider:String,status:Int,extras:Bundle?) {}
    }
    private fun centerFix() {
        val p=current?:return
        map?.moveCamera(CameraUpdateFactory.newLatLngZoom(LatLng(p.lat,p.lon),16.0))
    }
    private fun progress(p:Stop,t:Int,accuracy:Float) {
        val g=active?:return
        current=p
        trace.fix=p
        trace.accuracy=accuracy
        trace.invalidate()
        if(follow) centerFix()
        val index=g.index
        val c=g.update(p,t)
        if(index!=g.index) showCars()
        instruction.text=c.title
        detail.text=(if(demo) "SIMULATION · " else "")+c.detail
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
            val plans=net.plans(p,old.destination,now.toLocalDate(),t,if(noBoat) setOf("8M","18M","28M") else emptySet(),noSteps,preference,mode)
            runOnUiThread {
                if(isDestroyed || active!==old) return@runOnUiThread
                reroute.isEnabled=true
                if(plans.isEmpty()) message("Aucun autre départ trouvé. Suivi conservé.")
                else {
                    stopGuide()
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
    private fun stopGuide() {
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
        resize(380)
        render()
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
        setTextColor(Color.rgb(18,47,75))
        setPadding(dp(12),dp(6),dp(12),dp(6))
    }
    private fun button(title:String,action:()->Unit)=Button(this).apply {
        text=title
        isAllCaps=false
        background=surface(24,Color.rgb(227,240,255))
        setTextColor(blue)
        setPadding(dp(4),0,dp(4),0)
        minHeight=dp(48)
        textSize=14f
        maxLines=2
        setOnClickListener { if(::net.isInitialized) action() }
    }
    private fun row(vararg buttons:View)=LinearLayout(this).apply {
        for(b in buttons) addView(b,LinearLayout.LayoutParams(0,-2,1f).apply { setMargins(dp(2),0,dp(2),0) })
    }
    override fun onCreate(state:Bundle?) {
        super.onCreate(state)
        ranking=modeOrder(settings.getString("modes",null))
        mode=ranking.first()
        MapLibre.getInstance(this)
        view=MapView(this)
        view.onCreate(state)
        val root=FrameLayout(this).apply {
            setBackgroundColor(Color.WHITE)
            ViewCompat.setOnApplyWindowInsetsListener(this) { v,i->
                val bars=i.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout() or WindowInsetsCompat.Type.ime())
                v.setPadding(bars.left,bars.top,bars.right,bars.bottom)
                i
            }
        }
        alerts=label("Chargement du réseau…").apply {
            setBackgroundColor(Color.rgb(255,241,207))
            maxLines=2
            setOnClickListener {
                AlertDialog.Builder(this@MainActivity).setTitle("Perturbations en cours")
                    .setMessage(notices?.joinToString("\n\n"){it.text}?.ifEmpty { "Aucune alerte en cours." }?:"Alertes indisponibles.")
                    .setPositiveButton("Fermer",null).show()
            }
        }
        origin=button("Départ"){focusSearch()}
        dest=button("Arrivée"){focusSearch()}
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
        androidx.core.view.WindowCompat.getInsetsController(window,root).isAppearanceLightStatusBars=true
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
                val json=assets.open("style.json").bufferedReader().use { it.readText() }.replace("VAR_PATH",archive.absolutePath)
                runOnUiThread {
                    if(isDestroyed) return@runOnUiThread
                    net=network
                    places=index
                    result.text="Zoomez pour voir les arrêts ou appuyez longuement pour choisir un point."
                    alerts.text="Vérification des perturbations…"
                    setupMap(json)
                    if(running) tick.run()
                }
            } catch(e:Exception) {
                runOnUiThread { result.text="Impossible de charger les données locales. Vérifiez l’espace disponible." }
            }
        }
    }

    private fun setupMap(json:String) {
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
            m.moveCamera(CameraUpdateFactory.newLatLngZoom(LatLng(43.111,5.935),11.5))
            m.setStyle(Style.Builder().fromJson(json)) {
                Category.values().forEach { category-> it.addImage(category.icon,badge(category)) }
                vehicles.isEnabled=true
                query.isEnabled=true
                m.addOnMapLongClickListener { if(active==null) select(pin(it.latitude,it.longitude)); true }
                m.addOnMapClickListener { point->
                    fleet.hit(m.projection.toScreenLocation(point))?.let {
                        vehicleCard(it)
                        return@addOnMapClickListener true
                    }
                    if(active!=null) return@addOnMapClickListener true
                    if(query.hasFocus()) { closeSearch(); return@addOnMapClickListener true }
                    val p=m.projection.toScreenLocation(point)
                    val d=dp(12)
                    val box=RectF(p.x-d,p.y-d,p.x+d,p.y+d)
                    val stop=m.queryRenderedFeatures(box,"stops").mapNotNull { net.stops[it.getStringProperty("sid")] }
                        .minByOrNull { it.distance(Stop("","",point.latitude,point.longitude)) }
                    if(stop!=null) select(stop)
                    else {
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
    private val blue=Color.rgb(0,89,174)
    private fun surface(radius:Int=24,color:Int=Color.WHITE)=android.graphics.drawable.GradientDrawable().apply {
        cornerRadius=dp(radius).toFloat()
        setColor(color)
    }
    private fun message(s:String)=Toast.makeText(this,s,Toast.LENGTH_SHORT).show()
    private fun layer(w:Int,h:Int,g:Int,x:Int=0,y:Int=0)=FrameLayout.LayoutParams(w,h,g).apply {
        setMargins(dp(x),dp(y),dp(x),0)
    }
    private fun layoutMap(root:FrameLayout) {
        root.addView(view)
        trace=Trace(this)
        root.addView(trace)
        fleet=FleetView(this)
        root.addView(fleet)
        top=LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL
            elevation=dp(8).toFloat()
        }
        query=EditText(this).apply {
            hint="Rechercher un lieu ou un arrêt"
            setCompoundDrawablesWithIntrinsicBounds(android.R.drawable.ic_menu_search,0,0,0)
            compoundDrawablePadding=dp(10)
            elevation=dp(5).toFloat()
            setSingleLine()
            textSize=15f
            setTextColor(Color.rgb(13,44,74))
            setHintTextColor(Color.rgb(65,84,105))
            background=surface(30)
            setPadding(dp(18),0,dp(8),0)
            isEnabled=false
            imeOptions=android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH
            addTextChangedListener(object:TextWatcher {
                override fun beforeTextChanged(s:CharSequence?,a:Int,b:Int,c:Int){}
                override fun onTextChanged(s:CharSequence?,a:Int,b:Int,c:Int){}
                override fun afterTextChanged(s:Editable?) { filter(s.toString()) }
            })
            setOnFocusChangeListener { _,focused-> if(focused) filter(text.toString()) }
            setOnClickListener { filter(text.toString()) }
        }
        top.addView(query,LinearLayout.LayoutParams(-1,dp(56)))
        alerts.background=surface(18,Color.rgb(255,244,215))
        alerts.textSize=13f
        alerts.maxLines=1
        alerts.ellipsize=TextUtils.TruncateAt.END
        top.addView(alerts,LinearLayout.LayoutParams(-1,dp(38)).apply { topMargin=dp(8) })
        alerts.gravity=Gravity.CENTER_VERTICAL
        list=ListView(this).apply {
            background=surface(18)
            clipToOutline=true
            visibility=View.GONE
            setOnItemClickListener { parent,_,i,_->
                (parent.getItemAtPosition(i) as? Match)?.let { select(it.place) }
            }
        }
        fleetInfo=label("").apply {
            visibility=View.GONE
            background=surface(14)
            textSize=12f
        }
        top.addView(fleetInfo,LinearLayout.LayoutParams(-1,-2).apply { rightMargin=dp(64) })
        searchStrip=categories()
        searchStrip.visibility=View.GONE
        top.addView(searchStrip)
        top.addView(list,LinearLayout.LayoutParams(-1,-2))
        top.clipChildren=false
        root.addView(top,layer(-1,-2,Gravity.TOP,12,10))
        vehicles=CheckBox(this).apply {
            buttonDrawable=null
            text="Bus"
            textSize=14f
            gravity=Gravity.CENTER
            setTextColor(blue)
            contentDescription="Véhicules en direct"
            background=surface()
            isEnabled=false
            setOnCheckedChangeListener { _,on->
                background=if(on) surface(26,blue) else surface()
                setTextColor(if(on) Color.WHITE else blue)
                message(if(on)"Véhicules en direct activés" else "Véhicules masqués")
                refreshCars()
            }
        }
        controls=LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL
            for(b in listOf(button("◎"){locate()}.apply { contentDescription="Ma position"; textSize=28f },
                vehicles,button("⚙"){options()}.apply { contentDescription="Options"; textSize=23f })) {
                b.background=surface(26)
                b.elevation=dp(4).toFloat()
                addView(b,LinearLayout.LayoutParams(dp(50),dp(50)).apply { topMargin=dp(8) })
            }
        }
        root.addView(controls,layer(-2,-2,Gravity.END or Gravity.TOP,12,115))
        panel=LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL
            background=surface(22)
            elevation=dp(6).toFloat()
            setPadding(dp(8),0,dp(8),0)
        }
        val handle=label("━━━━").apply {
            gravity=Gravity.CENTER
            contentDescription="Agrandir ou réduire la fiche"
            setPadding(0,0,0,0)
            var down=0f
            var heightAtStart=0
            setOnClickListener { resize(if(panel.height>dp(230)) 112 else 365) }
            setOnTouchListener { v,e->
                when(e.action) {
                    MotionEvent.ACTION_DOWN->{ down=e.rawY; heightAtStart=panel.height }
                    MotionEvent.ACTION_MOVE->resize(((heightAtStart+down-e.rawY)/resources.displayMetrics.density).toInt())
                    MotionEvent.ACTION_UP->if(kotlin.math.abs(e.rawY-down)<dp(5)) v.performClick()
                }
                true
            }
        }
        panel.addView(handle,LinearLayout.LayoutParams(-1,dp(28)))
        heading=label("Trouver à proximité").apply {
            textSize=19f
            setTypeface(typeface,1)
            maxLines=1
            ellipsize=TextUtils.TruncateAt.END
        }
        panel.addView(heading)
        homeStrip=categories()
        panel.addView(homeStrip)
        actions=row(button("●  Départ"){chosen?.let { assign(it,true) }},
            button("⚑  Arrivée"){chosen?.let { assign(it,false) }},
            button("Itinéraire"){
                chosen?.let { place->
                    if(SystemClock.elapsedRealtime()-fixTime<120000 && position!=null && place!==position) start=position
                    assign(place,false)
                }
            }.apply { background=surface(24,blue); setTextColor(Color.WHITE) })
        actions.visibility=View.GONE
        panel.addView(actions)
        routeControls=row(origin,dest,time)
        routeControls.visibility=View.GONE; if(::modes.isInitialized) modes.visibility=View.GONE
        panel.addView(routeControls)
        result=label("Préparation de la carte et des horaires…").apply { setLineSpacing(dp(3).toFloat(),1f) }
        cards=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL }
        scroll=ScrollView(this).apply { addView(LinearLayout(this@MainActivity).apply {
            orientation=LinearLayout.VERTICAL
            modes=LinearLayout(this@MainActivity).apply { orientation=LinearLayout.VERTICAL; visibility=View.GONE }
            addView(modes)
            addView(result)
            addView(cards)
        }) }
        panel.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        installNavigation(root)
        panel.addView(label("© OpenStreetMap · Protomaps").apply { textSize=11f; gravity=Gravity.END; setPadding(0,0,dp(10),0) })
        root.addView(panel,layer(-1,dp(216),Gravity.BOTTOM))
        root.isFocusableInTouchMode=true
        root.requestFocus()
    }
    private fun resize(h:Int) {
        val max=(view.height/resources.displayMetrics.density).toInt()-120
        panel.layoutParams=panel.layoutParams.apply { height=dp(h.coerceIn(if(routing && max>=210) 210 else 90,max.coerceAtLeast(90))) }
    }
    private lateinit var homeStrip:View
    private lateinit var searchStrip:View
    private fun badge(category:Category):android.graphics.Bitmap {
        val bitmap=android.graphics.Bitmap.createBitmap(dp(36),dp(36),android.graphics.Bitmap.Config.ARGB_8888)
        val canvas=android.graphics.Canvas(bitmap)
        canvas.scale(bitmap.width/24f,bitmap.height/24f)
        val paint=android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        paint.color=Color.parseColor(category.color)
        canvas.drawCircle(12f,12f,12f,paint)
        paint.color=if(category==Category.MARKET) Color.rgb(98,66,8) else Color.WHITE
        paint.strokeWidth=1.6f
        paint.strokeCap=android.graphics.Paint.Cap.ROUND
        paint.strokeJoin=android.graphics.Paint.Join.ROUND
        paint.style=android.graphics.Paint.Style.STROKE
        canvas.drawPath(androidx.core.graphics.PathParser.createPathFromPathData(category.path)!!,paint)
        return bitmap
    }
    private fun categories()=HorizontalScrollView(this).apply {
        background=surface(20)
        isHorizontalScrollBarEnabled=false
        val strip=LinearLayout(context)
        for(c in Category.values().filter { it!=Category.SHOP }) {
            strip.addView(label(c.title).apply {
                gravity=Gravity.CENTER
                textSize=13f
                setPadding(dp(10),dp(6),dp(10),dp(6))
                compoundDrawablePadding=dp(4)
                setCompoundDrawablesWithIntrinsicBounds(null,android.graphics.drawable.BitmapDrawable(resources,badge(c)),null,null)
                setOnClickListener {
                    if(!query.isEnabled) return@setOnClickListener
                    query.requestFocus()
                    query.setText("")
                    getSystemService(android.view.inputmethod.InputMethodManager::class.java).hideSoftInputFromWindow(query.windowToken,0)
                    filter("",c)
                }
            })
        }
        addView(strip)
    }
    private fun filter(text:String,category:Category?=null) {
        searchStrip.visibility=if(query.hasFocus() && text.isBlank()) View.VISIBLE else View.GONE
        val id=++request
        if(!::places.isInitialized || !query.hasFocus()) { list.visibility=View.GONE; return }
        list.visibility=View.VISIBLE
        fun info(s:String) { list.adapter=ArrayAdapter(this,android.R.layout.simple_list_item_1,listOf(s)) }
        if(category==null && text.trim().length<2) {
            info("Trouver à proximité · dès 2 lettres\nRues sans numéro · depuis le centre de la carte")
            return
        }
        info("Recherche hors ligne…")
        val c=map?.cameraPosition?.target?:LatLng(43.111,5.935)
        val here=position?.takeIf { category!=null && SystemClock.elapsedRealtime()-fixTime<120000 }
        val center=here?:pin(c.latitude,c.longitude)
        val stairs=noSteps
        timer.postDelayed({
            if(id==request && !isDestroyed) worker.execute {
                val matches=if(category==null) places.find(text,center) else places.nearby(category,center,net.walking,stairs)
                runOnUiThread {
                    if(id!=request || isDestroyed) return@runOnUiThread
                    if(matches.isEmpty()) info("Aucun résultat hors ligne. Essayez une rue sans numéro.")
                    else list.adapter=object:ArrayAdapter<Match>(this,android.R.layout.simple_list_item_2,matches) {
                        override fun getView(i:Int,reuse:View?,parent:ViewGroup):View {
                            val item=getItem(i)!!
                            val row=reuse?:layoutInflater.inflate(android.R.layout.simple_list_item_2,parent,false)
                            row.findViewById<TextView>(android.R.id.text1).apply {
                                this.text=item.place.name
                                setTextColor(Color.rgb(13,44,74))
                                textSize=17f
                                setTypeface(typeface,1)
                            }
                            row.findViewById<TextView>(android.R.id.text2).apply {
                                this.text="${item.place.type}   ·   ${distanceLabel(item.distance)} ${item.bearing}"
                                setTextColor(blue)
                            }
                            return row
                        }
                    }
                }
            }
        },140)
    }
    private fun focusSearch() {
        query.requestFocus()
        getSystemService(android.view.inputmethod.InputMethodManager::class.java).showSoftInput(query,0)
    }
    private fun closeSearch() {
        searchStrip.visibility=View.GONE
        query.clearFocus()
        query.setText("")
        list.visibility=View.GONE
        getSystemService(android.view.inputmethod.InputMethodManager::class.java).hideSoftInputFromWindow(query.windowToken,0)
    }
    private fun select(s:Stop) {
        closeSearch()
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
        resize(if(s.id.isEmpty()) 218 else 310)
        if(s.id.isNotEmpty()) render()
        else result.text="${s.type}  ·  %.6f, %.6f".format(java.util.Locale.US,s.lat,s.lon)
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
        resize(if(routing) 460 else 310)
        if(routing) render() else result.text="Recherchez un lieu ou appuyez longuement sur la carte, puis choisissez « ${if(from) "Arrivée" else "Départ"} »."
    }
    private fun showModes() {
        modes.visibility=View.VISIBLE
        modes.removeAllViews()
        fun choice(m:Mode)=button((if(mode==m) "✓ " else "")+m.title) {
            mode=m
            showModes()
            if(routing) render()
        }.apply {
            isSelected=mode==m
            if(isSelected) { background=surface(24,blue); setTextColor(Color.WHITE) }
            val icon=when(m) {
                Mode.CAR -> R.drawable.mode_car
                Mode.FOOT -> R.drawable.mode_foot
                Mode.TRANSIT -> R.drawable.mode_transit
                Mode.BIKE -> R.drawable.mode_bike
            }
            setCompoundDrawablesRelativeWithIntrinsicBounds(getDrawable(icon)?.mutate()?.apply { setTint(currentTextColor) },null,null,null)
        }
        modes.addView(label("Ton choix n°1 · "+ranking.first().title))
        for(pair in ranking.chunked(2)) modes.addView(row(choice(pair[0]),choice(pair[1])))
        modes.addView(button("Préférences"+if(mode==Mode.TRANSIT) " · "+preference.title else ""){ options() })
    }
    private fun options() {
        val box=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(dp(20),0,dp(20),0) }
        box.addView(label("Modes préférés · le premier est sélectionné par défaut"))
        val list=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL }
        box.addView(list)
        fun refreshRanking() {
            list.removeAllViews()
            ranking.forEachIndexed { i,m ->
                fun arrow(delta:Int)=button(if(delta<0) "↑" else "↓") {
                    val updated=ranking.toMutableList()
                    java.util.Collections.swap(updated,i,i+delta)
                    ranking=updated
                    settings.edit().putString("modes",ranking.joinToString(","){ it.name }).apply()
                    refreshRanking()
                    if(mode!=ranking.first()) {
                        mode=ranking.first()
                        if(routing) render()
                    }
                    if(routeControls.visibility==View.VISIBLE) showModes()
                }.apply {
                    isEnabled=i+delta in ranking.indices
                    alpha=if(isEnabled) 1f else 0.3f
                    contentDescription=(if(delta<0) "Monter " else "Descendre ")+m.title
                }
                list.addView(LinearLayout(this).apply {
                    gravity=Gravity.CENTER_VERTICAL
                    addView(label("${i+1}. ${m.title}"),LinearLayout.LayoutParams(0,-2,1f))
                    addView(arrow(-1),dp(48),dp(48))
                    addView(arrow(1),dp(48),dp(48))
                })
            }
        }
        refreshRanking()
        box.addView(label("Transport en commun"))
        fun toggle(title:String,value:Boolean,change:(Boolean)->Unit) {
            box.addView(CheckBox(this).apply {
                text=title; isChecked=value; minHeight=dp(52)
                setOnCheckedChangeListener { _,on->change(on); if(routeControls.visibility==View.VISIBLE) showModes(); if(routing) render() }
            })
        }
        box.addView(RadioGroup(this).apply {
            for(pref in Preference.values()) addView(RadioButton(this@MainActivity).apply {
                id=View.generateViewId()
                text=pref.title
                isChecked=preference==pref
                setOnClickListener {
                    preference=pref
                    if(routeControls.visibility==View.VISIBLE) showModes()
                    if(routing) render()
                }
            })
        })
        toggle("Éviter les bateaux-bus",noBoat){noBoat=it}
        toggle("Éviter les escaliers connus",noSteps){noSteps=it}
        box.addView(label("Sans escaliers, les marches sans chemin connu sont exclues."))
        AlertDialog.Builder(this).setTitle("Options de trajet").setView(ScrollView(this).apply { addView(box) }).setPositiveButton("Fermer",null).show()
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
                result.text="${selectedMode.title} indisponible · le graphe piéton ne distingue pas les autoroutes, les voies interdites ni les sens uniques. Aucun trajet calculé."
                return
            }
            worker.execute {
                val plans=if(a.distance(b)<1) emptyList() else net.plans(a,b,now.toLocalDate(),t,
                    if(boats) setOf("8M","18M","28M") else emptySet(),stairs,priority,selectedMode)
                runOnUiThread {
                    if(id==generation && !isDestroyed) {
                        serviceDay=now.toLocalDate()
                        displayPlans(plans,a,b,t,issues)
                    }
                }
            }
        }
        else {
            if(reset) worker.execute { display(net.passages(a,now,null)) }
            web.execute {
                val data=feed(UPDATES)
                runOnUiThread {
                    if(!isDestroyed && generation==id) worker.execute { display(net.passages(a,ZonedDateTime.now(paris),data)) }
                }
            }
        }
    }

    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        when {
            active!=null -> stopGuide()
            query.hasFocus() -> closeSearch()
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
                heading.text="Trouver à proximité"
                result.text="Zoomez pour voir les arrêts ou appuyez longuement pour choisir un point."
                scroll.scrollTo(0,0)
                homeStrip.visibility=View.VISIBLE
                resize(216)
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
            cars.isNotEmpty() -> "Mesures de ${cars.minOf { it.age(now) }.coerceAtLeast(0)} à ${cars.maxOf { it.age(now) }.coerceAtLeast(0)} s · ≈ estimé (30 s max sur tracé)"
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
                    alerts.text=when {
                        news==null -> "Alertes indisponibles · horaires théoriques"
                        news.isEmpty() -> "Aucune perturbation signalée"
                        else -> "⚠ ${news.size} alerte(s) · Voir tout   ›   ${news.first().text}"
                    }
                    if(routing && active==null && (trace.route==null || changed)) render(false)
                }
            }
        }
    }
    override fun onStart(){ super.onStart(); view.onStart(); running=true; listen(); tick.run(); if(vehicles.isChecked) refreshCars() }
    override fun onResume(){ super.onResume(); view.onResume() }
    override fun onPause(){ view.onPause(); super.onPause() }
    override fun onStop(){ running=false; refreshCars(); gps.removeUpdates(listener); timer.removeCallbacks(tick); view.onStop(); super.onStop() }
    override fun onDestroy(){ timer.removeCallbacksAndMessages(null); cancel?.cancel(); worker.shutdownNow(); web.shutdownNow(); view.onDestroy(); super.onDestroy() }
    override fun onLowMemory(){ super.onLowMemory(); view.onLowMemory() }
}
