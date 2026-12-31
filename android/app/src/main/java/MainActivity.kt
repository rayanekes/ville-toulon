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
        textSize=14f
        maxLines=2
        setOnClickListener { if(::net.isInitialized) action() }
    }
    private fun row(vararg buttons:View)=LinearLayout(this).apply {
        for(b in buttons) addView(b,LinearLayout.LayoutParams(0,-2,1f))
    }
    override fun onCreate(state:Bundle?) {
        super.onCreate(state)
        MapLibre.getInstance(this)
        view=MapView(this)
        view.onCreate(state)
        val root=LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL
            setBackgroundColor(Color.WHITE)
            ViewCompat.setOnApplyWindowInsetsListener(this) { v,i->
                val bars=i.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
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
        root.addView(alerts)
        root.addView(view,LinearLayout.LayoutParams(-1,0,1.35f))
        vehicles=CheckBox(this).apply {
            text="Véhicules en direct"
            isChecked=false
            isEnabled=false
            setOnCheckedChangeListener { _,_-> refreshCars() }
        }
        root.addView(row(vehicles,label("© OpenStreetMap · Protomaps").apply { textSize=11f }))
        origin=button("Départ ou fiche arrêt"){ search(true) }
        dest=button("Arrivée"){ search(false) }
        root.addView(row(origin,dest))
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
        root.addView(row(time,button("Itinéraire"){
            if(start==null || end==null) search(start==null)
            else { routing=true; render() }
        },button("Passages"){
            if(start==null) search(true) else {routing=false; render()}
        }))
        result=label("Préparation de la carte du Var et des horaires…")
        scroll=ScrollView(this).apply { addView(result) }
        root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        setContentView(root)
        worker.execute {
            try {
                val network=Network(assets.open("mistral-gtfs.zip"))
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
                    result.text="97 lignes · 2 013 arrêts\nTouchez un arrêt sur la carte ou choisissez un départ pour voir les passages."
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
            m.setMinZoomPreference(8.0)
            m.setMaxZoomPreference(20.0)
            m.moveCamera(CameraUpdateFactory.newLatLngZoom(LatLng(43.111,5.935),11.5))
            m.setStyle(Style.Builder().fromJson(json)) {
                vehicles.isEnabled=true
                m.addOnMapClickListener { point->
                    val p=m.projection.toScreenLocation(point)
                    val d=dp(12)
                    val box=RectF(p.x-d,p.y-d,p.x+d,p.y+d)
                    val stop=m.queryRenderedFeatures(box,"stops").mapNotNull { net.stops[it.getStringProperty("sid")] }
                        .minByOrNull { it.distance(Stop("","",point.latitude,point.longitude)) }
                    if(stop!=null) select(stop,true)
                    else {
                        val lines=m.queryRenderedFeatures(box,"line3","line4","line6").map { it.getStringProperty("line") }.distinct()
                        if(lines.isNotEmpty()) Toast.makeText(this,"Lignes · "+lines.joinToString(),Toast.LENGTH_SHORT).show()
                    }
                    true
                }
            }
        }
    }
    private fun search(from:Boolean) {
        val input=EditText(this).apply { hint="Nom de l’arrêt"; setSingleLine() }
        val list=ListView(this)
        val pane=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; addView(input); addView(list) }
        val dialog=AlertDialog.Builder(this).setTitle(if(from)"Départ ou passages" else "Arrivée")
            .setView(pane).setNegativeButton("Fermer",null).create()
        val entries=net.stops.values.associateWith { key(it.name) }
        fun filter(q:String) {
            val k=key(q)
            val matches=entries.filterValues { k in it }.keys.sortedBy { entries[it]!!.indexOf(k) }
            list.adapter=ArrayAdapter(this,android.R.layout.simple_list_item_1,matches.take(80))
        }
        filter("")
        input.addTextChangedListener(object:TextWatcher {
            override fun afterTextChanged(s:Editable?)=filter(s.toString())
            override fun beforeTextChanged(s:CharSequence?,a:Int,b:Int,c:Int){}
            override fun onTextChanged(s:CharSequence?,a:Int,b:Int,c:Int){}
        })
        list.setOnItemClickListener { parent,_,i,_-> dialog.dismiss(); select(parent.getItemAtPosition(i) as Stop,from) }
        dialog.show()
    }
    private fun select(s:Stop,from:Boolean) {
        if(from) { start=s; origin.text=s.toString() } else { end=s; dest.text=s.toString() }
        val marker=Feature.fromGeometry(Point.fromLngLat(s.lon,s.lat))
        map?.style?.getSourceAs<GeoJsonSource>("chosen")?.setGeoJson(marker)
        map?.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(s.lat,s.lon),15.0))
        routing=!from && start!=null
        if(start!=null) render() else result.text="Choisissez un départ."
    }
    private fun render(reset:Boolean=true) {
        val a=start?:return
        val b=end
        val id=++generation
        val now=ZonedDateTime.now(paris)
        val t=hour?:now.toLocalTime().toSecondOfDay()
        val issues=notices
        if(reset) { scroll.scrollTo(0,0); result.text="Recherche…" }
        fun display(text:String)=runOnUiThread { if(id==generation && !isDestroyed) result.text=text }
        if(routing && b!=null) worker.execute { display(net.route(a,b,now.toLocalDate(),t,issues)) }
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

    private fun refreshCars() {
        val request=++carRequest
        fun update(features:List<Feature>,title:String) {
            vehicles.text=title
            map?.style?.getSourceAs<GeoJsonSource>("vehicles")?.setGeoJson(FeatureCollection.fromFeatures(features))
        }
        if(!vehicles.isChecked) { update(emptyList(),"Véhicules en direct"); return }
        web.execute {
            val now=System.currentTimeMillis()/1000
            val cars=feed(POSITIONS)?.filter { it.hasVehicle() }.orEmpty().map { it.vehicle }
                .filter { it.hasPosition() && (!it.hasTimestamp() || now-it.timestamp in -60L..300L) }.map {
                    val line=it.trip.routeId.ifBlank { net.trips[it.trip.tripId]?.line.orEmpty() }
                    Feature.fromGeometry(Point.fromLngLat(it.position.longitude.toDouble(),it.position.latitude.toDouble())).apply {
                        addStringProperty("line",net.lines[line]?:line)
                    }
                }
            runOnUiThread {
                if(running && request==carRequest) update(cars,if(cars.isEmpty()) "Positions indisponibles" else "Véhicules en direct · ${cars.size}")
            }
        }
    }
    private val tick=object:Runnable {
        override fun run() {
            if(!running || !::net.isInitialized) return
            timer.removeCallbacks(this)
            timer.postDelayed(this,30000)
            if(vehicles.isChecked) refreshCars()
            if(!routing) render(false)
            val request=++alertRequest
            web.execute {
                val news=feed(ALERTS)?.let { net.notices(it,System.currentTimeMillis()/1000) }
                runOnUiThread {
                    if(!running || request!=alertRequest) return@runOnUiThread
                    notices=news
                    alerts.text=when {
                        news==null -> "Alertes indisponibles · horaires théoriques"
                        news.isEmpty() -> "Aucune perturbation signalée"
                        else -> "⚠ ${news.size} alerte(s) · Voir tout   ›   ${news.first().text}"
                    }
                    if(routing) render(false)
                }
            }
        }
    }
    override fun onStart(){ super.onStart(); view.onStart(); running=true; tick.run() }
    override fun onResume(){ super.onResume(); view.onResume() }
    override fun onPause(){ view.onPause(); super.onPause() }
    override fun onStop(){ running=false; timer.removeCallbacks(tick); view.onStop(); super.onStop() }
    override fun onDestroy(){ worker.shutdownNow(); web.shutdownNow(); view.onDestroy(); super.onDestroy() }
    override fun onLowMemory(){ super.onLowMemory(); view.onLowMemory() }
}
