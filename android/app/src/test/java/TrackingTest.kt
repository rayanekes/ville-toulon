package fr.rayane.tpmmistral

import com.google.transit.realtime.GtfsRealtime.*
import java.io.File
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class TrackingTest {
    private val net=NetworkTest.n
    private val day=LocalDate.of(2026,12,31)
    private val now=day.atStartOfDay(paris).toEpochSecond()+60000
    private val trip=net.trips.getValue("5813092")
    private val from=trip.calls.single { it.seq==8 }
    private val to=trip.calls.single { it.seq==18 }
    private val plan=Plan(listOf(Leg(trip,from,to)),Walk(0),Walk(0),Walk(0))
    private fun guide()=Guidance(plan,from.stop,to.stop,net.lines,tracks)
    private val options=Options(emptySet(),false,Preference.FAST)
    companion object {
        private val tracks by lazy { shapes(File("src/main/assets/mistral-gtfs.zip").inputStream()) }
    }
    private fun table(age:Long=0,cancel:Boolean=false,skip:Boolean=false,date:String="20261231"):Timetable {
        val d=TripDescriptor.newBuilder().setTripId(trip.id).setRouteId(trip.line).setStartDate(date)
        if(cancel) d.scheduleRelationship=TripDescriptor.ScheduleRelationship.CANCELED
        val stop=TripUpdate.StopTimeUpdate.newBuilder().setStopSequence(from.seq)
            .setDeparture(TripUpdate.StopTimeEvent.newBuilder().setDelay(300))
        if(skip) stop.scheduleRelationship=TripUpdate.StopTimeUpdate.ScheduleRelationship.SKIPPED
        val update=TripUpdate.newBuilder().setTrip(d).setTimestamp(now-age).addStopTimeUpdate(stop)
        return net.timetable(listOf(FeedEntity.newBuilder().setId("1").setTripUpdate(update).build()),day,now)
    }
    @Test fun countPlatformsAndWarnOnlyAtLastStop() {
        val g=guide().aboard()
        for(c in plan.legs.single().calls.dropLast(1)) {
            val cue=g.update(c.stop,c.dep)
            assertEquals(to.seq-c.seq,cue.remaining)
            assertEquals(c.seq+1,cue.nextStop!!.seq)
            assertEquals(cue.remaining==1,cue.alighting)
            assertEquals(cue.alighting,cue.title.contains("STOP"))
            assertNull(g.update(c.stop,c.dep).warning)
        }
        assertTrue(g.update(to.stop,to.arr).done)
    }
    @Test fun realStopsEvenAfterMissedGpsFixes() {
        val g=guide().aboard()
        val path=g.stages[1]
        val pos=path.lengths.take(path.platforms[5]).sum()+80
        val cue=g.update(path.at(pos).point,from.dep+600)
        assertEquals(5,cue.remaining)
        assertEquals(14,cue.nextStop!!.seq)
    }
    @Test fun remoteBusStartsMidTripAndCannotTargetThePast() {
        val car=Car("x",trip.id,"191",trip.line,Pose(from.stop,0.0),now,0.0)
        val future=car.futureStops(trip,tracks.getValue(trip.shape))
        assertTrue(to in future)
        assertTrue(future.none { it.seq<=8 })
        assertNull(net.busGuide(car,from,tracks))
        val g=net.busGuide(car,to,tracks)!!
        assertEquals(10,g.update(from.stop,from.dep).remaining)
        assertTrue(g.update(trip.calls[16].stop,trip.calls[16].dep).alighting)
        assertTrue(g.update(to.stop,to.arr).done)
    }
    @Test fun ferryDoesNotInstructToPushStop() {
        val t=net.trips.values.first { it.line=="28M" }
        val l=Leg(t,t.calls[0],t.calls[1])
        val g=Guidance(Plan(listOf(l),Walk(0),Walk(0),Walk(0)),l.from.stop,l.to.stop,net.lines).aboard()
        val cue=g.update(l.from.stop,l.from.dep)
        assertTrue(cue.alighting)
        assertFalse(cue.title.contains("STOP"))
    }
    @Test fun realtimeDelayFlowsToArrivalAndExpires() {
        val g=guide()
        val cue=g.update(from.stop,from.dep)
        val status=g.condition(cue,table(),emptySet())
        assertEquals(300,status.delay)
        assertEquals(to.arr+300,status.arrival)
        assertEquals("Retard de 5 min",status.reason)
        assertTrue(table(age=91).revised.isEmpty())
        assertTrue(table(date="20261230").revised.isEmpty())
        assertEquals(60960,from.dep)
        assertNull(g.condition(cue,Timetable(),emptySet()).reason)
    }
    @Test fun cancellationSkippedPlatformAndAlerts() {
        val g=guide()
        val cue=g.update(from.stop,from.dep)
        assertEquals("Arrêt non desservi",g.condition(cue,table(skip=true),emptySet()).reason)
        assertEquals("Course annulée",g.condition(cue,table(cancel=true),emptySet()).reason)
        assertEquals("Perturbation",g.condition(cue,Timetable(),setOf(trip.line)).reason)
        val changes=net.alternatives(g,cue,from.stop,day,60000,options,emptySet(),table(cancel=true))
        assertTrue(changes.isNotEmpty())
        assertFalse(changes.any { it.plan.legs.any { l->l.trip.id==trip.id } })
        assertEquals(0,g.index)
    }
    @Test fun alternativesInMotionKeepCurrentRideToNextPlatform() {
        val g=guide().aboard()
        val cue=g.update(from.stop,from.dep)
        val choices=net.alternatives(g,cue,from.stop,day,from.dep,options,setOf(trip.line),Timetable())
        assertTrue(choices.isNotEmpty())
        for(choice in choices) {
            assertTrue(choice.aboard)
            val (ride,next)=choice.plan.legs
            assertSame(trip,ride.trip)
            assertSame(cue.nextStop,ride.to)
            assertTrue(next.from.dep>=ride.to.arr+120+choice.plan.change)
            assertFalse(choice.plan.estimated)
        }
        assertEquals(1,g.index)
    }

    @Test fun skippedAlightingDoesNotPromptStop() {
        val copy=Trip(trip.id,trip.line,trip.service,trip.shape)
        copy.calls.addAll(trip.calls.map {
            if(it===to) Call(it.stop,it.arr,it.dep,it.seq,false,false) else it
        })
        val cue=guide().aboard().update(trip.calls[16].stop,trip.calls[16].dep,Timetable(mapOf(copy.id to copy)))
        assertFalse(cue.alighting)
        assertNull(cue.warning)
        assertNotNull(cue.problem)
    }
    @Test fun confirmedPassageBetweenReportsOnly() {
        val track=tracks.getValue(trip.shape)
        val offset=track.lengths.take(track.anchors.getValue(to.seq)).sum()
        fun sample(position:Double,dt:Long=0,key:String="bus")=
            Car(key,trip.id,"191",trip.line,track.at(position),now+dt,0.0,track,position)
        val before=sample(offset-50)
        assertTrue(sample(offset+50,12).passedStop(before,to))
        assertFalse(sample(offset+50,61).passedStop(before,to))
        assertFalse(sample(offset+50,12,"other").passedStop(before,to))
        assertFalse(sample(offset+500,3).passedStop(before,to))
    }
    @Test fun cannotBoardCancelledVehicle() {
        val g=guide()
        val cancelled=table(cancel=true)
        assertTrue(g.update(from.stop,from.dep,cancelled).detail.contains("annulée"))
        g.update(trip.calls[8].stop,from.dep+90,cancelled)
        assertEquals(0,g.index)
    }
}
