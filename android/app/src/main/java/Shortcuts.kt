package fr.rayane.tpmmistral

// A stop must resolve to the exact GTFS object used by the router.
// Keep only places explicitly pinned, never a GPS fix or a search history.
fun Stop.shortcutKey():String?=when {
    id.isNotBlank() -> "stop\t$id"
    type=="Point" || name=="Ma position" -> null
    else -> "place\t$lat\t$lon\t$type\t$name"
}

fun shortcuts(saved:String?,stops:Map<String,Stop>):List<Stop> =
    saved.orEmpty().lineSequence().mapNotNull { line->
        val r=line.split('\t',limit=5)
        when {
            r.size==2 && r[0]=="stop" -> stops[r[1]]
            r.size==5 && r[0]=="place" -> {
                val lat=r[1].toDoubleOrNull()?:return@mapNotNull null
                val lon=r[2].toDoubleOrNull()?:return@mapNotNull null
                if(lat in 42.0..44.0 && lon in 5.0..7.0) Stop("",r[4],lat,lon,r[3]).publicAccess() else null
            }
            else -> null
        }
    }.distinctBy { it.shortcutKey() }.toList()

fun durationLabel(seconds:Int):String {
    val total=(seconds.coerceAtLeast(0)+59)/60
    return when {
        total<60 -> "$total min"
        total%60==0 -> "${total/60} h"
        else -> "${total/60} h ${total%60} min"
    }
}

fun Plan.comparison():String {
    if(legs.isEmpty()) return exit.details()
    val walk=before+change+after
    val changeLabel=if(legs.size==1) "Direct" else "1 changement"
    return if(walk==0) changeLabel else "$changeLabel · ${durationLabel(walk)} à pied"+if(estimated) " (estim.)" else ""
}
