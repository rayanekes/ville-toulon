package fr.rayane.tpmmistral

import com.google.transit.realtime.GtfsRealtime.*
import org.junit.Assert.*
import org.junit.Test

class FluidityTest {
    private val a=pin(43.0,6.0)
    private val path=Stage(listOf(a,pin(43.02,6.0)))
    private fun car(start:Double,speed:Double=8.0)=Car("x","","","",path.at(300.0),100,
        speed,path,300.0,path.at(start),120,start,120.25)
    private fun Car.metres(t:Double)=a.distance(pose(t).point)

    @Test fun delayedMeasurementStillMovesAtConstantSpeed() {
        val bus=car(462.0)
        for(i in 0..38) assertEquals(462+i*2.0,bus.metres(120.25+i*.25),.001)
        assertEquals(540.0,bus.metres(150.0),.001)
    }
    @Test fun noJumpEvenForLargeDiscrepancies() {
        for(x in listOf(10.0,900.0)) {
            val bus=car(x,14.0)
            assertEquals(x,bus.metres(120.25),.001)
            for(i in 0..180) {
                val t=120.25+i*.05
                assertTrue(bus.metres(t+.05)-bus.metres(t) in .49.. .901)
            }
        }
    }
    @Test fun progressiveCorrectionBothWays() {
        for(error in listOf(-18.0,18.0)) {
            val bus=car(462+error)
            assertEquals(486+error/2,bus.metres(123.25),.001)
            assertEquals(510.0,bus.metres(126.25),.001)
            assertEquals(518.0,bus.metres(127.25),.001)
        }
    }
    @Test fun smoothedSpeedAndExplicitStop() {
        val net=NetworkTest.n
        val trip=net.trips.values.first { it.line=="28M" }
        var previous=emptyList<Car>()
        fun update(t:Long,d:Double,s:Float):Car {
            val point=path.at(d).point
            val row=FeedEntity.newBuilder().setId("x").setVehicle(VehiclePosition.newBuilder()
                .setTrip(TripDescriptor.newBuilder().setTripId(trip.id)).setTimestamp(t)
                .setPosition(Position.newBuilder().setLatitude(point.lat.toFloat())
                    .setLongitude(point.lon.toFloat()).setSpeed(s))).build()
            previous=net.fleet(listOf(row),mapOf(trip.shape to path),previous,t)
            return previous.single()
        }
        val first=update(100,0.0,6f)
        val second=update(110,100.0,10f)
        assertEquals(first.metres(110.0),second.metres(110.0),.001)
        assertEquals(8.0,second.speed,.05)
        assertSame(second,update(110,100.0,10f))
        assertEquals(6.0,update(120,120.0,2f).speed,.05)
        val stopped=update(130,150.0,0f)
        assertEquals(0.0,stopped.speed,.001)
        assertEquals(150.0,stopped.metres(150.0),.6)
        assertFalse(stopped.moving(150.0))
    }
}
