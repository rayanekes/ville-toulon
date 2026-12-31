package fr.rayane.tpmmistral

import java.io.InputStream
import kotlin.math.*

fun pin(lat:Double,lon:Double)=Stop("","Point sur la carte",lat,lon,"Point")
class Match(val place:Stop,val distance:Double,val rank:Int,val bearing:String) {
    override fun toString():String {
        val d=if(distance<1000) "${distance.roundToInt()} m" else "%.1f km".format(distance/1000)
        return "$place\n${place.type}  ·  $d $bearing"
    }
}

class Places(input:InputStream,stops:Collection<Stop>,private val boats:Set<String> = emptySet()) {
    private val entries=stops.map { key(it.name) to it }.toMutableList()
    init {
        input.bufferedReader().useLines { lines->
            lines.forEach {
                val r=it.split('\t')
                entries.add(r[4] to Stop("",r[0],r[2].toDouble(),r[3].toDouble(),r[1]))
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
        for((name,p) in entries) {
            val rank=when {
                name==q -> 0
                name.startsWith(q) -> 1
                q in name -> 2
                closePrefix(q,name) -> 3
                else -> continue
            }
            val angle=atan2((p.lon-center.lon)*81200,(p.lat-center.lat)*111200)
            val direction=compass[(8+(angle*4/PI).roundToInt())%8]
            matches.add(Match(p,p.distance(center),rank,direction))
        }
        if(matches.any { it.rank<2 }) matches.removeAll { it.rank==3 }
        return matches.sortedBy { it.rank*12000+it.distance }.distinctBy {
            if(it.place.type=="Rue") it.place.name else it.place
        }.take(40)
    }
}

enum class Category(val title:String,val kind:String,val icon:String,val color:String,val path:String) {
    MARKET("Supermarchés","Supermarché","market","#F4C34E","M4 6H6L8 15H17L20 9H7 M10 18h.2 M16 18h.2"),
    FOOD("Restaurants","Restaurant","food","#E77323","M6 5V10Q9 13 12 10V5 M9 5V19 M17 19V5Q14 7 15 13H17"),
    COFFEE("Cafés","Café","coffee","#D86A27","M5 8H16V13Q16 17 11 17H10Q5 17 5 13Z M16 9H18Q22 12 16 14 M6 19H17 M10 4V5 M13 4V5"),
    BREAD("Boulangeries","Boulangerie","bread","#E98229","M5 14L14 5Q21 3 19 10L10 19Q3 21 5 14Z M8 11L10 13 M12 7L14 9"),
    PARK("Parkings","Parking","parking","#528AE0","M9 19V5H13C20 5 20 14 13 14H9"),
    BUS("Arrêts","Arrêt","bus","#3774C9","M6 6Q12 4 18 6V17H6Z M6 12H18 M8 17V19 M16 17V19 M9 14.5h.1 M15 14.5h.1"),
    BOAT("Bateaux-bus","Arrêt","boat","#09878B","M7 16L5 12L12 9L19 12L17 16 M8 10V6H16V10 M12 6V4 M5 19Q8 17 12 19Q16 17 19 19"),
    CAMPUS("Campus","Campus","campus","#9071CD","M4 10L12 6L20 10L12 14Z M8 13V16Q12 19 16 16V13 M20 10V15"),
    HOTEL("Hôtels","Hôtel","hotel","#9458CD","M4 6V18 M20 18V13Q20 10 17 10H12V15 M4 15H20 M7 11A1.5 1.5 0 1 0 10 11A1.5 1.5 0 1 0 7 11"),
    SHOP("Magasins","Magasin","shop","#C68834","M6 9H18L19 18H5Z M9 10V7Q12 3 15 7V10")
}
