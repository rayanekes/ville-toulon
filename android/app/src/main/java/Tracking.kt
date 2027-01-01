package fr.rayane.tpmmistral

import com.google.transit.realtime.GtfsRealtime.*
import java.time.LocalDate

// Immutable per refresh. Never change the offline timetable or a plan in use.
class Timetable(val revised:Map<String,Trip> = emptyMap(),val cancelled:Set<String> = emptySet()) {
    fun call(leg:Leg,c:Call)=revised[leg.trip.id]?.calls?.firstOrNull { it.seq==c.seq }?:c
}

fun Network.timetable(rows:List<FeedEntity>,day:LocalDate,now:Long):Timetable {
    val midnight=day.atStartOfDay(paris).toEpochSecond()
    val revised=mutableMapOf<String,Trip>()
    val cancelled=mutableSetOf<String>()
    for(row in rows) {
        if(row.isDeleted || !row.hasTripUpdate()) continue
        val u=row.tripUpdate
        val d=u.trip
        val base=trips[d.tripId]?:continue
        if(d.hasStartDate() && d.startDate!=day.format(basic) ||
            d.hasRouteId() && d.routeId!=base.line ||
            u.hasTimestamp() && now-u.timestamp !in -5..90) continue
        if(d.scheduleRelationship.number in listOf(3,7)) { cancelled.add(base.id); continue }
        if(d.scheduleRelationship.number!=0) continue
        val trip=Trip(base.id,base.line,base.service,base.shape)
        var delay=if(u.hasDelay()) u.delay else 0
        fun time(event:TripUpdate.StopTimeEvent,scheduled:Int):Int {
            val value=when {
                event.hasTime() -> event.time-midnight
                event.hasDelay() -> scheduled.toLong()+event.delay
                else -> scheduled.toLong()+delay
            }
            if(value !in 0L..172799L) return scheduled
            delay=value.toInt()-scheduled
            return value.toInt()
        }
        for(c in base.calls) {
            val change=u.stopTimeUpdateList.firstOrNull {
                (!it.hasStopId() || it.stopId==c.stop.id) &&
                    (if(it.hasStopSequence()) it.stopSequence==c.seq else it.hasStopId() && base.calls.count { a->a.stop===c.stop }==1)
            }
            val skipped=change?.scheduleRelationship?.number==1
            if(change?.scheduleRelationship?.number==2) delay=0
            val blank=TripUpdate.StopTimeEvent.getDefaultInstance()
            val arr=time(change?.arrival?:blank,c.arr)
            val dep=time(change?.departure?:blank,c.dep)
            trip.calls.add(Call(c.stop,arr,dep,c.seq,c.board && !skipped,c.exit && !skipped))
        }
        revised[base.id]=trip
    }
    return Timetable(revised,cancelled)
}

data class Condition(val reason:String?,val delay:Int,val arrival:Int)
fun Guidance.condition(cue:Cue,live:Timetable,alerts:Set<String>):Condition {
    val pending=stages.drop(index).mapNotNull { it.ride }
    var reason:String?=null
    var late=0
    var eta=cue.eta
    var previous:Int?=null
    for((i,leg) in pending.withIndex()) {
        val riding=i==0 && stages[index].ride!=null
        val from=live.call(leg,leg.from)
        val to=live.call(leg,leg.to)
        val delay=maxOf(to.arr-leg.to.arr,if(riding) 0 else from.dep-leg.from.dep)
        late=maxOf(late,delay)
        if(leg.trip.id in live.cancelled) reason="Course annulée"
        else if(!to.exit || !riding && !from.board) reason="Arrêt non desservi"
        else if(previous!=null && previous+plan.change+120>from.dep) reason="Correspondance compromise"
        else if(leg.trip.line in alerts && reason==null) reason="Perturbation"
        if(i==pending.lastIndex && leg.trip.id in live.revised) eta=to.arr+plan.after
        previous=to.arr
    }
    return Condition(reason?:if(late>=60) "Retard de ${minutes(late)}" else cue.problem,late,eta)
}

