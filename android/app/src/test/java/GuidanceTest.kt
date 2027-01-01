package fr.rayane.tpmmistral

import java.time.LocalDate
import org.junit.Test
import org.junit.Assert.*

class GuidanceTest {
    private val n=NetworkTest.n
    private val a=n.stops.getValue("GACAMN")
    private val b=n.stops.getValue("SESABN")
    private val plan=n.plans(a,b,LocalDate.parse("2026-12-31"),28800).first {
        it.legs.map { l->l.trip.line }==listOf("0191","0018")
    }
    private val g=Guidance(plan,a,b,n.lines)
    @Test fun rideAndTransfer() {
        for(l in plan.legs) {
            assertTrue(g.update(l.from.stop,l.from.dep).title.contains("Prenez"))
            val calls=l.calls
            for(c in calls.drop(1).dropLast(2)) g.update(c.stop,c.arr)
            val prev=calls[calls.lastIndex-1]
            val cue=g.update(prev.stop,prev.arr)
            assertNotNull(cue.warning)
            assertNull(g.update(prev.stop,prev.arr).warning)
            val t=l.to.stop
            val near=pin(t.lat+(prev.stop.lat-t.lat)*0.2,t.lon+(prev.stop.lon-t.lon)*0.2)
            if(t.distance(near) in 31.0..149.0) assertNotNull(g.update(near,l.to.arr-10).warning)
            g.update(t,l.to.arr)
        }
        assertTrue(g.update(b,plan.arrival).done)
    }
    @Test fun deviation() {
        val far=pin(43.1,5.9)
        assertNull(g.update(far,28800).problem)
        assertNotNull(g.update(far,28810).problem)
        assertNull(g.update(a,28820).problem)
    }
    @Test fun missed() {
        assertNotNull(g.update(a,plan.legs.first().from.dep+100).problem)
    }
    @Test fun oppositePlatform() {
        val other=n.stops.getValue("GACAMS")
        val walk=n.walking!!.nearby(other,listOf(a),600,false).getValue(a)
        val route=Guidance(Plan(plan.legs,walk,plan.exit,plan.transfer),other,b,n.lines)
        assertTrue(route.update(other,28800).title.startsWith("Marchez"))
        assertTrue(route.update(a,28900).title.startsWith("Prenez"))
    }
    @Test fun twoWarnings() {
        val l=plan.legs.first()
        val previous=l.calls[l.calls.lastIndex-1]
        g.update(a,l.from.dep)
        g.update(previous.stop,previous.arr).also { assertNotNull(it.warning) }
        val end=l.to.stop
        val ratio=80.0/end.distance(previous.stop)
        val close=pin(end.lat+(previous.stop.lat-end.lat)*ratio,end.lon+(previous.stop.lon-end.lon)*ratio)
        assertNotNull(g.update(close,l.to.arr-10).warning)
        assertNull(g.update(close,l.to.arr-8).warning)
    }
}
