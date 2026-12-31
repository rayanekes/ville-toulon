package fr.rayane.tpmmistral

import org.junit.Test
import org.junit.Assert.*
import java.time.LocalDate

class MissionTest {
    private val a=pin(43.1,6.0)
    private val b=pin(43.102,6.0)
    private val start=28800
    private fun plan(minutes:Int,walk:Int,vararg lines:String):Plan {
        val arrival=start+minutes*60
        return Plan(lines.map { Leg(Trip("trip",it,""),Call(a,start,start,0,true,true),
            Call(b,arrival,arrival,1,true,true)) },Walk(walk),Walk(0),Walk(0))
    }
    private fun rank(pref:Preference,vararg plans:Plan,alerts:Set<String> = emptySet())=
        JourneyRanking(pref).apply { plans.forEach(::offer) }.finish(start,alerts)

    @Test fun shortTripInsteadOf94Minutes() {
        val quick=plan(10,180,"191","98")
        val result=rank(Preference.WALK,plan(94,0,"191","98"),quick)
        assertSame(quick,result.plans.first())
        assertTrue(result.explanation!!.contains("1 h 24 min"))
    }
    @Test fun bothLimitsAndDirectPreference() {
        val quick=plan(10,120,"191","18")
        assertNull(rank(Preference.WALK,quick,plan(15,0,"98")).explanation)
        assertSame(quick,rank(Preference.DIRECT,quick,plan(16,0,"98")).plans.first())
        val long=plan(90,120,"18")
        assertSame(long,rank(Preference.WALK,long,plan(121,0,"98")).plans.first())
        assertNull(rank(Preference.WALK,long,plan(120,0,"98")).explanation)
    }
    @Test fun neverRestoreDisruptedLineForSpeed() {
        val safe=plan(25,150,"18")
        val result=rank(Preference.WALK,plan(10,0,"28M"),safe,plan(94,0,"98"),alerts=setOf("28M"))
        assertSame(safe,result.plans.first())
        assertNotNull(result.explanation)
    }
    @Test fun directionDistanceAndPassedCrossing() {
        val x=pin(43.101,6.0)
        val y=pin(43.1011,6.0)
        val walk=Walk(180,path=listOf(b,y,x,a),segments=listOf(0,4,0))
        val g=Guidance(Plan(emptyList(),Walk(0),walk,Walk(0)),a,b,emptyMap())
        val far=g.marker(a,90.0)!!
        assertFalse(far.bridge)
        assertEquals(111.2,far.meters,0.2)
        assertEquals(-90.0,far.angle,0.01)
        assertEquals(2.0,relativeAngle(1.0,359.0),0.01)
        val near=g.marker(pin(43.1008,6.0),null)!!
        assertTrue(near.scale>far.scale)
        assertEquals(0.0,near.angle,0.01)
        assertNull(g.marker(y,0.0))
        assertNull(g.marker(pin(43.1008,6.001),0.0))
    }
    @Test fun realBridgeAndNoMarkerOnBoard() {
        val n=NetworkTest.n
        val home=pin(43.1359701,6.0175172)
        val campus=n.stops.getValue("GACAMN")
        val day=LocalDate.parse("2026-12-31")
        val route=n.plans(home,campus,day,start,mode=Mode.FOOT).single()
        val g=Guidance(route,home,campus,n.lines)
        val bridge=g.stages.single().landmarks.first { it.bridge }
        assertTrue(bridge.offset in 250.0..330.0)
        assertTrue(g.marker(g.stages.single().at(bridge.offset-20).point,null)!!.bridge)
        val plan=n.plans(campus,n.stops.getValue("SESABN"),day,start).first()
        val transit=Guidance(plan,campus,n.stops.getValue("SESABN"),n.lines)
        val l=plan.legs.first()
        transit.update(l.from.stop,l.from.dep)
        assertNull(transit.marker(l.from.stop,null))
        transit.update(l.calls[1].stop,l.calls[1].arr)
        assertNull(transit.marker(l.calls[1].stop,null))
    }
    @Test fun realCrossingAtValgoraInBothDirections() {
        val n=NetworkTest.n
        val home=pin(43.1359701,6.0175172)
        val parking=pin(43.1389696,6.0102134)
        for((from,to) in listOf(home to parking,parking to home)) {
            val p=n.plans(from,to,LocalDate.parse("2026-12-31"),start,mode=Mode.FOOT).single()
            val g=Guidance(p,from,to,n.lines)
            val stage=g.stages.single()
            val crossing=stage.landmarks.first { !it.bridge }
            val here=stage.at(crossing.offset-15).point
            val marker=g.marker(here,heading(here,crossing.point))!!
            assertFalse(marker.bridge)
            assertEquals(0.0,marker.angle,0.01)
            assertTrue(marker.meters in 1.0..16.0)
        }
    }
    @Test fun walkBeforeBoardingAndWaiting() {
        val trip=Trip("1","98","day")
        val end=pin(43.105,6.0)
        trip.calls.add(Call(b,start+300,start+300,0,true,true))
        trip.calls.add(Call(end,start+600,start+600,1,true,true))
        val x=pin(43.101,6.0)
        val y=pin(43.1011,6.0)
        val leg=Leg(trip,trip.calls.first(),trip.calls.last())
        val access=Walk(180,path=listOf(a,x,y,b),segments=listOf(0,4,0))
        val g=Guidance(Plan(listOf(leg),access,Walk(0),Walk(0)),a,end,mapOf("98" to "98"))
        assertEquals(111.2,g.marker(a,0.0)!!.meters,0.2)
        g.update(b,start+275)
        assertNull(g.marker(a,0.0))
        g.update(pin(43.103,6.0),start+400)
        assertEquals(1,g.index)
        assertNull(g.marker(a,0.0))
    }
    @Test fun satelliteAndLateFailure() {
        val s=Satellite()
        assertNull(s.source)
        val first=s.enable()
        assertTrue(s.disable(first))
        val second=s.enable()
        assertFalse(s.disable(first))
        assertFalse(s.disable("var"))
        assertEquals(second,s.source)
        assertTrue(s.disable(second))
        assertNull(s.source)
    }
}
