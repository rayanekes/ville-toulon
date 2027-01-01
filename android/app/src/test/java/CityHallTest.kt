package fr.rayane.tpmmistral

import java.io.File
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class CityHallTest {
    private val n=NetworkTest.n
    private val day=LocalDate.of(2026,12,31)
    private val start=(16*60+46)*60
    // Approximate map positions, not recorded GPS fixes.
    private val parking=Stop("","Ma position",43.137563,6.01576)
    private val roundabout=Stop("","Ma position",43.138275,6.01697)
    private val coudon=pin(43.1359701,6.0175172)
    private val campus=n.stops.getValue("GACAMN")
    private val origins=listOf(parking,roundabout,coudon,campus)
    private val index by lazy { Places(File("src/main/assets/places.tsv").inputStream(),n.stops.values) }
    private fun cityHall(a:Stop)=index.find("Hôtel de Ville",a).first().place

    @Test fun searchFromCampus() {
        val mairie=index.find("Mairie de Toulon",parking).first().place
        assertEquals("Mairie",mairie.type)
        assertTrue(mairie.distance(pin(43.120331,5.932523))<10)
        for (a in origins) assertSame(mairie,cityHall(a))
        for (q in listOf("hotel de ville toulon","Hôtel de Ville de Toulon")) {
            assertSame(q,mairie,index.find(q,parking).firstOrNull()?.place)
        }
    }

    @Test fun namesakesRemainSelectable() {
        val hits=index.find("Hôtel de Ville",parking).map { it.place }
        val platforms=index.find("Hôtel de Ville La Garde",parking).map { it.place }
        for (id in listOf("GAHVIE","GAHVIO")) {
            val stop=n.stops.getValue(id)
            assertTrue(stop in hits && stop in platforms)
            assertTrue(stop.placeLabel.contains("La Garde"))
            assertEquals(1,index.nearby(Category.BUS,stop,null).count { it.place===stop })
        }
        val other=index.find("Hôtel de Ville La Farlède",parking).first().place
        assertTrue(other in hits && other.name.contains("La Farlède"))
        assertTrue(other.distance(pin(43.166874,6.043419))<10)
    }

    @Test fun walkToCityHall() {
        for (a in origins) {
            val b=cityHall(a)
            val p=n.plans(a,b,day,start,mode=Mode.FOOT).single()
            assertFalse(p.estimated)
            assertTrue(p.exit.meters in 6800..12000)
            assertTrue(p.exit.path.first().distance(b)<75 && p.exit.path.last().distance(a)<75)
            assertTrue(p.exit.details().contains("trottoirs à vérifier"))
            println("${a.lat} · ${p.exit.details()} · ${p.after} s")
        }
    }

    private fun report(p:Plan,t:Int) {
        println(n.describe(p,t)+"${p.arrival-t} s · "+p.legs.map { it.trip.id })
        assertFalse(p.estimated)
    }

    @Test fun transitToCityHall() {
        for (a in origins) {
            val b=cityHall(a)
            val results=Preference.entries.associateWith { n.journeys(a,b,day,start,preference=it) }
            val fast=results.getValue(Preference.FAST).plans.first().arrival-start
            assertTrue(fast in 1800..2700)
            for ((pref,result) in results) {
                val p=result.plans.first()
                println("${a.lat} · ${pref.title} · ${result.explanation.orEmpty()}")
                report(p,start)
                assertTrue(p.arrival-start<=fast+minOf(1800,fast/2))
                val leg=p.legs.single()
                assertEquals("0191",leg.trip.line)
                assertTrue(leg.trip.service in n.services(day))
                assertEquals("TOSTRN",leg.to.stop.id)
                assertTrue(start+p.before<=leg.from.dep)
                assertTrue(p.exit.meters in 500..600)
                if(pref==Preference.WALK) assertNotNull(result.explanation)
            }
        }
    }

    @Test fun disruptionChangesOrderWithoutRemovingOptions() {
        val options=n.journeys(parking,cityHall(parking),day,start,disrupted=setOf("0191")).plans
        assertTrue(options.first().legs.none { it.trip.line=="0191" })
        assertTrue(options.any { p->p.legs.any { it.trip.line=="0191" } })
    }

    @Test fun ikeaViaValgoraWithoutAv83() {
        val ikea=index.find("IKEA",coudon).first().place
        val stop=n.stops.getValue("VAVAGN")
        val excluded=n.stops.getValue("VAAVUN")
        assertFalse(n.walking!!.nearby(ikea,listOf(excluded),800,false).containsKey(excluded))
        for (b in listOf(ikea,stop)) {
            val walk=n.plans(coudon,b,day,start,mode=Mode.FOOT).single()
            assertTrue(walk.exit.meters in 1800..2500)
            report(walk,start)
            val bus=n.plans(coudon,b,day,start).first()
            report(bus,start)
            assertEquals("0002",bus.legs.single().trip.line)
            assertSame(stop,bus.legs.single().to.stop)
            if(b===ikea) assertTrue(bus.exit.meters in 601..800)
        }
    }

    @Test fun boatAndSablettesIncludingLastWalk() {
        val boat=n.plans(n.stops.getValue("SMPSMS"),n.stops.getValue("TOSTMN"),day,25200).first()
        assertEquals("28M",boat.legs.single().trip.line)
        assertEquals(22*60,boat.legs.single().to.arr-boat.legs.single().from.dep)
        report(boat,25200)
        val trip=n.plans(campus,n.stops.getValue("SESABN"),day,28800).first {
            it.legs.map { l->l.trip.line }==listOf("0191","0018")
        }
        assertEquals("TOSTRN",trip.legs.first().to.stop.id)
        assertSame(trip.legs.first().to.stop,trip.legs.last().from.stop)
        report(trip,28800)
    }
}
