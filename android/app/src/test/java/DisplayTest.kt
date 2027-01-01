package fr.rayane.tpmmistral

import com.google.transit.realtime.GtfsRealtime.*
import org.junit.Test
import org.junit.Assert.*
import java.time.LocalDate

class DisplayTest {
    private val n=NetworkTest.n
    private val day=LocalDate.parse("2026-12-31")
    private fun stop(id:String)=n.stops.getValue(id)
    @Test fun campusVisible(){
        val text=n.route(stop("GACAMN"),stop("SESABN"),day,28800,null)
        assertTrue(text,text.contains("191 + 18 ") && text.contains("À Strasbourg"))
    }
    @Test fun searchAndFerry(){
        assertTrue(key("Ponton St Mandrier").contains(key("Saint-Mandrier")))
        assertEquals(key("Sablettes"),key("Les Sablettes"))
        val text=n.route(stop("SMSMAT"),stop("TOSTMN"),day,25200,null)
        assertTrue(text,text.contains("Bateau 28M"))
    }
    @Test fun disruption(){
        val alert=Alert.newBuilder().addInformedEntity(EntitySelector.newBuilder().setRouteId("28M"))
            .setHeaderText(TranslatedString.newBuilder().addTranslation(TranslatedString.Translation.newBuilder().setText("Simulation")))
        val news=n.notices(listOf(FeedEntity.newBuilder().setId("1").setAlert(alert).build()),1)
        val text=n.route(stop("SMPSMS"),stop("TOSTMN"),day,25200,news)
        assertTrue(text,text.substringBefore("Trajets touchés").contains("Bus 18 "))
        assertTrue(text,text.substringAfter("Trajets touchés").contains("Bateau 28M"))
    }
    @Test fun realtime(){
        val t=n.trips.values.first { it.line=="28M" }
        val c=t.calls.first()
        val u=TripUpdate.newBuilder().setTrip(TripDescriptor.newBuilder().setTripId(t.id))
            .addStopTimeUpdate(TripUpdate.StopTimeUpdate.newBuilder().setStopId(c.stop.id).setStopSequence(c.seq)
                .setDeparture(TripUpdate.StopTimeEvent.newBuilder().setDelay(90))).build()
        val leg=Leg(t,c,t.calls.last())
        fun rows(time:Long)=listOf(FeedEntity.newBuilder().setId("1").setTripUpdate(u.toBuilder().setTimestamp(time)).build())
        assertEquals(c.dep+90 to "temps réel",boarding(leg,day,100,rows(95)))
        assertEquals(c.dep to "théorique",boarding(leg,day,200,rows(95)))
        assertEquals(c.dep+90 to "temps réel",prediction(u,t,c,0))
        assertEquals(c.dep to "théorique",prediction(null,t,c,0))
        assertEquals(c.dep to "théorique",prediction(u.toBuilder().clearStopTimeUpdate().build(),t,c,0))
    }
}
