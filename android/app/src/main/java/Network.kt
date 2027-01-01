package fr.rayane.tpmmistral

import java.io.InputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.zip.ZipInputStream
import kotlin.math.*

val basic = DateTimeFormatter.BASIC_ISO_DATE
fun clock(seconds:Int) = "%02d:%02d".format(seconds/3600%24,seconds/60%60) + if(seconds>=86400)" (+1 j)" else ""
fun minutes(s:Int) = "${(s+59)/60} min"
class Stop(val id:String,val name:String,val lat:Double,val lon:Double,val type:String="Arrêt") {
    override fun toString() = name
    fun distance(b:Stop) = hypot((lat-b.lat)*111200,(lon-b.lon)*81200)
    fun walk(b:Stop) = ceil(distance(b)/1.15).toInt()
}
class Call(val stop:Stop,val arr:Int,val dep:Int,val seq:Int,val board:Boolean,val exit:Boolean)
class Trip(val id:String,val line:String,val service:String,val shape:String="") {
    val calls = mutableListOf<Call>()
    val direction get() = calls.last().stop.name
}
class Leg(val trip:Trip,val from:Call,val to:Call)
enum class Mode(val title:String) {
    CAR("Auto"), FOOT("Piéton"), TRANSIT("Transport en commun"), BIKE("Vélo")
}
fun modeOrder(saved:String?):List<Mode> {
    val defaults=listOf(Mode.TRANSIT,Mode.FOOT,Mode.BIKE,Mode.CAR)
    val known=defaults.associateBy { it.name }
    return (saved.orEmpty().split(",").mapNotNull { known[it] }+defaults).distinct()
}
enum class Preference(val title:String) {
    FAST("Plus rapide"), WALK("Moins de marche"), DIRECT("Moins de correspondances");
    val order get()=compareBy<Plan> {
        when(this) {
            FAST -> it.arrival
            WALK -> it.before+it.change+it.after
            DIRECT -> it.legs.size
        }
    }.thenBy { it.arrival }.thenBy { it.before+it.change+it.after }.thenByDescending { it.legs.firstOrNull()?.from?.dep }
}
class Plan(val legs:List<Leg>,val access:Walk,val exit:Walk,val transfer:Walk,start:Int=0) {
    val before=access.seconds
    val after=exit.seconds
    val estimated=access.estimated || exit.estimated || transfer.estimated
    val arrival = (legs.lastOrNull()?.to?.arr?:start)+after
    val change = transfer.seconds
}
private fun seconds(s:String):Int {
    val (h,m,t)=s.split(':')
    return h.toInt()*3600+m.toInt()*60+t.toInt()
}
// Read the unquoted 10-column rows of the local stop_times table without
// allocating 10 strings and two time arrays per call. Other formats fall back.
private fun String.timeAt(offset:Int):Int {
    fun pair(i:Int)=(this[offset+i]-'0')*10+(this[offset+i+1]-'0')
    return pair(0)*3600+pair(3)*60+pair(6)
}
private val csv = Regex(",(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)")
class Network(input:InputStream,val walking:Walking?=null) {
    val stops=linkedMapOf<String,Stop>()
    val lines=mutableMapOf<String,String>()
    val colors=mutableMapOf<String,String>()
    val trips=mutableMapOf<String,Trip>()
    private val calendars=mutableListOf<List<String>>()
    private val exceptions=mutableListOf<List<String>>()

    private fun readCall(row:String):Boolean {
        val tripEnd=row.indexOf(',')
        val a=tripEnd+1
        val b=a+9
        val stop=b+9
        if(tripEnd<=0 || row.length<stop+10 || row[a+2]!=':' || row[a+8]!=',' ||
            row[b+2]!=':' || row[b+8]!=',' || row[row.length-4]!=',' || row[row.length-2]!=',') return false
        val stopEnd=row.indexOf(',',stop)
        val sequenceEnd=row.indexOf(',',stopEnd+1)
        if(stopEnd<0 || sequenceEnd<0) return false
        val trip=trips.getValue(row.substring(0,tripEnd))
        trip.calls.add(Call(stops.getValue(row.substring(stop,stopEnd)),row.timeAt(a),row.timeAt(b),
            row.substring(stopEnd+1,sequenceEnd).toInt(),row[row.length-3]!='1',row.last()!='1'))
        return true
    }

