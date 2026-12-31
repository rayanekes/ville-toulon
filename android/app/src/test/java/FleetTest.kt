package fr.rayane.tpmmistral

import org.junit.Test
import org.junit.Assert.*

class FleetTest {
    private val a=pin(43.0,6.0)
    private val b=pin(43.001,6.0)
    private val c=pin(43.001,6.001)
    private val path=Stage(listOf(a,b,c))
    private fun car(track:Stage?=null)=Car("1","2","3","0003",Pose(a,0.0),100,12.0,track)

    @Test fun angles() {
        assertEquals(0.0,heading(a,b),.001)
        assertEquals(90.0,heading(b,c),.001)
        assertEquals(270.0,heading(c,b),.001)
    }
    @Test fun interpolation() {
        val bus=Car("1","2","3","0003",Pose(c,90.0),100,0.0,path,path.total,Pose(a,0.0),100,0.0)
        val middle=bus.pose(100.0+path.total/12)
        assertTrue(middle.estimated)
        assertEquals(path.total/2,a.distance(middle.point),.01)
        assertEquals(a.lon,middle.point.lon,.00001)
        assertFalse(bus.pose(140.0).estimated)
    }
    @Test fun bounds() {
        assertEquals(360.0,a.distance(car().pose(160.0).point),.01)
        assertEquals(81.2,b.distance(car(path).pose(160.0).point),.01)
        assertEquals(car(path).pose(120.0).point.lon,car(path).pose(160.0).point.lon,.00001)
    }
    @Test fun ageAndExpiry() {
        assertEquals(12L,car().age(112))
        assertTrue(car().fresh(190))
        assertFalse(car().fresh(191))
        assertFalse(car().fresh(90))
    }
    @Test fun models() {
        assertEquals(Kind.MINI,kind("98"))
        assertEquals(Kind.BUS,kind("1"))
        assertEquals(Kind.CABLE,kind("T"))
        for(line in listOf("8M","18M","28M")) assertEquals(Kind.BOAT,kind(line))
    }
}
