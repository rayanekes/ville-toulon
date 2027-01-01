package fr.rayane.tpmmistral

import java.io.DataInputStream
import java.io.InputStream
import java.util.PriorityQueue
import kotlin.math.*

// Same exclusion as scripts/build_walk.py, including connectors outside the graph.
private fun touchesAv83(a:Stop,lat:Double,lon:Double)=
    min(a.lon,lon)<=6.00806 && max(a.lon,lon)>=6.00465 &&
    min(a.lat,lat)<=43.13902 && max(a.lat,lat)>=43.13576

class Walk(val seconds:Int,val estimated:Boolean=false,val meters:Int=0,val flags:Int=0,val path:List<Stop> = emptyList(),
           val segments:List<Int> = emptyList()) {
    fun details()=buildString {
        append(durationLabel(seconds))
        if(estimated) append(" · distance estimée · accès à vérifier sur place")
        if(meters>0) append(" · ${distanceLabel(meters.toDouble())}")
        if(flags and 1!=0) append(" · escaliers")
        if(flags and 2!=0) append(" · pont")
        if(flags and 4!=0) append(" · passage piéton")
        if(flags and 16!=0) append(" · trottoirs à vérifier sur place")
        if(flags and 8!=0) append(" · accès UTLN à vérifier")
    }
}
class Walking(input:InputStream) {
    private val source=DataInputStream(input.buffered())
    private val count=source.readInt()
    private val edges=source.readInt()
    private val lat=IntArray(count)
    private val lon=IntArray(count)
    private val offsets=IntArray(count+1)
    private val target=IntArray(edges)
    private val flags=ByteArray(edges)
    private val length=FloatArray(edges)
    private val cells=HashMap<Int,IntRange>()
    init {
        source.use {
            for(i in lat.indices) {
                lat[i]=it.readInt()
                lon[i]=it.readInt()
                val cell=lat[i]/10000*10000+lon[i]/10000
                cells[cell]=(cells[cell]?.first?:i)..i
                offsets[i+1]=offsets[i]+it.readInt()
                for(j in offsets[i] until offsets[i+1]) {
                    target[j]=it.readInt()
                    length[j]=it.readFloat()
                    flags[j]=it.readByte()
                }
            }
        }
    }
    private fun snap(p:Stop):Int {
        var best=-1
        var distance=75.0
        val cell=(p.lat*1000).toInt()*10000+(p.lon*1000).toInt()
        for(x in -1..1) for(y in -1..1) {
            val range=cells[cell+x+10000*y]?:continue
            for(i in range) {
                val d=hypot((lat[i]/1e7-p.lat)*111100,(lon[i]/1e7-p.lon)*81300)
                if(d<=distance && !touchesAv83(p,lat[i]/1e7,lon[i]/1e7)) { best=i; distance=d }
            }
        }
        return best
    }
    private data class Step(val node:Int,val cost:Double,val meters:Double,val features:Int=0)
    fun nearby(p:Stop,others:Collection<Stop>,radius:Int,noSteps:Boolean):Map<Stop,Walk> {
        val result=mutableMapOf<Stop,Walk>()
        val from=snap(p)
        val goals=mutableMapOf<Int,MutableList<Stop>>()
        for(s in others) {
            val d=p.distance(s)
            if(d>radius+150) continue
            if(s===p) { result[s]=Walk(0); continue }
            val to=snap(s)
            if(from<0 || to<0) {
                if(!noSteps && d<=radius && !touchesAv83(p,s.lat,s.lon))
                    result[s]=Walk(p.walk(s),true,d.roundToInt())
            } else goals.getOrPut(to){mutableListOf()}.add(s)
        }
        if(goals.isEmpty()) return result
        val queue=PriorityQueue(compareBy(Step::cost))
        val costs=hashMapOf(from to 0.0)
        val parent=mutableMapOf<Int,Int>()
        val incoming=mutableMapOf<Int,Int>()
        queue.add(Step(from,0.0,0.0))
        while(queue.isNotEmpty() && goals.isNotEmpty()) {
            val (u,c,m,features)=queue.remove()
            if(c!=costs[u]) continue
            if(m<=radius) goals.remove(u)?.forEach {
                val nodes=generateSequence(u){ node->parent[node] }.toList().asReversed()
                result[it]=Walk(if(c==0.0) 60 else ceil(c/1.3).toInt(),false,m.roundToInt(),features,
                    nodes.map { node->pin(lat[node]/1e7,lon[node]/1e7) },nodes.drop(1).map { node->incoming.getValue(node) })
            }
            for(i in offsets[u] until offsets[u+1]) {
                val d=length[i]
                val bits=flags[i].toInt()
                val stairs=bits and 1!=0
                if(noSteps && stairs) continue
                val next=c+if(stairs) 2*d else d
                val v=target[i]
                if(next<=2*radius && next<(costs[v]?:Double.MAX_VALUE)) {
                    costs[v]=next
                    parent[v]=u
                    incoming[v]=bits
                    queue.add(Step(v,next,m+d,features or bits))
                }
            }
        }
        return result
    }
}
