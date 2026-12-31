package fr.rayane.tpmmistral

import org.junit.Assert.*
import org.junit.Test
import com.google.transit.realtime.GtfsRealtime.*

class LatencyTest {
    @Test fun cadence() {
        assertEquals(4200L,pollDelay(0,800,0))
        assertEquals(0L,pollDelay(0,6100,0))
        assertEquals(10000L,pollDelay(1,800,0))
        assertEquals(120000L,pollDelay(8,800,0))
        assertEquals(180000L,pollDelay(8,800,180000))
    }
    @Test fun cacheAndRetry() {
        assertEquals(27000L,serverDelay("public, Max-Age=30",3,0,"5",0))
        assertEquals(30000L,serverDelay(null,0,5000,"Thu, 1 Jan 1970 00:00:30 GMT",0))
        assertEquals(8000L,serverDelay(null,0,9000,null,1000))
        assertEquals(70000L,serverDelay(null,0,0,"70",0))
    }
    val a=pin(43.0,6.0)
    @Test fun stale() {
        val car=Car("x","","","",Pose(a,0.0),100,1.0)
        assertTrue(car.visible(160))
        assertFalse(car.visible(161))
    }
    @Test fun smoothOffTrack() {
        val car=Car("x","","","",Pose(a,0.0),100,5.0,start=Pose(a,0.0),arrival=110.5,duration=2.0)
        assertEquals(0.0,a.distance(car.pose(110.5).point),.01)
        assertEquals(8.0,a.distance(car.pose(111.5).point),.01)
        assertTrue(car.pose(127.166).point.distance(car.pose(127.167).point)<.03)
    }
    @Test fun speedAroundBend() {
        val n=NetworkTest.n
        val trip=n.trips.values.first { it.line=="28M" }
        val path=Stage(listOf(a,pin(43.0005,6.0),pin(43.0005,6.004)))
        val paths=mapOf(trip.shape to path)
        fun sample(t:Long,d:Double):List<FeedEntity> {
            val p=path.at(d).point
            return listOf(FeedEntity.newBuilder().setId("x").setVehicle(VehiclePosition.newBuilder()
                .setTrip(TripDescriptor.newBuilder().setTripId(trip.id)).setTimestamp(t)
                .setPosition(Position.newBuilder().setLatitude(p.lat.toFloat()).setLongitude(p.lon.toFloat()))).build())
        }
        val old=n.fleet(sample(100,0.0),paths,emptyList(),110)
        val car=n.fleet(sample(120,100.0),paths,old,130).single()
        assertEquals(5.0,car.speed,.05)
        assertTrue(car.pose(132.0).point.distance(path.at(16.0).point)<1)
        assertSame(car,n.fleet(sample(120,100.0),paths,listOf(car),135).single())
    }
}
