package fr.rayane.tpmmistral

import java.io.File
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.*

class PemTest {
    private val n=NetworkTest.n
    private val home=pin(43.1359701,6.0175172)
    private val campus=n.stops.getValue("GACAMN")
    private val day=LocalDate.of(2027,1,1)
    private val monday=day.plusDays(3)
    private val morning=7*3600+21*60
    private val evening=16*3600+46*60
    companion object {
        private val index by lazy { Places(File("src/main/assets/places.tsv").inputStream(),NetworkTest.n.stops.values) }
    }
    private val name="Pôle des écoles Méditerranée"
    private val pem=index.find(name,home).first().place

    @Test fun gateAndPierStayDistinct() {
        val old=Stop("",name,43.073925,5.941713,"École")
        val exits=n.walking!!.nearby(old,n.stops.values,1200,false).values.filterNot { it.estimated }
        assertEquals(871,exits.minOf { it.meters })
        assertTrue(pem.name.contains("Saint-Mandrier"))
        assertTrue(pem.distance(pin(43.0814709,5.9295313))<1)
        assertSame(pem,index.find("pem",home).first().place)
        assertEquals(pem.shortcutKey(),shortcuts(old.shortcutKey(),n.stops).single().shortcutKey())
        val pier=n.stops.getValue("SMPEMS")
        assertTrue(index.find("pem",home).any { it.place===pier })
        assertTrue(pem.distance(pier)>75)
    }

    private fun checkTrip(a:Stop,d:LocalDate,t:Int):Plan {
        val result=n.journeys(a,pem,d,t)
        assertFalse(result.tomorrow)
        if(d==day) assertTrue(result.serviceNote!!.contains("service Mistral très réduit"))
        else assertNull(result.serviceNote)
        val p=result.plans.first()
        println("$d ${clock(t)} $a "+n.describe(p,t))
        assertFalse(p.estimated)
        assertTrue(p.legs.all { it.trip.service in n.services(d) && it.from.board && it.to.exit })
        assertTrue(p.legs.first().from.dep>=t+p.before)
        assertTrue(p.legs.last().from.dep>=p.legs.first().to.arr+p.change+120)
        assertEquals(569,p.exit.meters)
        assertEquals("28M",p.legs.last().trip.line)
        return p
    }

    @Test fun holidayUsesRealLongTransfer() {
        val p=checkTrip(home,day,morning)
        assertEquals("0002",p.legs.first().trip.line)
        assertEquals(622,p.transfer.meters)
        assertEquals("12:31",clock(p.legs.first().from.dep))
        assertEquals("13:40",clock(p.legs.last().from.dep))
        assertEquals("14:09",clock(p.arrival))
        checkTrip(campus,day,morning)
    }

    @Test fun normalDayBothTimes() {
        for(a in listOf(home,campus)) {
            for((t,time) in listOf(morning to "08:29",evening to "17:59")) {
                val p=checkTrip(a,monday,t)
                assertEquals("U",p.legs.first().trip.line)
                assertEquals(time,clock(p.arrival))
            }
        }
    }

    @Test fun nextServiceDayOnlyWhenNecessary() {
        val late=23*3600+59*60
        val tomorrow=n.journeys(home,pem,day,late)
        assertTrue(tomorrow.tomorrow)
        val p=tomorrow.plans.first()
        println("Demain "+n.describe(p,p.legs.first().from.dep-p.before))
        assertTrue(n.route(home,pem,day,late,null).contains("Demain"))
        assertTrue(p.legs.all { it.trip.service in n.services(day.plusDays(1)) })
        assertTrue(p.legs.first().from.dep in p.before..(10*3600))
        assertTrue(n.journeys(home,pem,day,late,allowTomorrow=false).plans.isEmpty())
        val land=n.journeys(home,pem,day,morning,blocked=setOf("8M","18M","28M"))
        assertTrue(land.tomorrow)
        assertTrue(land.plans.none { trip->trip.legs.any { it.trip.line.endsWith("M") } })
    }

    @Test fun aroundTheHarbourOnFoot() {
        for(a in listOf(home,campus)) {
            val p=n.plans(a,pem,day,morning,mode=Mode.FOOT).single()
            val w=p.exit
            println("$a · ${w.meters} m · ${w.seconds} s · ${w.details()}")
            assertTrue(w.meters in 24000..30000 && w.seconds in 18000..24000)
            assertFalse(w.estimated)
            assertTrue(w.flags and 16!=0 && w.flags and 32!=0)
            assertTrue(w.path.minOf { it.lon }<5.89)
            assertTrue(w.path.last().distance(a)<75 && w.path.first().distance(pem)<1)
            assertEquals(w.path.size-1,w.segments.size)
            val distances=w.path.zipWithNext(Stop::distance)
            assertEquals(w.meters.toDouble(),distances.sum(),45.0)
            val time=distances.zip(w.segments).sumOf { (m,f)->m*(if(f and 1!=0) 2 else 1)/1.3 }
            assertEquals(time,w.seconds.toDouble(),40.0)
        }
    }

    @Test fun gpsAroundCampus() {
        for(a in listOf(pin(43.137563,6.01576),pin(43.138275,6.01697))) {
            for(m in Mode.entries) {
                val result=n.journeys(a,pem,day,morning,mode=m)
                assertFalse("$m ${a.lat}",result.plans.isEmpty())
                assertFalse(result.tomorrow)
            }
        }
    }

    @Test fun driveAndCycleWithGps() {
        for(mode in listOf(Mode.CAR,Mode.BIKE)) {
            for(a in listOf(home,campus)) {
                val p=n.plans(a,pem,day,morning,mode=mode).single()
                val road=p.road!!
                val g=Guidance(p,a,pem,n.lines)
                val stage=g.stages.single()
                println("$mode $a · ${road.meters.roundToInt()} m · ${road.seconds} s · ${road.points.size} points")
                assertTrue(road.meters in 21000.0..32000.0)
                assertTrue(road.seconds in if(mode==Mode.CAR) 1200..3900 else 4800..9000)
                assertEquals(road.meters,stage.total,0.01)
                assertTrue(stage.path.size>300 && stage.path.minOf { it.lon }<5.90)
                assertTrue(stage.path.first().distance(a)<200 && stage.path.last().distance(pem)<15)
                println("Tracé depuis ${stage.path.first().lat},${stage.path.first().lon} via ${stage.at(stage.total/2).point.let { "${it.lat},${it.lon}" }}")
                if(a===home) {
                    repeat(2) { assertTrue(g.update(a,morning).title.contains("début du tracé")) }
                }
                val start=g.update(stage.path.first(),morning)
                assertTrue(start.title.contains(mode.title))
                assertEquals(p.arrival,start.eta)
                val half=g.update(stage.at(stage.total/2).point,morning)
                assertTrue(half.meters in 9000.0..16000.0 && half.eta in morning+1 until p.arrival)
                assertTrue(g.update(stage.path.last(),p.arrival).done)
                val back=n.plans(pem,a,day,morning,mode=mode).single().road!!
                assertNotEquals(road.meters,back.meters,1.0)
            }
        }
    }
}
