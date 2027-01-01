package fr.rayane.tpmmistral

import kotlin.math.*

fun distanceLabel(m:Double)=if(m<1000) "${m.roundToInt()} m" else "%.1f km".format(m/1000)
val Leg.calls get()=trip.calls.filter { it.seq in from.seq..to.seq }
class Stage(val path:List<Stop>,val ride:Leg?=null,segments:List<Int> = emptyList(),
            val anchors:Map<Int,Int> = emptyMap(),val platforms:List<Int> = emptyList(),val schematic:Boolean=false) {
    val lengths=path.zipWithNext(Stop::distance)
    val total=lengths.sum()
    // Exclude the two snap gaps from reported pedestrian distance.
    fun walkLeft(left:Double)=(left-(lengths.lastOrNull()?:0.0)).coerceIn(0.0,
        (total-(lengths.firstOrNull()?:0.0)-(lengths.lastOrNull()?:0.0)).coerceAtLeast(0.0))
    // A walking stage has one connector at each end, neither is an OSM edge.
    val landmarks=buildList {
        var offset=lengths.firstOrNull()?:0.0
        var previous=0
        for((i,flags) in segments.withIndex()) {
            val kind=flags and 6
            if(kind!=0 && kind!=previous) add(Landmark(path[i+1],offset,kind and 2!=0))
            previous=kind
            offset+=lengths[i+1]
        }
    }
    private val corners=segments.mapIndexedNotNull { i,bits->if(bits and 128!=0) i+1 else null }.toSet()
    fun uncertainCorner(pointIndex:Int)=pointIndex in corners
    fun nearCorner(p:Stop)=corners.any { p.distance(path[it])<=100 }
    // Project on the local segments in metres, retaining distance along the route.
    fun project(p:Stop,first:Int=0):Pair<Double,Double> {
        var gap=Double.POSITIVE_INFINITY
        var left=total
        var best=left
        for((i,d) in lengths.withIndex()) {
            left-=d
            if(i<first) continue
            val a=p.distance(path[i])
            val b=p.distance(path[i+1])
            val x=if(d==0.0) 0.0 else ((a*a+d*d-b*b)/(2*d)).coerceIn(0.0,d)
            // Beyond the segment, the nearest point is its endpoint.
            val offset=if(x==d) b else sqrt(max(0.0,a*a-x*x))
            if(offset<gap) { gap=offset; best=left+d-x }
        }
        return gap to max(0.0,best)
    }
}
data class Cue(val title:String,val detail:String,val meters:Double,val eta:Int,
               val warning:String?=null,val problem:String?=null,val done:Boolean=false,
               val nextStop:Call?=null,val remaining:Int=0,val alighting:Boolean=false)

// A bend in the road is not a stop. Keep the platform indices separately for
// progress, stop alerts, the simulation and the dots drawn on the route.
fun Leg.stage(track:Stage?):Stage {
    val stops=calls
    fun fallback()=Stage(stops.map { it.stop },this,platforms=stops.indices.toList(),schematic=true)
    if(track==null) return fallback()
    val indices=stops.map { call->
        val i=track.anchors[call.seq]?:return fallback()
        if(track.path[i].distance(call.stop)>60) return fallback()
        i
    }
    if(indices.zipWithNext().any { (a,b)->a>=b }) return fallback()
    val path=track.path.subList(indices.first(),indices.last()+1).toMutableList()
    val points=indices.map { it-indices.first() }
    // Preserve exact boarding and alighting coordinates at walking connections.
    path[0]=from.stop
    path[path.lastIndex]=to.stop
    return Stage(path,this,platforms=points)
}

