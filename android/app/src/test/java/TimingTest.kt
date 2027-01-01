package fr.rayane.tpmmistral

import java.time.LocalDate
import org.junit.Test

class TimingTest {
    @Test fun v16() {
        val n=NetworkTest.n
        val a=pin(43.1359701,6.0175172)
        val b=pin(43.0814709,5.9295313)
        repeat(8) { i ->
            for(m in Mode.entries) {
                val begin=System.nanoTime()
                val plans=n.journeys(a,b,LocalDate.of(2027,1,4),26460,mode=m)
                val elapsed=System.nanoTime()-begin
                check(plans.plans.isNotEmpty())
                println("V16 $i $m ${elapsed/1e6} ms")
            }
        }
    }
}
