package fr.rayane.tpmmistral
import java.io.File
import java.time.LocalDate
import org.junit.Test
import org.junit.Assert.*

class NetworkTest {
    companion object {
        val n=Network(File("src/main/assets/mistral-gtfs.zip").inputStream())
    }
    private fun ferry(date:String,exclude:Set<String> = emptySet())=n.plans(n.stops.getValue("SMPSMS"),
        n.stops.getValue("TOSTMN"),LocalDate.parse(date),25200,exclude).first().legs.single()
    @Test fun feed(){
        assertEquals(2013,n.stops.size)
        assertEquals(97,n.lines.size)
        assertTrue(n.lines.keys.containsAll(listOf("T","8M","18M","28M")))
    }
    @Test fun sunday(){
        val l=ferry("2027-01-03")
        assertEquals("28M",l.trip.line)
        assertEquals(440*60,l.from.dep)
        assertEquals(462*60,l.to.arr)
    }
    @Test fun holiday(){
        assertEquals(455*60,ferry("2027-01-01").from.dep)
        assertEquals(420*60,ferry("2026-12-31").from.dep)
    }
    @Test fun alternative(){ val options=n.plans(n.stops.getValue("SMPSMS"),n.stops.getValue("TOSTMN"),
            LocalDate.parse("2026-12-31"),25200,setOf("28M"))
        assertTrue(options.isNotEmpty() && options.none { p->p.legs.any { it.trip.line=="28M" } })
        assertTrue(options.any { it.legs.singleOrNull()?.trip?.line=="0018" }) }
    @Test fun campus(){
        val (a,b)=n.plans(n.stops.getValue("GACAMN"),n.stops.getValue("SESABN"),
            LocalDate.parse("2026-12-31"),28800).first { it.legs.map { l->l.trip.line }==listOf("0191","0018") }.legs
        assertEquals("TOSTRN",a.to.stop.id)
        assertEquals(a.to.stop,b.from.stop)
        assertEquals(listOf(499,516,542,572),listOf(a.from.dep,a.to.arr,b.from.dep,b.to.arr).map { it/60 })
    }
}