class Guidance(val plan:Plan,val origin:Stop,val destination:Stop,val lines:Map<String,String>,val tracks:Map<String,Stage> = emptyMap()) {
    val stages=if(plan.road!=null) listOf(Stage(plan.road.points)) else buildList {
        var here=origin
        plan.legs.forEachIndexed { i,l->
            val walk=if(i==0) plan.access else plan.transfer
            add(Stage(listOf(here)+walk.path+l.from.stop,segments=walk.segments))
            add(l.stage(tracks[l.trip.shape]))
            here=l.to.stop
        }
        add(Stage(listOf(here)+plan.exit.path.asReversed()+destination,segments=plan.exit.segments.asReversed()))
    }
    // Used for a vehicle selected mid-course and for a confirmed change
    // starting at the next platform while already on board.
    fun aboard():Guidance {
        check(index==0 && stages.getOrNull(1)?.ride!=null)
        advance()
        return this
    }
    var index=0
        private set
    private var waiting=false
    private var passed=0
    private var level=0
    private var away=0
    private var roadStarted=false
    fun marker(p:Stop,course:Double?):Marker? {
        val stage=stages.getOrNull(index)?:return null
        if(waiting || stage.landmarks.isEmpty()) return null
        val (gap,left)=stage.project(p)
        if(gap>35) return null
        val along=stage.total-left
        val next=stage.landmarks.firstOrNull { it.offset-along in -3.0..300.0 }?:return null
        val distance=(next.offset-along).coerceAtLeast(0.0)
        val bearing=course?:stage.at(along).angle
        return Marker(next.bridge,distance,relativeAngle(heading(p,next.point),bearing))
    }
    private fun advance() {
        index++
        waiting=false
        passed=0
        level=0
        away=0
    }
    fun update(p:Stop,now:Int,live:Timetable=Timetable()):Cue {
        if(index>=stages.size) {
            val gap=plan.road?.points?.last()?.distance(destination)?:0.0
            return if(gap>=15) Cue("Fin du tracé","Destination à ${distanceLabel(gap)} à vol d’oiseau",0.0,now,done=true)
                else Cue("Vous êtes arrivé",destination.name,0.0,now,done=true)
        }
        val stage=stages[index]
        val target=stage.path.last()
        val d=p.distance(target)
        val leg=stage.ride
        val next=stages.getOrNull(index+1)?.ride
        val departure=next?.let { live.call(it,it.from) }
        val arrival=leg?.let { live.call(it,it.to) }
        val future=stages.drop(index+1).sumOf { if(it.ride==null) it.walkLeft(it.total) else it.total }
        if(leg==null && next!=null) {
            if(d<=40 && (d<=15 || stage.project(p).second<=50)) waiting=true
            val (gap,left)=stages[index+1].project(p)
            if(waiting && next.trip.id !in live.cancelled && departure?.board==true && now>=departure.dep-90 && d>55 && gap<100 && left<stages[index+1].total-45) {
                advance()
                return update(p,now,live)
            }
        }
        if(d<=30 && next==null && (leg!=null || d<=15 || stage.project(p).second<=50)) {
            advance()
            return update(p,now,live)
        }
        if(leg!=null) {
            for(i in stage.platforms)
                if(i>passed && i<stage.path.lastIndex && p.distance(stage.path[i])<55) passed=i
        }
        val (gap,left)=stage.project(p,passed)
        plan.road?.let { road->
            if(!roadStarted) {
                val startGap=p.distance(stage.path.first())
                if(gap<=35) roadStarted=true
                else if(startGap<=origin.distance(stage.path.first())+35)
                    return Cue("${road.mode.title} · début du tracé à ${distanceLabel(startGap)} à vol d’oiseau",
                        "Accès à vérifier sur place · durée depuis la voie",road.meters,now+road.seconds)
            }
        }
        away=if((if(waiting) d else gap)>if(leg==null) 110 else 300) away+1 else 0
        val problem=when {
            arrival!=null && now>arrival.arr+180 -> "Arrêt peut-être dépassé"
            departure!=null && now>departure.dep+90 -> "Départ prévu dépassé"
            away>=2 -> "Vous semblez hors trajet"
            else -> null
        }
        val meters=(if(waiting) 0.0 else if(leg==null) stage.walkLeft(left) else left)+future
        plan.road?.let { road->
            return Cue("${road.mode.title} · ${distanceLabel(left)} à parcourir",
                problem?:"Vers ${destination.name}",left,now+road.remaining(left),problem=problem)
        }
        if(leg==null) {
            val eta=if(next==null) now+ceil(left/1.3).toInt() else plan.arrival+max(0,now-next.from.dep)
            val title=if(waiting && next!=null) "Prenez le ${lines[next.trip.line]} vers ${next.trip.direction}"
                      else if(stage.walkLeft(left)<1) "Rejoignez ${target.name}"
                      else "Marchez ${distanceLabel(stage.walkLeft(left))} vers ${target.name}"
            val detail=if(stage.nearCorner(p)) "Carrefour Canniers–Lagoubran · vérifiez les passages piétons"
                else if(next==null) "Accès à vérifier sur place" else {
                val wait=departure!!.dep-now
                val mode=next.trip.vehicle
                when {
                    next.trip.id in live.cancelled -> "Course annulée · vérifiez les alternatives"
                    !departure.board -> "Arrêt non desservi · vérifiez les alternatives"
                    else -> "$mode ${lines[next.trip.line]} · ${clock(departure.dep)}"+
                        if(wait>0) " · dans ${minutes(wait)}" else " · départ prévu"
                }
            }
            val unavailable=next!=null && (next.trip.id in live.cancelled || departure?.board==false)
            return Cue(if(unavailable) "Départ indisponible à ${target.name}" else title,detail,meters,eta,problem=problem)
        }
        // Count platforms along the shape, not its vertices or the nearest
        // stop by straight-line distance (which can be across the road).
        val calls=leg.calls
        var distance=0.0
        var nextIndex=1
        for(i in stage.lengths.indices) {
            distance+=stage.lengths[i]
            if(nextIndex<calls.lastIndex && i+1==stage.platforms[nextIndex] &&
                (i+1<=passed || distance<stage.total-left-15)) {
                if(gap<100) passed=maxOf(passed,i+1)
                nextIndex++
            }
        }
        val ahead=calls.drop(nextIndex).filter {
            val call=live.call(leg,it)
            call.board || call.exit
        }
        if(arrival?.exit==false || leg.trip.id in live.cancelled)
            return Cue("Vérifiez votre descente","Service modifié · ${target.name}",meters,plan.arrival,
                problem="Service modifié",nextStop=ahead.firstOrNull())
        val remaining=ahead.size
        val upcoming=ahead.firstOrNull()?:return Cue("Vérifiez votre descente",target.name,meters,plan.arrival)
        val previous=calls.dropLast(1).indexOfLast {
            val call=live.call(leg,it)
            call.board || call.exit
        }.coerceAtLeast(0)
        val oneBefore=stage.lengths.subList(stage.platforms[previous],stage.lengths.size).sum()
        if(remaining>1) level=0
        val urgency=when {
            remaining==1 && d<=150 && left<=200 && gap<80 -> 2
            remaining==1 && left<=oneBefore+55 && gap<100 -> 1
            else -> 0
        }
        val line=lines[leg.trip.line]?:leg.trip.line
        val action=when(kind(line)) {
            Kind.BUS,Kind.MINI -> "Appuyez sur STOP · descendez au prochain arrêt"
            else -> "Préparez-vous à descendre"
        }
        val warning=if(urgency>level) {
            level=urgency
            "$action · ${target.name}"
        } else null
        val eta=max(plan.arrival,now+plan.arrival-leg.to.arr)
        val info=if(level>0) "$line · ${target.name} · 1 arrêt"+if(stage.schematic) "" else " · ${distanceLabel(left)}"
            else "${if(remaining==1) "1 arrêt" else "$remaining arrêts"} · Prochain arrêt · ${upcoming.stop.name}"
        return Cue(if(level>0) action else "Restez dans le $line",info,meters,eta,warning,problem,
            nextStop=upcoming,remaining=remaining,alighting=level>0)
    }
}

data class Landmark(val point:Stop,val offset:Double,val bridge:Boolean)
fun relativeAngle(target:Double,course:Double)=((target-course+540)%360)-180
data class Marker(val bridge:Boolean,val meters:Double,val angle:Double) {
    val scale get()=1.0+0.48*(1.0-meters/300).coerceIn(0.0,1.0)
}
