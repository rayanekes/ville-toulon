package fr.rayane.tpmmistral

import com.google.transit.realtime.GtfsRealtime.*
import java.io.File
import java.time.ZonedDateTime
import org.junit.Assert.*
import org.junit.Test

class NightTest {
    private val net=NetworkTest.n
    private val campus=net.stops.getValue("GACAMN")
    private val time=ZonedDateTime.of(2026,12,31,16,46,0,0,paris)

    @Test fun pinnedPlatformsRoundTripAndDoNotIncludeGps() {
        val a=net.stops.getValue("GAHVIE")
        val b=net.stops.getValue("GAHVIO")
        val hall=Stop("","Mairie de Toulon",43.120331,5.932523,"Mairie")
        val saved=listOf(a,b,hall,b).joinToString("\n"){ it.shortcutKey()!! }
        val items=shortcuts("$saved\nstop\tmissing\nplace\tbad",net.stops)
        assertEquals(3,items.size)
        assertSame(a,items[0])
        assertSame(b,items[1])
        assertEquals(hall.shortcutKey(),items[2].shortcutKey())
        assertNull(Stop("","Ma position",43.1,5.9,"Précision ± 5 m").shortcutKey())
        assertNull(pin(43.1,5.9).shortcutKey())
    }

    @Test fun compareWalkingAndWaiting() {
        val p=net.plans(campus,pin(43.120331,5.932523),time.toLocalDate(),time.toLocalTime().toSecondOfDay()).first()
        assertEquals("Direct · 8 min à pied",p.comparison())
        assertEquals("39 min",durationLabel(p.arrival-time.toLocalTime().toSecondOfDay()))
        val q=Plan(p.legs+p.legs,Walk(30),Walk(60),Walk(90))
        assertEquals("1 changement · 3 min à pied",q.comparison())
        assertEquals("1 h 1 min",durationLabel(3601))
        assertEquals("2 h",durationLabel(7200))
    }

    @Test fun departuresDistinguishLiveCancelledAndStale() {
        val trip=net.trips.getValue("5813092")
        val call=trip.calls.single { it.stop===campus }
        fun rows(age:Long,cancel:Boolean=false):List<FeedEntity> {
            val descriptor=TripDescriptor.newBuilder().setTripId(trip.id)
            if(cancel) descriptor.scheduleRelationship=TripDescriptor.ScheduleRelationship.CANCELED
            val update=TripUpdate.newBuilder().setTrip(descriptor).setTimestamp(time.toEpochSecond()-age)
                .addStopTimeUpdate(TripUpdate.StopTimeUpdate.newBuilder().setStopSequence(call.seq)
                    .setDeparture(TripUpdate.StopTimeEvent.newBuilder().setDelay(60)))
            return listOf(FeedEntity.newBuilder().setId("1").setTripUpdate(update).build())
        }
        val live=net.departures(campus,time,rows(30))
        assertEquals(call.dep+60,live.single { it.status=="temps réel" }.time)
        assertTrue(live.zipWithNext().all { (a,b)->a.time<=b.time })
        assertTrue(net.departures(campus,time,rows(30,true)).any { it.cancelled && it.route=="0191" })
        assertTrue(net.departures(campus,time,rows(301)).all { it.status=="théorique" })
    }

    @Test fun bundledCallsKeepTheirTimesAndPlatforms() {
        assertEquals(384991,net.trips.values.sumOf { it.calls.size })
        val trip=net.trips.getValue("5813092")
        val c=trip.calls.single { it.seq==8 }
        assertSame(campus,c.stop)
        assertEquals(16*3600+56*60,c.dep)
        assertTrue(c.exit && c.board)
    }

    @Test fun bendsAreNotStopsOrEarlyAlightingWarnings() {
        val p=net.plans(campus,pin(43.120331,5.932523),time.toLocalDate(),time.toLocalTime().toSecondOfDay()).first()
        val paths=shapes(File("src/main/assets/mistral-gtfs.zip").inputStream())
        val g=Guidance(p,campus,pin(43.120331,5.932523),net.lines,paths)
        val stage=g.stages[1]
        val leg=p.legs.single()
        println("191 · ${stage.path.size} points, ${stage.platforms.size} arrêts · ${stage.total} m")
        assertTrue(stage.path.size>100)
        assertTrue(stage.total in 7550.0..7850.0)
        assertEquals(leg.calls.size,stage.platforms.size)
        assertEquals(leg.calls.size,leg.stage(null).path.size)
        assertEquals(leg.calls.size,leg.stage(paths.values.first()).path.size)
        g.update(campus,leg.from.dep)
        for(c in leg.calls.drop(1).dropLast(2)) {
            val cue=g.update(c.stop,c.arr)
            assertNull(cue.problem)
            assertNull(cue.warning)
        }
        val prev=leg.calls[leg.calls.size-2]
        assertNotNull(g.update(prev.stop,prev.arr).warning)
        assertTrue(g.update(leg.to.stop,leg.to.arr).title.startsWith("Marchez"))
    }

    @Test fun campusSidesAndMapCoverage() {
        val places=Places("".byteInputStream(),net.stops.values)
        assertTrue(places.displayName(campus).endsWith("côté nord"))
        assertTrue(places.displayName(net.stops.getValue("GACAMS")).endsWith("côté sud"))
        assertTrue(net.stops.values.all { it.inMapArea() })
        assertTrue(pin(43.02,6.42).inMapArea())
        assertFalse(pin(43.35,6.42).inMapArea())
    }

    @Test fun replayLocalSampleIfSupplied() {
        val sample=System.getenv("MISTRAL_REPLAY")?:return
        val msg=FeedMessage.parseFrom(File(sample).readBytes())
        val shapes=shapes(File("src/main/assets/mistral-gtfs.zip").inputStream())
        val now=msg.header.timestamp+5
        val cars=net.fleet(msg.entityList,shapes,emptyList(),now)
        println("Horodatage ${java.time.Instant.ofEpochSecond(now-5).atZone(paris)} · ${cars.size}/${msg.entityCount} véhicules · ${cars.count { it.moving(now.toDouble()) }} mobiles")
        assertEquals(cars.size,cars.distinctBy { it.key }.size)
        for(c in cars) {
            assertTrue(c.line.isNotBlank() && c.line!="?" && c.visible(now))
            val track=shapes.getValue(net.trips.getValue(c.trip).shape)
            assertTrue(track.project(c.measured.point).first<30)
            for(i in 0..60) assertTrue(track.project(c.pose(now+i*.5).point).first<30)
        }
    }
}
