package fr.rayane.tpmmistral

import java.io.DataInputStream
import java.io.InputStream
import java.util.PriorityQueue
import kotlin.math.*

class RoadRoute(val mode:Mode,val points:List<Stop>,private val times:List<Double>) {
    private val stage=Stage(points)
    val meters=stage.total
    val seconds=ceil(times.sum()).toInt()

    // Interpolate on the current street. A motorway kilometre and a residential
    // kilometre do not represent the same remaining time.
    fun remaining(left:Double):Int {
        var distance=left
        var time=0.0
        for(i in times.indices.reversed()) {
            if(distance<=0) break
            val length=stage.lengths[i]
            time+=times[i]*min(1.0,distance/length)
            distance-=length
        }
        return ceil(time).toInt()
    }
    fun details(a:Stop,b:Stop)=buildString {
        append("${mode.title} · ${distanceLabel(meters)} · ${durationLabel(seconds)} environ")
        val first=a.distance(points.first())
        val last=b.distance(points.last())
        if(first>=15) append("\nDébut du tracé à ${distanceLabel(first)} du départ à vol d’oiseau")
        if(last>=15) append("\nFin du tracé à ${distanceLabel(last)} de l’arrivée à vol d’oiseau")
        append(if(mode==Mode.CAR) "\nHors trafic et stationnement" else "\nSans correction de pente")
        append(" · vérifiez la signalisation")
    }
}

// Directed adjacency lists packed by android/roads.py. The route cost can
// favour cycleways, while time and distance always use the selected edges.
class Roads(input:InputStream,private val mode:Mode) {
    private val data=DataInputStream(input.buffered(65536))
    private val count=data.readInt()
    private val edges=data.readInt()
    private val lat=IntArray(count)
    private val lon=IntArray(count)
    private val local=BooleanArray(count)
    private val offsets=IntArray(count+1)
    private val target=IntArray(edges)
    private val seconds=FloatArray(edges)
    private val penalty=ByteArray(edges)
    init {
        require(mode==Mode.CAR || mode==Mode.BIKE)
        data.use {
            for(n in lat.indices) {
                lat[n]=it.readInt()
                lon[n]=it.readInt()
                local[n]=it.readBoolean()
                offsets[n+1]=offsets[n]+it.readUnsignedByte()
                for(i in offsets[n] until offsets[n+1]) {
                    target[i]=it.readInt()
                    seconds[i]=it.readFloat()
                    penalty[i]=it.readByte()
                }
            }
        }
        check(offsets.last()==edges)
    }
    private fun snap(p:Stop):Int {
        var best=-1
        var limit=if(mode==Mode.CAR) 200.0 else 120.0
        for(n in lat.indices) {
            if(!local[n]) continue
            val y=lat[n]/1e7
            val dy=(y-p.lat)*111100
            if(abs(dy)>limit) continue
            val x=lon[n]/1e7
            val d=hypot(dy,(x-p.lon)*81300)
            if(d<limit && !touchesAv83(p,y,x)) { best=n; limit=d }
        }
        return best
    }
    private data class Step(val node:Int,val cost:Double)
    fun route(a:Stop,b:Stop):RoadRoute? {
        val start=snap(a)
        val end=snap(b)
        if(start<0 || end<0 || start==end) return null
        val costs=DoubleArray(count) { Double.POSITIVE_INFINITY }
        val parent=IntArray(count)
        val incoming=IntArray(count)
        val queue=PriorityQueue(compareBy(Step::cost))
        costs[start]=0.0
        queue.add(Step(start,0.0))
        while(queue.isNotEmpty()) {
            val (u,c)=queue.remove()
            if(c!=costs[u]) continue
            if(u==end) {
                val path=mutableListOf<Stop>()
                val times=mutableListOf<Double>()
                var n=u
                while(true) {
                    path.add(pin(lat[n]/1e7,lon[n]/1e7))
                    if(n==start) break
                    times.add(seconds[incoming[n]].toDouble())
                    n=parent[n]
                }
                return RoadRoute(mode,path.asReversed(),times.asReversed())
            }
            for(i in offsets[u] until offsets[u+1]) {
                val v=target[i]
                val next=c+seconds[i]*(penalty[i].toInt() and 255)
                if(next<costs[v]) {
                    costs[v]=next
                    parent[v]=u
                    incoming[v]=i
                    queue.add(Step(v,next))
                }
            }
        }
        return null
    }
}
