package fr.rayane.tpmmistral

import com.google.transit.realtime.GtfsRealtime.*
import java.net.HttpURLConnection
import java.net.URL
import java.time.*

val paris=ZoneId.of("Europe/Paris")
const val ALERTS="f30614b3-a35b-4c9f-98c9-7450585d3941"
const val POSITIONS="9fe8291c-2fb2-4f89-b578-282ba05dd999"
const val UPDATES="10f2e5d4-6a1b-45e2-897a-5b9044ebb6b3"

fun feed(id:String):List<FeedEntity>? = runCatching {
    val c=URL("https://www.data.gouv.fr/api/1/datasets/r/$id").openConnection() as HttpURLConnection
    c.connectTimeout=5000
    c.readTimeout=8000
    try {
        val msg=c.inputStream.use { FeedMessage.parseFrom(it) }
        require(msg.header.incrementality.number==0)
        if(id!=ALERTS) require(Instant.now().epochSecond-msg.header.timestamp in -60L..300L)
        msg.entityList.filterNot { it.isDeleted }
    } finally { c.disconnect() }
}.getOrNull()

class Notice(val text:String,val lines:Set<String>)
fun Network.notices(entities:List<FeedEntity>,now:Long):List<Notice> =
    entities.filter { it.hasAlert() }.map { it.alert }.filter { a ->
        a.activePeriodCount==0 || a.activePeriodList.any { it.start<=now && (!it.hasEnd() || it.end>now) }
    }.map { a ->
        val ids=a.informedEntityList.mapNotNull {
            it.routeId.ifBlank { it.trip.routeId.ifBlank { trips[it.trip.tripId]?.line } }
        }.toSet()
        val title=a.headerText.translationList.firstOrNull()?.text.orEmpty()
        val detail=a.descriptionText.translationList.firstOrNull()?.text.orEmpty()
        Notice(listOf(ids.joinToString { lines[it]?:it },title,detail).filter(String::isNotBlank).distinct().joinToString(" · "),ids)
    }

fun prediction(u:TripUpdate?,t:Trip,c:Call,midnight:Long):Pair<Int,String> {
    val fallback=c.dep to "théorique"
    if(u==null || (u.trip.hasRouteId() && u.trip.routeId!=t.line)) return fallback
    if(u.trip.scheduleRelationship.number in listOf(3,7)) return c.dep to "annulé"
    if(u.trip.scheduleRelationship.number!=0) return fallback
    val event=u.stopTimeUpdateList.firstOrNull {
        (!it.hasStopId() || it.stopId==c.stop.id) &&
            (if(it.hasStopSequence()) it.stopSequence==c.seq else it.hasStopId() && t.calls.count { p->p.stop==c.stop }==1)
    } ?: return fallback
    if(event.scheduleRelationship.number==1) return c.dep to "arrêt non desservi"
    if(event.scheduleRelationship.number!=0) return fallback
    val d=event.departure
    val time=when {
        d.hasTime() -> d.time-midnight
        d.hasDelay() -> c.dep.toLong()+d.delay
        else -> return fallback
    }
    return if(time in 0L..172799L) time.toInt() to "temps réel" else fallback
}

fun Network.passages(s:Stop,now:ZonedDateTime,entities:List<FeedEntity>?):String {
    val day=now.toLocalDate()
    val start=now.toLocalTime().toSecondOfDay()
    val midnight=day.atStartOfDay(paris).toEpochSecond()
    val active=services(day)
    val updates=entities.orEmpty().filter { it.hasTripUpdate() }.map { it.tripUpdate }.filter {
        (!it.trip.hasStartDate() || it.trip.startDate==day.format(basic)) &&
            (!it.hasTimestamp() || now.toEpochSecond()-it.timestamp in -60L..300L)
    }.associateBy { it.trip.tripId }
    val results=mutableListOf<Pair<Int,String>>()
    for(t in trips.values) if(t.service in active) {
        for(i in 0 until t.calls.lastIndex) {
            val c=t.calls[i]
            if(c.stop!=s || !c.board) continue
            val (time,status)=prediction(updates[t.id],t,c,midnight)
            if(time>=start) results.add(time to "${clock(time)}  ·  ${lines[t.line]} vers ${t.direction}  ·  $status")
        }
    }
    val heading=if(updates.isEmpty()) "Temps réel indisponible · horaires théoriques" else "Prochains passages"
    return "$s\n$heading\n"+results.sortedBy { it.first }.take(8).joinToString("\n"){it.second}
        .ifEmpty { "Aucun autre départ dans le calendrier du jour." }
}

fun boarding(leg:Leg,day:LocalDate,now:Long,rows:List<FeedEntity>):Pair<Int,String> {
    val update=rows.firstOrNull {
        val u=it.tripUpdate
        u.trip.tripId==leg.trip.id && (!u.trip.hasStartDate() || u.trip.startDate==day.format(basic)) &&
            (!u.hasTimestamp() || now-u.timestamp in -5..90)
    }?.tripUpdate
    return prediction(update,leg.trip,leg.from,day.atStartOfDay(paris).toEpochSecond())
}

// Target of https://www.data.gouv.fr/api/1/datasets/r/9fe8291c-2fb2-4f89-b578-282ba05dd999
private const val DIRECT="https://feed-rdtpm-toulon.ratpdev.com/VehiclePosition/GTFS-RT"

fun serverDelay(cache:String?,age:Long,expires:Long,retry:String?,now:Long):Long {
    fun millis(value:Long)=value.coerceIn(0,Long.MAX_VALUE/2000)*1000
    val maxAge=Regex("""(?i)(?:^|,)\s*max-age\s*=\s*"?(\d+)""").find(cache.orEmpty())?.groupValues?.get(1)?.toLongOrNull()
    val ttl=if(maxAge!=null) millis(maxAge-age.coerceAtLeast(0)) else expires-now
    val pause=retry?.trim()?.toLongOrNull()?.let(::millis) ?: runCatching {
        ZonedDateTime.parse(retry,java.time.format.DateTimeFormatter.RFC_1123_DATE_TIME).toInstant().toEpochMilli()-now
    }.getOrDefault(0L)
    return maxOf(0L,ttl,pause)
}

fun pollDelay(errors:Int,elapsed:Long,minimum:Long)=maxOf(minimum,
    if(errors==0) 5000L-elapsed else minOf(120000L,5000L shl errors.coerceAtMost(5)))

class PositionFeed {
    var minimum=0L
        private set
    fun read():List<FeedEntity>? {
        minimum=0
        return runCatching {
            val c=URL(DIRECT).openConnection() as HttpURLConnection
            c.connectTimeout=5000
            c.readTimeout=8000
            try {
                val status=c.responseCode
                minimum=serverDelay(c.getHeaderField("Cache-Control"),c.getHeaderFieldLong("Age",0),
                    c.expiration,c.getHeaderField("Retry-After"),System.currentTimeMillis())
                require(status==200)
                val msg=c.inputStream.use { FeedMessage.parseFrom(it) }
                require(msg.header.incrementality.number==0 && Instant.now().epochSecond-msg.header.timestamp in -60L..300L)
                msg.entityList.filterNot { it.isDeleted }
            } finally { c.disconnect() }
        }.getOrNull()
    }
}
