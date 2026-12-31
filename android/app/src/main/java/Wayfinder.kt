package fr.rayane.tpmmistral

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.view.View
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.graphics.PathParser
import kotlin.math.*

// The arrow uses the walking course, independently of camera rotation and panning.
class Wayfinder(context:Context,ink:Int,accent:Int):LinearLayout(context) {
    private val unit=resources.displayMetrics.density
    private val caption=TextView(context).apply {
        setTextColor(ink)
        textSize=13f
        setTypeface(typeface,Typeface.BOLD)
    }
    private val symbol=object:View(context) {
        private val arrow=PathParser.createPathFromPathData("M0 -10 L7 8 L0 5 L-7 8 Z")!!
        private val bridge=PathParser.createPathFromPathData("M1 17V6M17 17V6M0 10H18M1 16Q9 7 17 16M5 10V7M13 10V7M0 7H18")!!
        private val crossing=PathParser.createPathFromPathData("M1 16L4 6M6 16L8 6M11 16L12 6M16 16V6")!!
        private val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color=accent
            strokeCap=Paint.Cap.ROUND
        }
        override fun onDraw(canvas:Canvas) {
            val m=marker?:return
            canvas.scale(unit,unit)
            canvas.save()
            canvas.translate(21f+wave*1.6f,21f)
            val s=m.scale.toFloat()*(1f+wave*.033f)
            canvas.scale(s,s)
            canvas.rotate(angle)
            paint.style=Paint.Style.FILL
            if(m.meters>4) canvas.drawPath(arrow,paint) else canvas.drawCircle(0f,0f,4f,paint)
            canvas.restore()
            canvas.translate(43f,10f)
            paint.style=Paint.Style.STROKE
            paint.strokeWidth=if(m.bridge) 1.7f else 2.4f
            canvas.drawPath(if(m.bridge) bridge else crossing,paint)
        }
    }
    private var marker:Marker?=null
    private var angle=0f
    private var wave=0f
    private val pulse=ValueAnimator.ofFloat(0f,1f).apply {
        duration=2800
        repeatCount=ValueAnimator.INFINITE
        interpolator=android.view.animation.LinearInterpolator()
        addUpdateListener {
            wave=sin(it.animatedFraction*2*PI).toFloat()
            val target=marker?.angle?.toFloat()?:angle
            angle+=((target-angle+540f)%360f-180f)*.14f
            angle=(angle+360f)%360f
            symbol.invalidate()
        }
    }
    init {
        gravity=Gravity.CENTER_VERTICAL
        visibility=GONE
        setPadding(0,0,(14*unit).toInt(),0)
        addView(symbol,(69*unit).toInt(),(42*unit).toInt())
        addView(caption)
    }
    fun show(value:Marker?) {
        marker=value
        if(value==null) {
            pulse.cancel()
            visibility=GONE
            return
        }
        visibility=VISIBLE
        val title=if(value.bridge) "Pont" else "Passage piéton"
        caption.text="$title · ${distanceLabel(value.meters)}"
        contentDescription="${caption.text}. Repère uniquement, suivez la signalisation."
        if(!pulse.isRunning) {
            angle=value.angle.toFloat()
            if(ValueAnimator.areAnimatorsEnabled()) pulse.start()
        }
        symbol.invalidate()
    }
    override fun onDetachedFromWindow() {
        pulse.cancel()
        super.onDetachedFromWindow()
    }
}
