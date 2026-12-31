package fr.rayane.tpmmistral

import java.io.InputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.zip.ZipInputStream
import kotlin.math.*

val basic = DateTimeFormatter.BASIC_ISO_DATE
fun clock(seconds:Int) = "%02d:%02d".format(seconds/3600%24,seconds/60%60) + if(seconds>=86400)" (+1 j)" else ""
fun minutes(s:Int) = "${(s+59)/60} min"
class Stop(val id:String,val name:String,val lat:Double,val lon:Double) {
    override fun toString() = "$name · $id"
    fun distance(b:Stop) = hypot((lat-b.lat)*111200,(lon-b.lon)*81200)
    fun walk(b:Stop) = ceil(distance(b)/1.15).toInt()
}
class Call(val stop:Stop,val arr:Int,val dep:Int,val seq:Int,val board:Boolean,val exit:Boolean)
class Trip(val id:String,val line:String,val service:String) {
    val calls = mutableListOf<Call>()
    val direction get() = calls.last().stop.name
}
class Leg(val trip:Trip,val from:Call,val to:Call)
class Plan(val legs:List<Leg>,val before:Int,val after:Int) {
    val arrival = legs.last().to.arr+after
    val change = if(legs.size==1) 0 else legs.first().to.stop.walk(legs.last().from.stop)
}
private fun seconds(s:String):Int {
    val (h,m,t)=s.split(':')
    return h.toInt()*3600+m.toInt()*60+t.toInt()
}
private val csv = Regex(",(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)")
class Network(input:InputStream) {
    val stops=linkedMapOf<String,Stop>()
    val lines=mutableMapOf<String,String>()
    val trips=mutableMapOf<String,Trip>()
    private val calendars=mutableListOf<List<String>>()
    private val exceptions=mutableListOf<List<String>>()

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
                    val r=if('"' in raw) raw.split(csv).map { it.trim('"') } else raw.split(',')
                    when(name) {
                        "stops.txt" -> stops[r[0]]=Stop(r[0],r[2],r[3].toDouble(),r[4].toDouble())
                        "routes.txt" -> lines[r[0]]=r[2]
                        "trips.txt" -> trips[r[2]]=Trip(r[2],r[0],r[1])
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
    fun plans(a:Stop,b:Stop,day:LocalDate,start:Int,blocked:Set<String> = emptySet()):List<Plan> {
        val active=services(day)
        val first=mutableListOf<Leg>()
        val ends=mutableMapOf<Stop,MutableList<Leg>>()
        val access=stops.values.filter { a.distance(it)<=600 }.toSet()
        val exits=stops.values.filter { b.distance(it)<=600 }.toSet()
        for(t in trips.values) {
            if(t.service !in active || t.line in blocked) continue
            val calls=t.calls
            val targets=calls.filter { it.exit && it.stop in exits }
            for((i,c) in calls.withIndex()) {
                if(!c.board || c.dep !in start..86399) continue
                if(c.stop in access && c.dep>=start+a.walk(c.stop)) {
                    for(j in i+1 until calls.size) {
                        val d=calls[j]
                        if(d.exit && d.arr>c.dep) first.add(Leg(t,c,d))
                    }
                }
                for(d in targets) if(d.seq>c.seq && d.arr>c.dep)
                    ends.getOrPut(c.stop){mutableListOf()}.add(Leg(t,c,d))
            }
        }
        val best=mutableMapOf<List<String>,Plan>()
        fun offer(legs:List<Leg>) {
            val p=Plan(legs,a.walk(legs.first().from.stop),b.walk(legs.last().to.stop))
            val key=legs.map { it.trip.line }
            val old=best[key]
            if(old==null || compareValuesBy(p,old,{it.arrival},{it.before+it.change+it.after},{-it.legs.first().from.dep})<0)
                best[key]=p
        }
        ends.values.forEach { it.sortBy { leg->leg.from.dep } }
        val nearby=mutableMapOf<Stop,List<Stop>>()
        for(l in first) {
            val s=l.to.stop
            if(s in exits) { offer(listOf(l)); continue }
            for(other in nearby.getOrPut(s){ends.keys.filter { s.distance(it)<=160 }}) {
                val ready=l.to.arr+s.walk(other)+120
                val choices=ends.getValue(other)
                val pos=choices.binarySearch { if(it.from.dep<ready) -1 else 1 }.inv()
                for(i in pos until choices.size) {
                    val next=choices[i]
                    if(next.from.dep>ready+3600) break
                    if(next.trip.line!=l.trip.line) offer(listOf(l,next))
                }
            }
        }
        return best.values.sortedBy { it.arrival+300*(it.legs.size-1) }
    }
}
