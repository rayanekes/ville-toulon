package fr.rayane.tpmmistral

import kotlin.math.*

fun distanceLabel(m:Double)=if(m<1000) "${m.roundToInt()} m" else "%.1f km".format(m/1000)
val Leg.calls get()=trip.calls.filter { it.seq in from.seq..to.seq }
class Stage(val path:List<Stop>,val ride:Leg?=null,segments:List<Int> = emptyList()) {
    val lengths=path.zipWithNext(Stop::distance)
    val total=lengths.sum()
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
            val offset=sqrt(max(0.0,a*a-x*x))
            if(offset<gap) { gap=offset; best=left+d-x }
        }
        return gap to max(0.0,best)
    }
}
data class Cue(val title:String,val detail:String,val meters:Double,val eta:Int,
               val warning:String?=null,val problem:String?=null,val done:Boolean=false)

class Guidance(val plan:Plan,val origin:Stop,val destination:Stop,val lines:Map<String,String>) {
    val stages=buildList {
        var here=origin
        plan.legs.forEachIndexed { i,l->
            val walk=if(i==0) plan.access else plan.transfer
            add(Stage(listOf(here)+walk.path+l.from.stop,segments=walk.segments))
            add(Stage(l.calls.map { it.stop },l))
            here=l.to.stop
        }
        add(Stage(listOf(here)+plan.exit.path.asReversed()+destination,segments=plan.exit.segments.asReversed()))
    }
    var index=0
        private set
    private var waiting=false
    private var passed=0
    private var level=0
    private var away=0
    fun marker(p:Stop,course:Double?):Marker? {
        val stage=stages.getOrNull(index)?:return null
        if(waiting || stage.landmarks.isEmpty()) return null
        val (gap,left)=stage.project(p)
        if(gap>35) return null
        val along=stage.total-left
        val next=stage.landmarks.firstOrNull { it.offset-along in -3.0..300.0 }?:return null
        val distance=p.distance(next.point)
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
    fun update(p:Stop,now:Int):Cue {
        if(index>=stages.size) return Cue("Vous êtes arrivé",destination.name,0.0,now,done=true)
        val stage=stages[index]
        val target=stage.path.last()
        val d=p.distance(target)
        val leg=stage.ride
        val next=stages.getOrNull(index+1)?.ride
        val future=stages.drop(index+1).sumOf { it.total }
        if(leg==null && next!=null) {
            if(d<=40 && (d<=15 || stage.project(p).second<=50)) waiting=true
            val (gap,left)=stages[index+1].project(p)
            if(waiting && now>=next.from.dep-90 && d>55 && gap<100 && left<stages[index+1].total-45) {
                advance()
                return update(p,now)
            }
        }
        if(d<=30 && next==null && (leg!=null || d<=15 || stage.project(p).second<=50)) {
            advance()
            return update(p,now)
        }
        if(leg!=null) {
            for(i in passed+1 until stage.path.lastIndex)
                if(p.distance(stage.path[i])<55) passed=i
        }
        val (gap,left)=stage.project(p,passed)
        away=if((if(waiting) d else gap)>if(leg==null) 110 else 300) away+1 else 0
        val problem=when {
            leg!=null && now>leg.to.arr+180 -> "Arrêt peut-être dépassé"
            next!=null && now>next.from.dep+90 -> "Départ prévu dépassé"
            away>=2 -> "Vous semblez hors trajet"
            else -> null
        }
        val meters=(if(waiting) 0.0 else left)+future
        if(leg==null) {
            val eta=if(next==null) now+ceil(left/1.3).toInt() else plan.arrival+max(0,now-next.from.dep)
            val title=if(waiting && next!=null) "Prenez le ${lines[next.trip.line]} vers ${next.trip.direction}"
                      else "Marchez ${distanceLabel(left)} jusqu’à ${target.name}"
            val detail=if(next==null) "Accès à vérifier sur place" else {
                val wait=next.from.dep-now
                val mode=when(next.trip.line) { "8M","18M","28M"->"Bateau"; "T"->"Téléphérique"; else->"Bus" }
                "$mode ${lines[next.trip.line]} · ${clock(next.from.dep)}"+if(wait>0) " · dans ${minutes(wait)}" else " · départ prévu"
            }
            return Cue(title,detail,meters,eta,problem=problem)
        }
        val oneBefore=stage.lengths.last()
        val urgency=when {
            d<=150 && left<=200 -> 2
            left<=oneBefore+55 && gap<120 -> 1
            else -> 0
        }
        val warning=if(urgency>level) {
            level=urgency
            "Préparez-vous à descendre à ${target.name}"
        } else null
        val eta=max(plan.arrival,now+plan.arrival-leg.to.arr)
        return Cue(if(level>0) "Descendez à ${target.name}" else "Restez dans le ${lines[leg.trip.line]}",
            "↓ ${target.name} · ${distanceLabel(left)} · ${clock(leg.to.arr)}",meters,eta,warning,problem)
    }
}

data class Landmark(val point:Stop,val offset:Double,val bridge:Boolean)
fun relativeAngle(target:Double,course:Double)=((target-course+540)%360)-180
data class Marker(val bridge:Boolean,val meters:Double,val angle:Double) {
    val scale get()=1.0+0.48*(1.0-meters/300).coerceIn(0.0,1.0)
}
