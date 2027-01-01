package fr.rayane.tpmmistral

import java.io.File
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class RegionalTest {
    companion object {
        val n by lazy {
            fun asset(name:String)=File("src/main/assets",name).inputStream()
            Network(asset("mistral-gtfs.zip"),NetworkTest.n.walking,tpmNetworks,::asset)
        }
    }
    private val day=LocalDate.of(2027,1,4)
    private val home=pin(43.1359701,6.0175172)
    private fun station(name:String)=n.stops.values.single { it.rail && it.name==name }

    @Test fun localRightsAndServiceIds() {
        assertEquals(10,n.stops.values.count { it.rail })
        assertTrue("ZOU K6" in n.lines.values)
        assertFalse("ZOU 59" in n.lines.values)
        assertTrue(n.trips.values.filter { ':' in it.line }.all { t->
            t.id.substringBefore(':')==t.service.substringBefore(':') &&
                t.calls.any { a->a.board && t.calls.any { b->b.seq>a.seq && b.exit } }
        })
        assertFalse(n.hasServiceData(station("Toulon"),LocalDate.of(2027,7,5)))
    }
    @Test fun stations() {
        for(s in n.stops.values.filter { it.rail }) {
            val near=n.walking!!.nearby(s,n.stops.values.filter { ':' !in it.id },600,false)
                .filterValues { !it.estimated }.entries.minByOrNull { it.value.meters }
            println("$s -> ${near?.key} ${near?.value?.meters} m")
        }
        for(name in listOf("La Garde","La Pauline","Hyères","Toulon")) {
            val from=station(name)
            val to=station(if(name=="Toulon") "Hyères" else "Toulon")
            val result=n.journeys(from,to,day,7*3600)
            val train=result.plans.first { it.legs.singleOrNull()?.trip?.rail==true }
            assertFalse(result.tomorrow)
            assertFalse(train.estimated)
            println(n.describe(train,7*3600))
            assertTrue(n.departures(from,day.atTime(7,0).atZone(paris),null).any { it.route.startsWith("sncf:") })
        }
    }
    @Test fun mixed() {
        val result=n.journeys(home,station("Hyères"),day,7*3600)
        val mixed=result.plans.filter { it.legs.size==2 && it.legs[1].trip.rail && !it.legs[0].trip.rail }
        println(result.plans.take(6).joinToString("\n") { n.describe(it,7*3600) })
        assertTrue(mixed.any { it.legs.first().trip.line.startsWith("prox:") })
        val p=mixed.first { it.legs.first().trip.line=="0129" }
        println(n.describe(p,7*3600))
        assertFalse(p.estimated)
        assertTrue(p.transfer.path.size>=2)
        assertTrue(p.legs.last().from.dep-p.legs.first().to.arr>=p.change+300)
    }
}
