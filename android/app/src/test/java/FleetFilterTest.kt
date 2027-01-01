package fr.rayane.tpmmistral

import com.google.transit.realtime.GtfsRealtime.*
import org.junit.Assert.*
import org.junit.Test

class FleetFilterTest {
    private val net=NetworkTest.n
    private val trip=net.trips.values.first { it.line=="0001" }
    private val track=Stage(listOf(pin(43.0,6.0),pin(43.01,6.0)))
    private val paths=mapOf(trip.shape to track)

    private fun row(id:String=trip.id,route:String="",east:Double=0.0,north:Double=100.0,
                    bearing:Float=0f,time:Long=100)=FeedEntity.newBuilder().setId("bus")
        .setVehicle(VehiclePosition.newBuilder().setTimestamp(time)
            .setTrip(TripDescriptor.newBuilder().setTripId(id).setRouteId(route))
            .setPosition(Position.newBuilder().setLatitude((43+north/111200).toFloat())
                .setLongitude((6+east/81200).toFloat()).setBearing(bearing).setSpeed(10f)))
        .build()

    @Test fun noGhostAt26Seconds() {
        val rows=listOf(row(""),row("unknown","?"),row("","0001"),row(route="9999"),
            row(route="0002"),row())
        val bus=net.fleet(rows,paths,emptyList(),126).single()
        assertEquals("1",bus.line)
        assertTrue(bus.pose(126.0).estimated)
        assertEquals(360.0,track.path.first().distance(bus.pose(126.0).point),.6)
    }

    @Test fun requiresVerifiableShape() {
        assertTrue(net.fleet(listOf(row()),emptyMap(),emptyList(),126).isEmpty())
        val broken=Stage(listOf(track.path.first(),track.path.first()))
        assertTrue(net.fleet(listOf(row(north=0.0)),mapOf(trip.shape to broken),emptyList(),126).isEmpty())
    }

    @Test fun rejectsOffTrackFixEvenAfterValidFix() {
        val old=net.fleet(listOf(row(east=29.0)),paths,emptyList(),126)
        assertEquals(1,old.size)
        assertTrue(net.fleet(listOf(row(east=31.0,time=110)),paths,old,126).isEmpty())
        assertTrue(net.fleet(listOf(row(north=track.total+40)),paths,old,126).isEmpty())
    }

    @Test fun oppositeBearingCannotSendBusAcrossMap() {
        val old=net.fleet(listOf(row()),paths,emptyList(),110)
        val bus=net.fleet(listOf(row(bearing=180f,time=110)),paths,old,136).single()
        assertEquals(bus.measured,bus.pose(136.0))
        assertFalse(bus.moving(136.0))
    }

    @Test fun oneMarkerForRepeatedVehicleIds() {
        val newer=row(north=150.0,time=110)
        for(rows in listOf(listOf(row(),newer),listOf(newer,row()))) {
            val bus=net.fleet(rows,paths,emptyList(),112).single()
            assertEquals(110L,bus.time)
        }
    }
    @Test fun deletedAndCancelledVehiclesAreHidden() {
        val item=row()
        val cancelled=item.toBuilder().setVehicle(item.vehicle.toBuilder().setTrip(
            item.vehicle.trip.toBuilder().setScheduleRelationship(TripDescriptor.ScheduleRelationship.CANCELED))).build()
        val deleted=item.toBuilder().setIsDeleted(true).build()
        assertTrue(net.fleet(listOf(deleted,cancelled),paths,emptyList(),105).isEmpty())
    }
}
