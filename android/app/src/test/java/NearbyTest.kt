package fr.rayane.tpmmistral
import org.junit.Test
import org.junit.Assert.*
import java.io.File

class NearbyTest {
    @Test fun categories() {
        val assets=File("src/main/assets")
        val boats=File(assets,"boats.txt").readLines().toSet()
        val net=Network(File(assets,"mistral-gtfs.zip").inputStream())
        val index=Places(File(assets,"places.tsv").inputStream(),net.stops.values,boats)
        val center=pin(43.111,5.935)
        for(c in Category.values()) {
            val hits=index.nearby(c,center,null)
            assertTrue(c.title,hits.isNotEmpty())
            assertTrue(hits.all { it.place.type==c.kind && "environ" in it.bearing })
            assertTrue(hits.zipWithNext().all { it.first.distance<=it.second.distance })
            if(c==Category.BOAT) assertEquals(boats,hits.map { it.place.id }.toSet())
        }
        val graph=Walking(File(assets,"walk.bin").inputStream())
        assertTrue(index.nearby(Category.BUS,center,graph).any { it.bearing=="à pied" })
    }
}