// A change while aboard begins at the next usable platform, never in the
// middle of a road. Retain the current ride up to that platform.
data class Choice(val plan:Plan,val origin:Stop,val aboard:Boolean,val disrupted:Boolean) {
    fun label(lines:Map<String,String>):String {
        val via=if(aboard) "Descendre à ${plan.legs.first().to.stop.name} · " else ""
        val route=plan.legs.drop(if(aboard) 1 else 0).joinToString(" → ") { lines[it.trip.line]?:it.trip.line }
        val first=plan.legs[if(aboard) 1 else 0]
        return "$via$route · arrivée ${clock(plan.arrival)}\n${clock(first.from.dep)} · ${first.from.stop.name} · ${minutes(plan.before+plan.change+plan.after)} à pied"+
            if(disrupted) " · perturbation" else ""
    }
}

data class Options(val blocked:Set<String>,val noSteps:Boolean,val preference:Preference)
fun Network.alternatives(g:Guidance,cue:Cue,point:Stop,day:LocalDate,now:Int,options:Options,
                         alerts:Set<String>,live:Timetable,stage:Int=g.index):List<Choice> {
    if(cue.done || g.plan.legs.isEmpty()) return emptyList()
    val ride=g.stages[stage].ride
    val change=if(ride!=null) {
        val c=cue.nextStop?:return emptyList()
        live.call(ride,c).takeIf { it.exit }?:return emptyList()
    } else null
    val origin=change?.stop?:point
    val start=if(change!=null) maxOf(now,change.arr)+120 else now
    val plans=journeys(origin,g.destination,day,start,options.blocked,options.noSteps,options.preference,
        Mode.TRANSIT,alerts,live,allowTomorrow=false).plans
    val current=g.stages.drop(stage).mapNotNull { it.ride?.trip?.id }
    return plans.mapNotNull { p->
        if(p.estimated || p.legs.map { it.trip.id }==current) return@mapNotNull null
        val affected=p.legs.any { it.trip.line in alerts }
        if(ride==null || change==null) Choice(p,origin,false,affected)
        else {
            if(p.legs.size!=1 || p.legs.first().trip.id==ride.trip.id) return@mapNotNull null
            val prefix=Leg(ride.trip,ride.from,change)
            Choice(Plan(listOf(prefix)+p.legs,Walk(0),p.exit,p.access),ride.from.stop,true,affected)
        }
    }.take(3)
}

// Only match future calls on this exact vehicle, trip and direction.
fun Car.futureStops(trip:Trip,track:Stage):List<Call> {
    if(this.trip!=trip.id || route!=trip.line) return emptyList()
    val left=track.project(measured.point).second
    val distances=track.lengths.runningFold(0.0,Double::plus)
    return trip.calls.drop(1).filter { call->
        val i=track.anchors[call.seq]?:return@filter false
        call.exit && track.path[i].distance(call.stop)<=60 && distances[i]>track.total-left+30
    }
}
fun Network.busGuide(car:Car,stop:Call,tracks:Map<String,Stage>):Guidance? {
    val trip=trips[car.trip]?:return null
    if(stop !in car.futureStops(trip,tracks[trip.shape]?:return null)) return null
    val leg=Leg(trip,trip.calls.first(),stop)
    return Guidance(Plan(listOf(leg),Walk(0),Walk(0),Walk(0)),leg.from.stop,stop.stop,lines,tracks).aboard()
}

// Two verified fixes can straddle the destination without either falling
// inside its 30 m circle. Do not infer this from an animated or stale icon.
fun Car.passedStop(previous:Car,target:Call):Boolean {
    val track=path?:return false
    val dt=time-previous.time
    if(previous.path!==track || previous.trip!=trip || previous.key!=key ||
        dt !in 1..60 || along-previous.along !in 0.0..(dt*18.0+30)) return false
    val i=track.anchors[target.seq]?:return false
    if(track.path[i].distance(target.stop)>60) return false
    val offset=track.lengths.take(i).sum()
    return previous.along<offset && along>=offset
}
