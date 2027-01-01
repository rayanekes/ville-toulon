package fr.rayane.tpmmistral

import android.content.Context
import android.graphics.*
import android.view.View
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap

val MAJORELLE=Color.rgb(46,66,201)

class Trace(context:Context):View(context) {
    var map:MapLibreMap?=null
    var route:Guidance?=null
    var fix:Stop?=null
    var accuracy=0f
    private val unit=resources.displayMetrics.density
    private val ink=Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap=Paint.Cap.ROUND; strokeJoin=Paint.Join.ROUND }
    override fun onDraw(canvas:Canvas) {
        val projection=map?.projection?:return
        fun screen(s:Stop)=projection.toScreenLocation(LatLng(s.lat,s.lon))
        fun dot(s:Stop,r:Float,c:Int) {
            val p=screen(s)
            ink.style=Paint.Style.FILL
            ink.color=c
            canvas.drawCircle(p.x,p.y,r,ink)
        }
        route?.stages?.forEach { stage->
            val path=Path()
            // The unverified links from a GPS point/platform to the walking
            // graph are not directions across a road, fence or building.
            val walking=stage.ride==null && route?.plan?.road==null
            val points=if(walking) stage.path.drop(1).dropLast(1) else stage.path
            points.forEachIndexed { i,s->
                val p=screen(s)
                if(i==0 || stage.uncertainCorner(i)) path.moveTo(p.x,p.y) else path.lineTo(p.x,p.y)
            }
            ink.style=Paint.Style.STROKE
            if(walking) ink.pathEffect=DashPathEffect(floatArrayOf(unit,9*unit),0f)
            if(stage.schematic) ink.pathEffect=DashPathEffect(floatArrayOf(5*unit,8*unit),0f)
            ink.strokeWidth=8*unit
            ink.color=Color.WHITE
            canvas.drawPath(path,ink)
            ink.strokeWidth=5*unit
            ink.color=MAJORELLE
            canvas.drawPath(path,ink)
            ink.pathEffect=null
            for(i in stage.platforms) {
                val s=stage.path[i]
                dot(s,5*unit,inkBlue)
                dot(s,3*unit,Color.WHITE)
            }
        }
        route?.let { g->
            g.plan.road?.let {
                dot(it.points.first(),6*unit,Color.WHITE)
                dot(it.points.first(),4*unit,MAJORELLE)
                dot(it.points.last(),6*unit,Color.WHITE)
                dot(it.points.last(),4*unit,MAJORELLE)
            }
            dot(g.origin,8*unit,Color.WHITE)
            dot(g.origin,5*unit,Color.rgb(0,110,92))
            dot(g.destination,9*unit,Color.WHITE)
            dot(g.destination,6*unit,Color.rgb(198,20,61))
        }
        fix?.let {
            dot(it,(accuracy/projection.getMetersPerPixelAtLatitude(it.lat)).toFloat(),0x552068ff)
            dot(it,11*unit,Color.WHITE)
            dot(it,8*unit,inkBlue)
        }
    }
    private val inkBlue=MAJORELLE
}
