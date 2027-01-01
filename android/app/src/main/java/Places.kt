package fr.rayane.tpmmistral

import java.io.InputStream
import kotlin.math.*

// Same two coverage rectangles as clip_map.py, not municipal boundaries.
fun Stop.inMapArea()=(lon in 5.75..6.25 && lat in 43.01..43.24) ||
    (lon in 6.14..6.55 && lat in 42.97..43.07)

fun pin(lat:Double,lon:Double)=Stop("","Point sur la carte",lat,lon,"Point")
// Keep the original GTFS objects as routing keys, including both platforms.
val Stop.placeLabel:String get()=when(id) {
    "GAHVIE","GAHVIO" -> "$name (La Garde)"
    else -> if(rail) "Gare TER · $name" else name
}

// The PMTiles label is inside the site. Route to the public side of the
// north gate on Rue Rouget de l’Isle (OSM 6390705769), not the separate pier.
fun Stop.publicAccess():Stop {
    if(type=="École" && name=="Pôle des écoles Méditerranée" &&
        distance(pin(43.073925,5.941713))<100)
        return Stop("","$name · Saint-Mandrier (accès nord)",43.0814709,5.9295313,type)
    return this
}

class Match(val place:Stop,val distance:Double,val rank:Int,val bearing:String) {
    override fun toString():String {
        val d=if(distance<1000) "${distance.roundToInt()} m" else "%.1f km".format(distance/1000)
        return "${place.placeLabel}\n${place.type}  ·  $d $bearing"
    }
}

class Places(input:InputStream,stops:Collection<Stop>,private val boats:Set<String> = emptySet()) {
    private val entries=stops.map { key(it.name) to it }.toMutableList()
    // A geographic hint distinguishes nearby platforms without guessing their
    // service direction. Keep it separate from the name used by the index.
    private val sides=buildMap<Stop,String> {
        for(pair in stops.groupBy { it.name }.values) {
            if(pair.size!=2) continue
            val (a,b)=pair
            if(a.distance(b) !in 8.0..200.0) continue
            val vertical=kotlin.math.abs(a.lat-b.lat)*111200>=kotlin.math.abs(a.lon-b.lon)*81200
            for((here,other) in listOf(a to b,b to a)) {
                put(here,if(vertical) { if(here.lat>other.lat) "nord" else "sud" }
                    else if(here.lon>other.lon) "est" else "ouest")
            }
        }
    }
    fun displayName(s:Stop)=s.placeLabel+(sides[s]?.let { " · côté $it" }?:"")
    private val aliases=mutableListOf<Pair<String,Stop>>()
    // Local OSM town halls whose title alone omits the municipality.
    private val townHalls=listOf(
        pin(43.166874,6.043419) to "La Farlède",
        pin(43.206153,6.026250) to "Solliès-Toucas",
        pin(43.102140,5.881060) to "La Seyne-sur-Mer",
        pin(43.093315,5.839365) to "Six-Fours-les-Plages"
    )
    init {
        for (s in stops) if(s.placeLabel!=s.name) aliases.add(key(s.placeLabel) to s)
        val stations=stops.filter { it.rail }
        for(s in stations) {
            for(prefix in listOf("gare","gare de ","gare d’","gare sncf ","ter ","gare ter "))
                aliases.add(key(prefix+s.name) to s)
        }
        input.bufferedReader().useLines { lines->
            lines.forEach {
                val r=it.split('\t')
                val lat=r[2].toDouble()
                val lon=r[3].toDouble()
                val name=r[4]
                val city=if(r[1]=="Mairie" && name=="hoteldeville")
                    townHalls.firstOrNull { it.first.distance(pin(lat,lon))<100 }?.second else null
                val label=Stop("",if(city==null) r[0] else "${r[0]} ($city)",lat,lon,r[1])
                val place=label.publicAccess()
                if(label.type in listOf("Gare","Lieu") && stations.any { it.distance(label)<100 && key(it.name)==name }) return@forEach
                entries.add(name to place)
                if(place!==label) {
                    aliases.add("pem" to place)
                    aliases.add("poleecolesmediterranee" to place)
                    aliases.add(key(place.name) to place)
                }
                if(city!=null) aliases.add(key(place.name) to place)
                if(r[1]=="Mairie" && name.startsWith("mairiede")) {
                    val town=name.removePrefix("mairiede")
                    aliases.add("hoteldevillede$town" to place)
                    aliases.add("hoteldeville$town" to place)
                }
            }
        }
    }
    fun category(place:Stop)=if(place.id in boats) Category.BOAT else Category.entries.find { it.kind==place.type }
    fun nearby(category:Category,center:Stop,walking:Walking?,noSteps:Boolean=false):List<Match> {
        val candidates=entries.asSequence().map { it.second }.filter {
            it.type==category.kind && (category!=Category.BOAT || it.id in boats)
        }.map { it to it.distance(center) }.sortedBy { it.second }.take(40).toList()
        val walks=walking?.nearby(center,candidates.map { it.first },3000,noSteps).orEmpty()
        return candidates.map { (place,d)->
            val walk=walks[place]
            if(walk!=null && !walk.estimated && walk.meters>0)
                Match(place,walk.meters.toDouble(),0,"à pied")
            else Match(place,d,0,"environ · à vol d’oiseau")
        }.sortedBy { it.distance }.take(20)
    }
    private fun closePrefix(a:String,b:String):Boolean {
        if(a.length<4 || (a.length==4 && b.length>5) || b.length<a.length-1) return false
        var i=0
        while(i<min(a.length,b.length) && a[i]==b[i]) i++
        fun rest(x:Int,y:Int)=a.regionMatches(x,b,y,a.length-x)
        return rest(i+1,i) || rest(i+1,i+1) || rest(i,i+1) ||
            (i+1<min(a.length,b.length) && a[i]==b[i+1] && a[i+1]==b[i] && rest(i+2,i+2))
    }
    private val compass=listOf("↑","↗","→","↘","↓","↙","←","↖")
    fun find(text:String,center:Stop):List<Match> {
        val q=key(text).ifEmpty { text.trim().lowercase() }
        if(q.length<2) return emptyList()
        val matches=mutableListOf<Match>()
        for((name,p) in entries.asSequence()+aliases.asSequence()) {
            val rank=when {
                // For the unqualified query give the metropolitan town hall
                // one rank of preference locally. Never redirect a selected stop.
                q=="hoteldeville" && name=="mairiedetoulon" && p.type=="Mairie" && p.distance(center)<12000 -> -1
                name==q && p.rail -> -1
                name==q -> 0
                name.startsWith(q) -> 1
                q in name -> 2
                closePrefix(q,name) -> 3
                else -> continue
            }
            val angle=atan2((p.lon-center.lon)*81200,(p.lat-center.lat)*111200)
            val direction=compass[(8+(angle*4/PI).roundToInt())%8]
            matches.add(Match(p,p.distance(center),rank,"à vol d’oiseau $direction"))
        }
        if(matches.any { it.rank<2 }) matches.removeAll { it.rank==3 }
        return matches.sortedBy { it.rank*12000+it.distance }.distinctBy {
            if(it.place.type=="Rue") it.place.name else it.place
        }.take(40)
    }
}