    init {
        // Read the bundled ZIP in two passes: stop_times precedes trips in this feed.
        val bytes=input.use { it.readBytes() }
        for(pass in 0..1) ZipInputStream(bytes.inputStream()).use { z ->
            while(true) {
                val name=z.nextEntry?.name ?: break
                if((name=="stop_times.txt")!=(pass==1) || name !in tables) continue
                val reader=z.bufferedReader()
                reader.readLine()
                while(true) {
                    val raw=reader.readLine() ?: break
                    if(pass==1 && '"' !in raw && readCall(raw)) continue
                    val r=if('"' in raw) raw.split(csv).map { it.trim('"') } else raw.split(',')
                    when(name) {
                        "stops.txt" -> stops[r[0]]=Stop(r[0],r[2],r[3].toDouble(),r[4].toDouble())
                        "routes.txt" -> { lines[r[0]]=r[2]; colors[r[0]]="#"+r[6] }
                        "trips.txt" -> trips[r[2]]=Trip(r[2],r[0],r[1],r[7])
                        "calendar.txt" -> calendars.add(r)
                        "calendar_dates.txt" -> exceptions.add(r)
                        "stop_times.txt" -> trips.getValue(r[0]).calls.add(Call(stops.getValue(r[3]),
                            seconds(r[1]),seconds(r[2]),r[4].toInt(),r[8]!="1",r[9]!="1"))
                    }
                }
            }
        }
        trips.values.forEach { it.calls.sortBy(Call::seq) }
    }
    companion object {
        private val tables=setOf("stops.txt","routes.txt","trips.txt","calendar.txt","calendar_dates.txt","stop_times.txt")
    }
    fun services(day:LocalDate):Set<String> {
        val date=day.format(basic)
        val active=calendars.filter { date in it[8]..it[9] && it[day.dayOfWeek.value]=="1" }.map { it[0] }.toMutableSet()
        exceptions.filter { it[1]==date }.forEach { if(it[2]=="1") active.add(it[0]) else active.remove(it[0]) }
        return active
    }
    fun plans(a:Stop,b:Stop,day:LocalDate,start:Int,blocked:Set<String> = emptySet(),noSteps:Boolean=false,
              preference:Preference=Preference.FAST,mode:Mode=Mode.TRANSIT):List<Plan> =
        journeys(a,b,day,start,blocked,noSteps,preference,mode).plans

    fun journeys(a:Stop,b:Stop,day:LocalDate,start:Int,blocked:Set<String> = emptySet(),noSteps:Boolean=false,
              preference:Preference=Preference.FAST,mode:Mode=Mode.TRANSIT,
              disrupted:Set<String> = emptySet(),live:Timetable=Timetable()):Journeys {
        if(mode==Mode.CAR || mode==Mode.BIKE) return Journeys()
        if(mode==Mode.FOOT) {
            // Exit paths are stored from destination to origin, as for transit.
            val walk=walking?.nearby(b,listOf(a),30000,noSteps)?.get(a)?:return Journeys()
            if(walk.estimated || walk.path.size<2) return Journeys()
            return Journeys(listOf(Plan(emptyList(),Walk(0),walk,Walk(0),start)))
        }
        val active=services(day)
        val usual=transit(a,b,active,start,blocked,noSteps,preference,disrupted,600,live)
        // A short trip as the crow flies may require a longer detour around a
        // closed site. Retry only on mapped paths, leaving normal results intact.
        if(usual.plans.isNotEmpty() || walking==null || active.isEmpty() || (a.id!="" && b.id!="")) return usual
        return transit(a,b,active,start,blocked,noSteps,preference,disrupted,800,live)
    }

