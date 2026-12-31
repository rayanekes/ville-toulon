package fr.rayane.tpmmistral

import com.google.transit.realtime.GtfsRealtime.*
import java.io.File
import org.junit.Test
import org.junit.Assert.*

class ReplayTest {
    @Test fun ferryOnBundledShape() {
        val n=NetworkTest.n
        val paths=shapes(File("src/main/assets/mistral-gtfs.zip").inputStream())
        val trip=n.trips.values.first { it.line=="28M" }
        val path=paths.getValue(trip.shape)
        val point=path.at(path.total/2).point
        val row=FeedEntity.newBuilder().setId("sample").setVehicle(
            VehiclePosition.newBuilder().setTimestamp(100)
                .setTrip(TripDescriptor.newBuilder().setTripId(trip.id))
                .setPosition(Position.newBuilder().setLatitude(point.lat.toFloat()).setLongitude(point.lon.toFloat()))
        ).build()
        val rows=listOf(row)
        val ship=n.fleet(rows,paths,emptyList(),110).single()
        assertSame(path,ship.path)
        assertEquals(Kind.BOAT,kind(ship.line))
        assertTrue(n.fleet(rows,paths,listOf(ship),191).isEmpty())
    }
}
