package fr.rayane.tpmmistral
import java.io.File
import java.time.LocalDate
import org.junit.Test
import org.junit.Assert.*

class NetworkTest {
    companion object {
        val n=Network(File("src/main/assets/mistral-gtfs.zip").inputStream(),Walking(File("src/main/assets/walk.bin").inputStream())) { File("src/main/assets",it).inputStream() }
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
    @Test fun places(){
        val index=Places(File("src/main/assets/places.tsv").inputStream(),n.stops.values)
        val center=n.stops.getValue("GACAMN")
        for(q in listOf("IKEA","Intermarché","Campus","Sablettes","Intermarche","Ieka","ik")){
            val hit=index.find(q,center).first()
            assertTrue(hit.toString(),hit.distance<20000 && key(hit.place.name).contains(if(q=="Ieka") "ikea" else key(q)))
        }
    }
    @Test fun pointArrival(){
        val p=pin(43.0796169,5.894427)
        val plan=n.plans(n.stops.getValue("GACAMN"),p,LocalDate.parse("2026-12-31"),28800)
        assertTrue(plan.any { it.after>0 && !it.estimated && it.legs.map { l->l.trip.line }==listOf("0191","0018") })
    }
    @Test fun walkOptions(){
        val origin=pin(43.1359701,6.0175172)
        val campus=n.stops.getValue("GACAMN")
        val graph=n.walking!!
        val walk=graph.nearby(origin,listOf(campus),600,false).getValue(campus)
        assertEquals(389,walk.meters)
        assertTrue(walk.details(),walk.flags and 11==11)
        val alternative=graph.nearby(origin,listOf(campus),600,true)[campus]
        assertTrue(alternative==null || alternative.flags and 1==0)
        val text=n.route(n.stops.getValue("SMPSMS"),n.stops.getValue("TOSTMN"),LocalDate.parse("2026-12-31"),25200,null,true)
        assertTrue(text,text.contains("Bus 18 ") && !text.contains("Bateau"))
    }
    @Test fun directModes(){
        val a=pin(43.1359701,6.0175172)
        val b=n.stops.getValue("GACAMN")
        fun route(mode:Mode,stairs:Boolean=false)=n.plans(a,b,LocalDate.parse("2026-12-31"),28800,noSteps=stairs,mode=mode)
        val p=route(Mode.FOOT).single()
        assertEquals(389,p.exit.meters)
        assertEquals(28800+p.after,p.arrival)
        assertTrue(Guidance(p,a,b,n.lines).stages.single().path[1].distance(a)<100)
        assertTrue(route(Mode.FOOT,true).all { it.exit.flags and 1==0 })
        for(mode in listOf(Mode.CAR,Mode.BIKE)) {
            val direct=route(mode).single()
            assertEquals(mode,direct.road!!.mode)
            assertTrue(direct.road!!.meters>=200)
        }
    }
    @Test fun priorities(){
        for(pref in Preference.values()){
            val plans=n.plans(n.stops.getValue("GACAMN"),n.stops.getValue("SESABN"),
                LocalDate.parse("2026-12-31"),28800,preference=pref)
            val scores=plans.map { when(pref){
                Preference.FAST -> it.arrival
                Preference.WALK -> it.before+it.change+it.after
                Preference.DIRECT -> it.legs.size
            } }
            assertTrue(scores.size>1)
            assertEquals(scores.sorted(),scores)
        }
    }
    @Test fun preferredModes(){
        assertEquals(Mode.TRANSIT,modeOrder(null).first())
        val order=listOf(Mode.BIKE,Mode.CAR,Mode.FOOT,Mode.TRANSIT)
        assertEquals(order,modeOrder(order.joinToString(","){ it.name }))
        assertEquals(order,modeOrder("BIKE,CAR,FOOT,FOOT,UNKNOWN"))
    }
}