    private fun transit(a:Stop,b:Stop,active:Set<String>,start:Int,blocked:Set<String>,noSteps:Boolean,
                        preference:Preference,disrupted:Set<String>,radius:Int,live:Timetable):Journeys {
        val choices=JourneyRanking(preference)
        val first=mutableListOf<Leg>()
        val ends=mutableMapOf<Stop,MutableList<Leg>>()
        fun nearby(p:Stop,others:Collection<Stop>,limit:Int):Map<Stop,Walk> {
            val paths=walking?.nearby(p,others,limit,noSteps)
                ?:return others.filter { p.distance(it)<=limit }.associateWith { Walk(p.walk(it),it!==p) }
            return paths.filterValues { !it.estimated }
        }
        val access=nearby(a,stops.values,if(a.id.isEmpty()) radius else 600)
        val exits=nearby(b,stops.values,if(b.id.isEmpty()) radius else 600)
        if(access.isEmpty() || exits.isEmpty()) return Journeys()
        for(original in trips.values) {
            if(original.service !in active || original.line in blocked || original.id in live.cancelled) continue
            val t=live.revised[original.id]?:original
            val calls=t.calls
            val targets=calls.filter { it.exit && it.stop in exits }
            for((i,c) in calls.withIndex()) {
                if(!c.board || c.dep !in start..86399) continue
                if(c.stop in access && c.dep>=start+access.getValue(c.stop).seconds) {
                    for(j in i+1 until calls.size) {
                        val d=calls[j]
                        if(d.exit && d.arr>c.dep) first.add(Leg(t,c,d))
                    }
                }
                for(d in targets) if(d.seq>c.seq && d.arr>c.dep)
                    ends.getOrPut(c.stop){mutableListOf()}.add(Leg(t,c,d))
            }
        }
        fun offer(legs:List<Leg>,transfer:Walk=Walk(0)) {
            val p=Plan(legs,access.getValue(legs.first().from.stop),exits.getValue(legs.last().to.stop),transfer)
            choices.offer(p)
        }
        ends.values.forEach { it.sortBy { leg->leg.from.dep } }
        val changes=mutableMapOf<Stop,Map<Stop,Walk>>()
        for(l in first) {
            val s=l.to.stop
            if(s in exits) { offer(listOf(l)); if(preference!=Preference.WALK) continue }
            for((other,walk) in changes.getOrPut(s){nearby(s,ends.keys,160)}) {
                val ready=l.to.arr+walk.seconds+120
                val choices=ends.getValue(other)
                val pos=choices.binarySearch { if(it.from.dep<ready) -1 else 1 }.inv()
                for(i in pos until choices.size) {
                    val next=choices[i]
                    if(next.from.dep>ready+3600) break
                    if(next.trip.line!=l.trip.line) offer(listOf(l,next),walk)
                }
            }
        }
        return choices.finish(start,disrupted)
    }
}

data class Journeys(val plans:List<Plan> = emptyList(),val explanation:String?=null)

// Keep BOTH optima before deduplicating by line. Two departures on the same
// line can trade a short walk for a very long wait.
class JourneyRanking(private val preference:Preference) {
    private val fast=mutableMapOf<List<String>,Plan>()
    private val preferred=mutableMapOf<List<String>,Plan>()
    private val byTime=Preference.FAST.order
    private val byChoice=preference.order

    fun offer(p:Plan) {
        val key=p.legs.map { it.trip.line }
        val normal=fast[key]
        if(normal==null || byTime.compare(p,normal)<0) fast[key]=p
        if(preference==Preference.FAST) return
        val old=preferred[key]
        if(old==null || byChoice.compare(p,old)<0) preferred[key]=p
    }

    fun finish(start:Int,disrupted:Set<String>):Journeys {
        val safeFirst=compareBy<Plan> { plan->plan.legs.any { it.trip.line in disrupted } }
        val normal=fast.values.sortedWith(safeFirst.then(byTime))
        if(preferred.isEmpty()) return Journeys(normal)
        val ranked=preferred.values.sortedWith(safeFirst.then(byChoice))
        val fastest=normal.first().arrival
        val extra=ranked.first().arrival-fastest
        if(extra<=minOf((fastest-start)/2,1800)) return Journeys(ranked)
        val mins=(extra+59)/60
        val delay=when {
            mins<60 -> "$mins min"
            mins%60==0 -> "${mins/60} h"
            else -> "${mins/60} h ${mins%60} min"
        }
        return Journeys(normal,"« ${preference.title} » ajouterait $delay. Trajet le plus rapide conservé.")
    }
}
