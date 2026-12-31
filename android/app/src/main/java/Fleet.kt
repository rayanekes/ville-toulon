package fr.rayane.tpmmistral

import com.google.transit.realtime.GtfsRealtime.FeedEntity
import java.io.InputStream
import java.util.zip.ZipInputStream
import kotlin.math.*

enum class Kind(val title:String) {
    UNKNOWN("Type et taille inconnus"), BUS("Bus · taille inconnue"), MINI("Petit bus · taille estimée par ligne (observation de Rayane)"),
    BOAT("Bateau-bus"), CABLE("Téléphérique")
}
fun kind(line:String)=when(line) {
    "8M","18M","28M" -> Kind.BOAT
    "T" -> Kind.CABLE
    "98" -> Kind.MINI
    "?" -> Kind.UNKNOWN
    else -> Kind.BUS
}
fun heading(a:Stop,b:Stop)=(Math.toDegrees(atan2((b.lon-a.lon)*81200,(b.lat-a.lat)*111200))+360)%360

// The bundled shapes are ordered by sequence within each id.
fun shapes(input:InputStream):Map<String,Stage> {
    val paths=mutableMapOf<String,MutableList<Stop>>()
    ZipInputStream(input).use { z->
        while(z.nextEntry?.name?.let { it!="shapes.txt" }==true) {}
        z.bufferedReader().lineSequence().drop(1).forEach {
            val r=it.split(',')
            paths.getOrPut(r[0]) { mutableListOf() }.add(pin(r[1].toDouble(),r[2].toDouble()))
        }
    }
    return paths.mapValues { Stage(it.value) }
}
data class Pose(val point:Stop,val angle:Double,val estimated:Boolean=false)
fun Stage.at(distance:Double):Pose {
    var x=distance.coerceIn(0.0,total)
    for((i,d) in lengths.withIndex()) {
        if(d<=0) continue
        if(x<=d) {
            val a=path[i]
            val b=path[i+1]
            return Pose(pin(a.lat+(b.lat-a.lat)*x/d,a.lon+(b.lon-a.lon)*x/d),heading(a,b),true)
        }
        x-=d
    }
    return Pose(path.last(),heading(path.first(),path.last()),true)
}
class Car(val key:String,val trip:String,val line:String,val route:String,val measured:Pose,
          val time:Long,val speed:Double,val path:Stage?=null,val along:Double=0.0,
          val start:Pose?=null,val received:Long=time,val startAlong:Double?=null) {
    fun age(now:Long)=now-time
    fun fresh(now:Long)=age(now) in -5..90
    fun pose(now:Double):Pose {
        val blend=((now-received)/4).coerceIn(0.0,1.0)
        val advance=min(if(path==null) 35.0 else 150.0,speed*(now-time).coerceIn(0.0,20.0))
        if(start!=null && blend<1) {
            if(path!=null && startAlong!=null)
                return path.at(startAlong+(along+advance-startAlong)*blend)
            val a=start.point
            val b=measured.point
            return Pose(pin(a.lat+(b.lat-a.lat)*blend,a.lon+(b.lon-a.lon)*blend),measured.angle,true)
        }
        if(advance==0.0) return measured
        if(path!=null) return path.at(along+advance)
        val r=Math.toRadians(measured.angle)
        return Pose(pin(measured.point.lat+cos(r)*advance/111200,measured.point.lon+sin(r)*advance/81200),measured.angle,true)
    }
}
fun Network.fleet(rows:List<FeedEntity>,paths:Map<String,Stage>,previous:List<Car>,now:Long):List<Car> {
    val last=previous.associateBy { it.key }
    return rows.mapNotNull { row->
        val v=row.vehicle
        val p=v.position
        if(!v.hasPosition() || now-v.timestamp !in -5..90 || p.latitude !in 42f..44f || p.longitude !in 5f..7f) return@mapNotNull null
        val id=v.trip.tripId
        val trip=trips[id]
        val route=v.trip.routeId.ifBlank { trip?.line.orEmpty() }
        val line=lines[route]?:route.ifBlank { "?" }
        val key=v.vehicle.id.ifBlank { id.ifBlank { row.id } }
        val old=last[key]?.takeIf { it.trip==id && it.route==route && it.fresh(now) }
        if(old!=null && old.time>=v.timestamp) return@mapNotNull old
        val here=pin(p.latitude.toDouble(),p.longitude.toDouble())
        val path=paths[trip?.shape]
        val projection=path?.project(here)
        val track=path?.takeIf { projection!!.first<30 }
        val along=if(track!=null) track.total-projection!!.second else 0.0
        val dt=if(old==null) 0 else v.timestamp-old.time
        val moved=old?.measured?.point?.distance(here)?:0.0
        val bearing=when {
            p.hasBearing() && p.bearing in 0f..360f -> p.bearing.toDouble()
            old!=null && moved>4 -> heading(old.measured.point,here)
            else -> track?.at(along)?.angle
        }
        // Avoid projecting onto the wrong branch of a loop or a parallel return route.
        val aligned=track?.takeIf {
            bearing==null || cos(Math.toRadians(it.at(along).angle-bearing))>=0
        }
        val speed=when {
            bearing==null || v.currentStatus.number==1 -> 0.0
            dt in 3..60 -> moved/dt
            p.hasSpeed() && p.speed.isFinite() -> p.speed.toDouble().coerceAtMost(12.0)
            else -> 0.0
        }.coerceIn(0.0,18.0)
        val start=old?.pose(now.toDouble())?.takeIf { dt in 1..45 && it.point.distance(here)<200 }
        val from=if(aligned!=null && start!=null) aligned.total-aligned.project(start.point).second else null
        val safe=from?.takeIf { along-it in -40.0..250.0 }
        Car(key,id,line,route,Pose(here,bearing?:0.0),v.timestamp,speed,aligned,along,
            start?.takeIf { safe!=null || it.point.distance(here)<45 },now,safe)
    }
}
