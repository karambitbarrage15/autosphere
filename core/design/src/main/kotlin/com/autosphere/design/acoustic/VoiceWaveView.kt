package com.autosphere.design.acoustic

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import com.autosphere.design.R
import com.autosphere.design.theme.BrandThemeApplier
import kotlin.math.sin

/** Lightweight animated waveform bars shown during simulated offline voice command prompts. */
class VoiceWaveView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    private var phase = 0f
    private var animating = false
    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap = Paint.Cap.ROUND
        strokeWidth = 10f
    }

    init {
        barPaint.color = BrandThemeApplier.resolveColor(context, R.attr.asAccent)
    }

    fun startPulse() {
        if (animating) return
        animating = true
        postInvalidateOnAnimation()
    }

    fun stopPulse() {
        animating = false
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val count = 11
        val spacing = width.toFloat() / (count + 1)
        val cy = height / 2f
        val maxAmp = (height * 0.4f).coerceAtLeast(16f)

        for (i in 0 until count) {
            val x = spacing * (i + 1)
            val env = 1f - kotlin.math.abs(i - count / 2f) / (count / 1.7f)
            val wave = ((sin(phase + i * 0.65) + 1.0) / 2.0).toFloat()
            val amp = (10f + wave * maxAmp * env).coerceAtLeast(10f)
            canvas.drawLine(x, cy - amp, x, cy + amp, barPaint)
        }
        if (animating) {
            phase += 0.16f
            postInvalidateOnAnimation()
        }
    }

    override fun onDetachedFromWindow() {
        stopPulse()
        super.onDetachedFromWindow()
    }
}
