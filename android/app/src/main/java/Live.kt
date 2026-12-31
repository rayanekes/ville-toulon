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
