package com.greenline.app

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.View

/** Draws vertical green lines that fall from the top of the screen, like a display fault. */
class LineOverlay(context: Context) : View(context) {

    private class Ln(val x: Float, val widthDp: Float, val level: Int)

    private val lines = listOf(
        Ln(0.04f, 2f, 1),
        Ln(0.09f, 3f, 2), Ln(0.14f, 2f, 2), Ln(0.38f, 2f, 2),
        Ln(0.01f, 5f, 3), Ln(0.19f, 3f, 3), Ln(0.24f, 2f, 3), Ln(0.30f, 4f, 3),
        Ln(0.44f, 3f, 3), Ln(0.50f, 6f, 3), Ln(0.57f, 2f, 3)
    )
    private val frac = FloatArray(lines.size)
    private val from = FloatArray(lines.size)
    private val to = FloatArray(lines.size)
    private var level = 0
    private var anim: ValueAnimator? = null
    private val density = resources.displayMetrics.density
    private val core = Paint().apply { color = Color.rgb(25, 224, 90) }
    private val glow = Paint().apply { color = Color.rgb(25, 224, 90) }

    fun setLevel(newLevel: Int) {
        if (newLevel == level) return
        level = newLevel
        anim?.cancel()
        for (i in lines.indices) {
            from[i] = frac[i]
            to[i] = if (lines[i].level <= newLevel) 1f else 0f
        }
        anim = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 1600
            addUpdateListener { a ->
                val t = a.animatedValue as Float
                for (i in lines.indices) {
                    val delay = (i % 4) * 0.12f
                    val p = ((t - delay) / (1f - delay)).coerceIn(0f, 1f)
                    frac[i] = from[i] + (to[i] - from[i]) * p
                }
                invalidate()
            }
            start()
        }
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        for (i in lines.indices) {
            if (frac[i] <= 0f) continue
            val ln = lines[i]
            val boost = (0.55f + 0.2f * (level - ln.level)).coerceIn(0.3f, 1f)
            val x = ln.x * w
            val lw = ln.widthDp * density
            glow.alpha = (boost * 70).toInt()
            canvas.drawRect(x - lw * 2, 0f, x + lw * 3, h * frac[i], glow)
            core.alpha = (boost * 255).toInt()
            canvas.drawRect(x, 0f, x + lw, h * frac[i], core)
        }
    }
}