enum class Category(val title:String,val kind:String,val icon:String,val color:String,val path:String) {
    TRAIN("Gares TER","Gare TER","train","#2355A1","M5 6Q5 3 12 3Q19 3 19 6V16H5Z M5 10H19M8 13h.2M16 13h.2M9 16L6 21M15 16L18 21M8 19H16"),
    MARKET("Supermarchés","Supermarché","market","#F4C34E","M4 6H6L8 15H17L20 9H7 M10 18h.2 M16 18h.2"),
    FOOD("Restaurants","Restaurant","food","#E77323","M6 5V10Q9 13 12 10V5 M9 5V19 M17 19V5Q14 7 15 13H17"),
    COFFEE("Cafés","Café","coffee","#D86A27","M5 8H16V13Q16 17 11 17H10Q5 17 5 13Z M16 9H18Q22 12 16 14 M6 19H17 M10 4V5 M13 4V5"),
    BREAD("Boulangeries","Boulangerie","bread","#E98229","M5 14L14 5Q21 3 19 10L10 19Q3 21 5 14Z M8 11L10 13 M12 7L14 9"),
    PARK("Parkings","Parking","parking","#528AE0","M9 19V5H13C20 5 20 14 13 14H9"),
    BUS("Arrêts","Arrêt","bus","#2E42C9","M6 6Q12 4 18 6V17H6Z M6 12H18 M8 17V19 M16 17V19 M9 14.5h.1 M15 14.5h.1"),
    BOAT("Bateaux-bus","Arrêt","boat","#09878B","M7 16L5 12L12 9L19 12L17 16 M8 10V6H16V10 M12 6V4 M5 19Q8 17 12 19Q16 17 19 19"),
    CAMPUS("Campus","Campus","campus","#9071CD","M4 10L12 6L20 10L12 14Z M8 13V16Q12 19 16 16V13 M20 10V15"),
    HOTEL("Hôtels","Hôtel","hotel","#9458CD","M4 6V18 M20 18V13Q20 10 17 10H12V15 M4 15H20 M7 11A1.5 1.5 0 1 0 10 11A1.5 1.5 0 1 0 7 11"),
    SHOP("Magasins","Magasin","shop","#C68834","M6 9H18L19 18H5Z M9 10V7Q12 3 15 7V10")
}
