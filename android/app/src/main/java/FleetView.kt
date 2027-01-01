package fr.rayane.tpmmistral

import android.content.Context
import android.graphics.*
import android.view.View
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import kotlin.math.*

class FleetView(context:Context):View(context) {
    var map:MapLibreMap?=null
    var cars=listOf<Car>()
    var colors=mapOf<String,String>()
        set(value) {
            field=value
            paints=value.mapValues { (_,hex)->runCatching { Color.parseColor(hex) }.getOrDefault(blue) }
        }
    private var paints=mapOf<String,Int>()
    var targets=setOf<String>()
    private val hits=mutableListOf<Pair<RectF,Car>>()
    fun hit(p:PointF)=hits.lastOrNull { it.first.contains(p.x/unit,p.y/unit) }?.second
    private val unit=resources.displayMetrics.density
    private val ink=Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign=Paint.Align.CENTER
        typeface=Typeface.DEFAULT_BOLD
    }
    private val blue=MAJORELLE
    private val glass=Color.rgb(16,28,47)
    private val silver=Color.rgb(201,211,222)
    private val white=Color.WHITE
    private val path=Path()
    override fun onDraw(c:Canvas) {
        hits.clear()
        if(cars.isEmpty()) return
        val m=map?:return
        val camera=m.cameraPosition
        val projection=m.projection
        val near=camera.zoom>=15
        val now=System.currentTimeMillis()/1000.0
        var moving=false
        for(car in if(targets.isEmpty()) cars else cars.sortedBy { it.key in targets }) {
            if(!car.visible(now.toLong()) || car.line.isBlank() || car.line=="?") continue
            val pose=car.pose(now)
            val p=projection.toScreenLocation(LatLng(pose.point.lat,pose.point.lon))
            val x=p.x/unit
            val y=p.y/unit
            if(x !in -60f..width/unit+60 || y !in -60f..height/unit+60) continue
            val selected=car.key in targets
            val radius=if(near) 35f else 20f
            val area=RectF(x-radius,y-(if(near) 49f else radius),x+radius,y+radius)
            if(!selected && camera.zoom<16 && hits.any { RectF.intersects(it.first,area) }) continue
            hits.add(area to car)
            if(car.moving(now)) moving=true
            c.save()
            c.translate(p.x,p.y)
            c.scale(unit,unit)
            if(selected) {
                ink.color=0x77ffb500
                c.drawCircle(0f,0f,radius+6,ink)
                ink.color=0xffffb000.toInt()
                c.drawCircle(0f,0f,radius,ink)
            }
            val color=if(car.age(now.toLong())>=30) Color.DKGRAY else paints[car.route]?:blue
            if(near) model(c,kind(car.line),Math.toRadians(pose.angle-camera.bearing),car.line)
            val yBadge=if(near) -37f else 0f
            val w=max(12f,4f+car.line.length*4f)
            ink.color=white
            c.drawRoundRect(-w-2,yBadge-12,w+2,yBadge+12,12f,12f,ink)
            ink.color=color
            c.drawRoundRect(-w,yBadge-10,w,yBadge+10,10f,10f,ink)
            ink.color=if(Color.luminance(color)>.28) glass else white
            ink.textSize=12f
            c.drawText(car.line,0f,yBadge+4,ink)
            ink.color=white
            c.drawRoundRect(-19f,yBadge+10,19f,yBadge+23,5f,5f,ink)
            ink.color=glass
            ink.textSize=10f
            val prefix=if(pose.estimated) "≈" else ""
            c.drawText("$prefix${car.age(now.toLong()).coerceAtLeast(0)} s",0f,yBadge+20,ink)
            c.restore()
        }
        if(moving) postInvalidateOnAnimation()
    }

    // Orthographic projection of longitudinal, transverse and vertical coordinates.
    private fun model(c:Canvas,type:Kind,angle:Double,line:String) {
        val s=sin(angle).toFloat()
        val t=cos(angle).toFloat()
        fun x(a:Int,b:Int)=s*a+t*b
        fun y(a:Int,b:Int,h:Int)=8f+.64f*(s*b-t*a)-h
        fun face(color:Int,vararg xyz:Int) {
            path.rewind()
            for(i in xyz.indices step 3) {
                val u=x(xyz[i],xyz[i+1])
                val v=y(xyz[i],xyz[i+1],xyz[i+2])
                if(i==0) path.moveTo(u,v) else path.lineTo(u,v)
            }
            path.close()
            ink.color=color
            c.drawPath(path,ink)
        }
        fun box(a:Int,b:Int,w:Int,h:Int,z:Int,side:Int,end:Int,roof:Int) {
            val r=if(s>0) w else -w
            val f=if(t<0) b else a
            face(side,a,r,h,b,r,h,b,r,z,a,r,z)
            face(end,f,-w,h,f,w,h,f,w,z,f,-w,z)
            face(roof,a,-w,z,b,-w,z,b,w,z,a,w,z)
        }
        ink.color=0x4408132b
        c.drawOval(-24f,1f,24f,17f,ink)
        when(type) {
            Kind.BOAT -> {
                face(blue,-27,-10,0,16,-10,0,34,0,1,16,10,0,-27,10,0)
                val r=if(s>0) 10 else -10
                face(blue,-27,r,0,16,r,0,17,r,7,-27,r,7)
                face(white,16,r,0,34,0,1,34,0,8,17,r,7)
                face(white,-27,-10,7,17,-10,7,34,0,8,17,10,7,-27,10,7)
                box(-24,17,9,7,14,glass,glass,white)
                for(i in -22..14 step 7) box(i,i+1,9,7,14,white,white,white)
                for(i in -19..0 step 5) box(i,i+2,6,14,16,blue,blue,blue)
                box(6,16,7,14,21,blue,glass,white)
                box(5,17,8,21,22,silver,silver,white)
            }
            Kind.CABLE -> {
                box(-10,10,9,0,7,blue,blue,blue)
                box(-10,10,9,7,17,glass,glass,white)
                box(-1,1,1,17,25,glass,glass,glass)
                box(-6,6,1,24,26,glass,glass,glass)
            }
            else -> {
                val l=if(type==Kind.MINI) 19 else 30
                val r=if(s>0) 8 else -8
                box(-l,l,8,1,10,silver,blue,white)
                face(blue,-l,r,1,-l,r,10,l-2,r,10,-l+10,r,5,-l+10,r,1)
                for(i in listOf(8-l,l-7)) {
                    ink.color=glass
                    c.drawCircle(x(i,r),y(i,r,2),3.6f,ink)
                    ink.color=silver
                    c.drawCircle(x(i,r),y(i,r,2),1.6f,ink)
                }
                box(-l,l,8,10,18,glass,glass,silver)
                for(i in 5-l until l step 8)
                    face(0xff506277.toInt(),i,r,11,i+1,r,11,i+1,r,17,i,r,17)
                box(-l,l,8,18,19,silver,white,white)
                box(-l+4,1,5,19,21,silver,silver,0xffe6edf7.toInt())
                if(t<0) {
                    face(glass,l,-7,6,l,7,6,l,7,17,l,-7,17)
                    ink.color=0xffffcb50.toInt()
                    ink.textSize=6f
                    c.drawText(line,x(l,0),y(l,0,12),ink)
                    ink.color=white
                    for(i in listOf(-5,5)) c.drawCircle(x(l,i),y(l,i,4),1.3f,ink)
                }
            }
        }
    }
}
