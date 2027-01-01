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
class Trip(val id:String,val line:String,val service:String,val shape:String="",private val terminus:String?=null) {
    val calls = mutableListOf<Call>()
    val direction get() = terminus?:calls.last().stop.name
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
class Plan(val legs:List<Leg>,val access:Walk,val exit:Walk,val transfer:Walk,start:Int=0,val road:RoadRoute?=null) {
    val before=access.seconds
    val after=road?.seconds?:exit.seconds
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
class Network(input:InputStream,val walking:Walking?=null,regional:List<String> = emptyList(),asset:((String)->InputStream)?=null) {
    private val car by lazy { asset?.let { Roads(it("car.bin"),Mode.CAR) } }
    private val bike by lazy { asset?.let { Roads(it("bike.bin"),Mode.BIKE) } }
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
        for(name in regional) loadRegion(name,requireNotNull(asset)("$name.paca"),calendars::add,exceptions::add)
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
              disrupted:Set<String> = emptySet(),live:Timetable=Timetable(),allowTomorrow:Boolean=true):Journeys {
        if(mode==Mode.CAR || mode==Mode.BIKE) {
            val route=(if(mode==Mode.CAR) car else bike)?.route(a,b)?:return Journeys()
            return Journeys(listOf(Plan(emptyList(),Walk(0),Walk(0),Walk(0),start,route)))
        }
        if(mode==Mode.FOOT) {
            // Exit paths are stored from destination to origin, as for transit.
            val walk=walking?.direct(a,b,noSteps)?:return Journeys()
            if(walk.estimated || walk.path.size<2) return Journeys()
            return Journeys(listOf(Plan(emptyList(),Walk(0),walk,Walk(0),start)))
        }
        fun search(date:LocalDate,time:Int,alerts:Set<String>,updates:Timetable):Journeys {
            val active=services(date)
            if(active.isEmpty()) return Journeys()
            fun run(radius:Int,change:Int)=transit(a,b,active,time,blocked,noSteps,preference,alerts,radius,updates,change)
            val usual=run(600,160)
            if(usual.plans.isNotEmpty() || walking==null) return usual
            if(a.id.isEmpty() || b.id.isEmpty()) {
                val extended=run(800,160)
                if(extended.plans.isNotEmpty()) return extended
            }
            // Sparse services may require walking from a city stop to a pier.
            // Retain the 2-minute boarding margin and require an actual OSM path.
            return run(800,800)
        }
        val today=search(day,start,disrupted,live)
        val note=serviceNote(day)
        if(today.plans.isNotEmpty() || !allowTomorrow) return today.copy(serviceNote=note)
        // No real-time state (including cancellations) carries to another service day.
        val next=day.plusDays(1)
        val tomorrow=search(next,0,emptySet(),Timetable())
        return if(tomorrow.plans.isEmpty()) today.copy(serviceNote=note)
        else tomorrow.copy(serviceNote=note,tomorrow=true)
    }

    fun hasServiceData(stop:Stop,date:LocalDate):Boolean {
        val prefix=stop.id.substringBefore(':')+":"
        return services(date).any { it.startsWith(prefix) }
    }

    fun serviceNote(date:LocalDate):String? {
        val active=services(date)
        val usual=services(date.plusWeeks(1))
        val scheduled=trips.values.filter { ':' !in it.line && it.service in active }
        val reduced=scheduled.size*2 < trips.values.count { ':' !in it.line && it.service in usual }
        if(date.monthValue==1 && date.dayOfMonth==1 && reduced) {
            val running=scheduled.mapNotNull { lines[it.line] }.toSet()
            val campus=if("191" !in running && "U" !in running) " Pas de 191 ni de U au campus." else ""
            return "Aujourd’hui 1er janvier, service Mistral très réduit.$campus"
        }
        val holiday=frenchHoliday(date)
        return when {
            reduced -> "Aujourd’hui${if(holiday) " férié" else ""}, service Mistral très réduit. Prévoyez plus d’attente."
            holiday -> "Jour férié · les horaires Mistral peuvent changer."
            else -> null
        }
    }

    fun runningLines(date:LocalDate):String {
        val active=services(date)
        val ids=trips.values.filter { ':' !in it.line && it.service in active }.mapNotNull { lines[it.line] }.distinct()
        val (boats,bus)=ids.partition { it.endsWith("M") }
        fun ordered(values:List<String>)=values.sortedBy { it.removeSuffix("M").toIntOrNull()?:999 }.joinToString(", ")
        return listOfNotNull(if(bus.isEmpty()) null else "Lignes "+ordered(bus),
            if(boats.isEmpty()) null else "bateaux "+ordered(boats)).joinToString(" · ")
    }

