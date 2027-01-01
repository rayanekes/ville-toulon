package fr.rayane.tpmmistral

import java.io.File
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class SuggestionTest {
    private val n=RegionalTest.n
    private val home=pin(43.1359701,6.0175172)
    private val campus=n.stops.getValue("GACAMN")
    private val day=LocalDate.of(2027,1,1)
    private val start=26460

    @Test fun holidayCoverage() {
        val note=n.serviceNote(day)!!
        assertTrue(note.contains("très réduit") && note.contains("Pas de 191 ni de U"))
        assertEquals("Lignes 1, 2, 3, 11, 12, 29, 39, 67, 70, 72, 102, 103 · bateaux 8M, 28M",n.runningLines(day))
        val campusLines=n.departures(campus,day.atStartOfDay(paris),null).map { n.lines[it.route] }
        assertTrue(campusLines.contains("2"))
        assertFalse(campusLines.contains("191"))
        assertNotNull(n.serviceNote(LocalDate.of(2027,3,29)))
        assertNull(n.serviceNote(day.plusDays(3)))
    }

    @Test fun walkWinsIncludingInitialWait() {
        val r=n.suggestions(home,campus,day,start)
        val foot=r.plans.first()
        assertTrue(foot.legs.isEmpty())
        assertEquals(389,foot.exit.meters)
        assertTrue(foot.exit.path.size>2)
        assertTrue(r.walkReason!!.contains("attente comprise"))
        val bus=r.plans[1]
        assertTrue(bus.legs.isNotEmpty())
        assertTrue(r.elapsed(bus,start)>r.elapsed(foot,start)+120)
        println("${foot.exit.details()} · ${r.walkReason} · ${n.describe(bus,start)}")
    }

    @Test fun tomorrowOnlyAppliesToVehicles() {
        val r=n.suggestions(home,campus,day,86399)
        assertTrue(r.tomorrow)
        assertFalse(r.nextDay(r.plans.first()))
        assertTrue(r.nextDay(r.plans[1]))
        assertEquals(r.plans.first().exit.seconds,r.elapsed(r.plans.first(),86399))
        assertEquals(r.plans[1].arrival+1,r.elapsed(r.plans[1],86399))
    }

    @Test fun noVehicleAndNoPath() {
        val foot=n.suggestions(home,campus,day,start,n.lines.keys)
        assertTrue(foot.plans.single().legs.isEmpty())
        assertTrue(foot.walkReason!!.contains("Aucun transport"))
        val none=n.suggestions(home,pin(44.0,6.0),day,start)
        assertTrue(none.plans.isEmpty())
        assertTrue(none.serviceNote!!.contains("1er janvier"))
    }

    @Test fun ferryStillFirst() {
        val r=n.suggestions(n.stops.getValue("SMPSMS"),n.stops.getValue("TOSTMN"),day,25200)
        assertEquals("28M",r.plans.first().legs.single().trip.line)
    }

    @Test fun railSearchAndDistances() {
        val places=Places(File("src/main/assets/places.tsv").inputStream(),n.stops.values)
        for(q in listOf("gare de Toulon","gare d’Hyères","La Pauline","gare la garde","TER La Pauline")) {
            val result=places.find(q,home).first()
            assertTrue(q,result.place.rail)
            assertTrue("à vol d’oiseau" in result.toString())
        }
        val s=n.stops.values.single { it.rail && it.name=="La Pauline" }
        val walk=n.walking!!.nearby(s,listOf(n.stops.getValue("GAGPAE")),600,false).values.single()
        assertFalse(walk.estimated)
        assertTrue(walk.path.size>2)
        println("Parvis La Pauline · ${walk.details()}")
    }
}
