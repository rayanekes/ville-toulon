package fr.rayane.tpmmistral

import com.google.transit.realtime.GtfsRealtime.FeedEntity
import java.io.InputStream
import java.util.zip.ZipInputStream
import kotlin.math.*

enum class Kind(val title:String) {
    UNKNOWN("Type et taille inconnus"), BUS("Bus · taille inconnue"), MINI("Petit bus · taille estimée par ligne (observation de Rayane)"),
    BOAT("Bateau-bus"), TRAIN("Train TER"), CABLE("Téléphérique")
}
fun kind(line:String)=when(line) {
    "8M","18M","28M" -> Kind.BOAT
    "T" -> Kind.CABLE
    "98" -> Kind.MINI
    "?" -> Kind.UNKNOWN
    else -> if(line.startsWith("TER ")) Kind.TRAIN else Kind.BUS
}
fun heading(a:Stop,b:Stop)=(Math.toDegrees(atan2((b.lon-a.lon)*81200,(b.lat-a.lat)*111200))+360)%360

// The bundled shapes are ordered by sequence within each id.
fun shapes(input:InputStream):Map<String,Stage> {
    val paths=mutableMapOf<String,MutableList<Stop>>()
    val anchors=mutableMapOf<String,MutableMap<Int,Int>>()
    ZipInputStream(input).use { z->
        while(z.nextEntry?.name?.let { it!="shapes.txt" }==true) {}
        z.bufferedReader().lineSequence().drop(1).forEach {
            val r=it.split(',')
            val points=paths.getOrPut(r[0]) { mutableListOf() }
            // In this Mistral export the first vertex of stop n is n*10000+1.
            // Verify against the actual stop coordinates before using it.
            val seq=r[3].toInt()
            if(seq%10000==1) anchors.getOrPut(r[0]) { mutableMapOf() }[seq/10000]=points.size
            points.add(pin(r[1].toDouble(),r[2].toDouble()))
        }
    }
    return paths.mapValues { (id,points)->Stage(points,anchors=anchors[id].orEmpty()) }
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
          val start:Pose?=null,val received:Long=time,val startAlong:Double?=null,val arrival:Double=received.toDouble(),val duration:Double=6.0,
          val samples:List<Double> = emptyList()) {
    fun age(now:Long)=now-time
    fun fresh(now:Long)=age(now) in -5..90
    fun visible(now:Long)=fresh(now) && age(now)<=60
    private val cruise=speed.coerceIn(0.0,14.0)
    private fun advance(now:Double)=cruise*(now-time).coerceIn(0.0,30.0)
    private val origin=if(path!=null && startAlong!=null) path.at(startAlong).point else null
    private val error=if(startAlong!=null && origin!=null) startAlong-along-advance(arrival) else 0.0
    private fun target(now:Double):Pose {
        if(cruise==0.0) return measured
        if(path!=null) return path.at(along+advance(now))
        val r=Math.toRadians(measured.angle)
        return Pose(pin(measured.point.lat+cos(r)*advance(now)/111200,
            measured.point.lon+sin(r)*advance(now)/81200),measured.angle,true)
    }
    // Decay only the initial error. Blending towards a moving target would
    // multiply the cruise velocity by the blend and cause a burst at the end.
    private val anchor=origin?:target(arrival).point
    private val end=if(origin!=null && cruise==0.0) path?.at(along)?.point else null
    private val correction=if(start==null) 0.0 else {
        val lateral=start.point.distance(anchor)+(end?.distance(measured.point)?:0.0)
        val budget=if(cruise==0.0) 6.0 else min(4.0,cruise*.6)
        max(duration,(abs(error)+lateral)/budget)
    }
    fun moving(now:Double)=now<arrival+correction ||
        (cruise>0 && now<time+30 && (path==null || along+advance(now)<path.total))
    fun pose(now:Double):Pose {
        if(start==null || now>=arrival+correction) return target(now)
        val left=1.0-((now-arrival)/correction).coerceIn(0.0,1.0)
        val base=if(path!=null && origin!=null) path.at(along+advance(now)+error*left) else target(now)
        val lat=(measured.point.lat-(end?.lat?:measured.point.lat))*(1-left)
        val lon=(measured.point.lon-(end?.lon?:measured.point.lon))*(1-left)
        return Pose(pin(base.point.lat+(start.point.lat-anchor.lat)*left+lat,
            base.point.lon+(start.point.lon-anchor.lon)*left+lon),base.angle,true)
    }
}
fun Network.fleet(rows:List<FeedEntity>,paths:Map<String,Stage>,previous:List<Car>,now:Long,arrival:Double=now.toDouble()):List<Car> {
    val last=previous.associateBy { it.key }
    return rows.mapNotNull { row->
        val v=row.vehicle
        if(row.isDeleted || v.trip.scheduleRelationship.number in listOf(3,7)) return@mapNotNull null
        val p=v.position
        if(!v.hasPosition() || now-v.timestamp !in -5..60 || p.latitude !in 42f..44f || p.longitude !in 5f..7f) return@mapNotNull null
        val id=v.trip.tripId
        val trip=trips[id] ?: return@mapNotNull null
        val route=v.trip.routeId.ifBlank { trip.line }
        if(route!=trip.line) return@mapNotNull null
        val line=lines[route]?.trim()?.takeIf { it.isNotEmpty() && it!="?" } ?: return@mapNotNull null
        val here=pin(p.latitude.toDouble(),p.longitude.toDouble())
        val track=paths[trip.shape] ?: return@mapNotNull null
        val (gap,remaining)=track.project(here)
        if(track.total<=0 || gap>=30.0) return@mapNotNull null
        val key=v.vehicle.id.ifBlank { id.ifBlank { row.id } }
        // Do not roll back to a different course after an out-of-order publication.
        val prior=last[key]
        if(prior!=null && prior.visible(now) && prior.time>v.timestamp) return@mapNotNull prior
        val old=prior?.takeIf { it.trip==id && it.route==route && it.visible(now) }
        if(old!=null && old.time>=v.timestamp) return@mapNotNull old
        val along=track.total-remaining
        val dt=if(old==null) 0 else v.timestamp-old.time
        val moved=old?.measured?.point?.distance(here)?:0.0
        val tangent=track.at(along).angle
        val bearing=when {
            p.hasBearing() && p.bearing in 0f..360f -> p.bearing.toDouble()
            old!=null && moved>4 -> heading(old.measured.point,here)
            else -> tangent
        }
        // Opposite heading may indicate another branch. Show only the verified fix.
        if(cos(Math.toRadians(tangent-bearing))<0)
            return@mapNotNull Car(key,id,line,route,Pose(here,bearing),v.timestamp,0.0,received=now)
        val sample=when {
            v.currentStatus.number==1 || (p.hasSpeed() && p.speed==0f) || remaining<1.0 -> 0.0
            dt in 3..45 && moved<3 -> 0.0
            dt in 3..45 && old?.path===track &&
                along-old.along in 0.0..(18.0*dt) -> (along-old.along)/dt
            dt in 3..45 && moved<=18*dt -> moved/dt
            p.hasSpeed() && p.speed.isFinite() -> p.speed.toDouble().coerceAtMost(12.0)
            else -> 0.0
        }.coerceIn(0.0,14.0)
        val history=if(dt in 1..45) old?.samples.orEmpty() else emptyList()
        val samples=if(sample==0.0) emptyList() else history.takeLast(2)+sample
        val speed=if(samples.isEmpty()) 0.0 else samples.average()
        val start=old?.pose(arrival)
        val from=start?.let { track.total-track.project(it.point).second }
        Car(key,id,line,route,Pose(here,bearing),v.timestamp,speed,track,along,
            start,now,from,arrival,samples=samples)
    }.groupBy { it.key }.values.map { versions->versions.maxBy { it.time } }
}