    // Only the user-facing search mixes a walk with vehicle plans. Mid-ride
    // alternatives and the timetable API require at least one vehicle.
    fun suggestions(a:Stop,b:Stop,day:LocalDate,start:Int,blocked:Set<String> = emptySet(),noSteps:Boolean=false,
                    preference:Preference=Preference.FAST,mode:Mode=Mode.TRANSIT,
                    disrupted:Set<String> = emptySet()):Journeys {
        val result=journeys(a,b,day,start,blocked,noSteps,preference,mode,disrupted)
        if(mode!=Mode.TRANSIT || a.distance(b)<1) return result
        val best=result.plans.firstOrNull()
        val elapsed=best?.let { result.elapsed(it,start) }
        // Two 75 m snap radii. A straight-line lower bound only skips work,
        // never supplies a duration or a displayed distance.
        if(elapsed!=null && (a.distance(b)-150)/1.3>elapsed-120) return result
        val walk=walking?.direct(a,b,noSteps)?:return result
        val gain=elapsed?.minus(walk.seconds)
        if(gain!=null && (gain<120 || gain<300 && gain*100<15*elapsed)) return result
        val foot=Plan(emptyList(),Walk(0),walk,Walk(0),start)
        // Compare the same rounded minutes as the two visible cards.
        val saved=((elapsed?:0)+59)/60-(walk.seconds+59)/60
        val reason=if(elapsed==null) "Aucun transport trouvé aujourd’hui ou demain avec un seul changement. Voici le chemin à pied."
            else "À pied, vous gagnez ${durationLabel(saved*60)}. En transports, comptez ${durationLabel(elapsed)}, attente comprise."
        return result.copy(plans=listOf(foot)+result.plans,walkReason=reason)
    }

    private fun transit(a:Stop,b:Stop,active:Set<String>,start:Int,blocked:Set<String>,noSteps:Boolean,
                        preference:Preference,disrupted:Set<String>,radius:Int,live:Timetable,changeRadius:Int):Journeys {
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
        val stations=ends.keys.filter { it.rail }
        fun connections(s:Stop):Map<Stop,Walk> {
            // Stations and adjacent bus platforms are separate GTFS stops.
            if(s.rail) return nearby(s,ends.keys,maxOf(600,changeRadius))
            val normal=nearby(s,ends.keys,changeRadius)
            if(changeRadius>=600 || stations.none { it.distance(s)<=750 }) return normal
            return normal+nearby(s,stations,600)
        }
        for(l in first) {
            val s=l.to.stop
            if(s in exits) { offer(listOf(l)); if(preference!=Preference.WALK) continue }
            for((other,walk) in changes.getOrPut(s){connections(s)}) {
                val ready=l.to.arr+walk.seconds+120
                val choices=ends.getValue(other)
                val pos=choices.binarySearch { if(it.from.dep<ready) -1 else 1 }.inv()
                for(i in pos until choices.size) {
                    val next=choices[i]
                    if(next.from.dep>ready+3600) break
                    if((l.trip.rail || next.trip.rail) && next.from.dep<ready+180) continue
                    if(next.trip.line!=l.trip.line) offer(listOf(l,next),walk)
                }
            }
        }
        return choices.finish(start,disrupted)
    }
}

data class Journeys(val plans:List<Plan> = emptyList(),val explanation:String?=null,
                    val serviceNote:String?=null,val tomorrow:Boolean=false,val walkReason:String?=null) {
    fun nextDay(p:Plan)=tomorrow && p.legs.isNotEmpty()
    fun elapsed(p:Plan,start:Int)=p.arrival-start+if(nextDay(p)) 86400 else 0
}

// Metropolitan France. Gregorian computus for Easter Monday, Ascension and Pentecost.
private fun frenchHoliday(date:LocalDate):Boolean {
    if(date.monthValue*100+date.dayOfMonth in setOf(101,501,508,714,815,1101,1111,1225)) return true
    val y=date.year
    val a=y%19
    val b=y/100
    val c=y%100
    val h=(19*a+b-b/4-(b-(b+8)/25+1)/3+15)%30
    val l=(32+2*(b%4)+2*(c/4)-h-c%4)%7
    val n=h+l-7*((a+11*h+22*l)/451)+114
    val easter=LocalDate.of(y,n/31,n%31+1)
    return date.dayOfYear-easter.dayOfYear in setOf(1,39,50)
}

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
