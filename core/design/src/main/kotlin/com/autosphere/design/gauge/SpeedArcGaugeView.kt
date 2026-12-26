package com.autosphere.design.gauge

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.View
import android.view.animation.DecelerateInterpolator
import com.autosphere.design.R
import com.autosphere.design.theme.BrandThemeApplier
import kotlin.math.min

/** Automotive animated arc speedometer reacting smoothly to 2 Hz telemetry and brand tokens. */
class SpeedArcGaugeView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    private val arcRect = RectF()
    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
    }
    private val unitPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
    }
    private val gearPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
    }

    private var maxSpeed: Float = 180f
    private var displayedSpeed: Float = 0f
    private var unitLabel: String = "km/h"
    private var gearLabel: String = "P"
    private var animator: ValueAnimator? = null

    init {
        refreshThemeColors()
    }

    fun refreshThemeColors() {
        trackPaint.color = BrandThemeApplier.resolveColor(context, R.attr.asGaugeTrack)
        progressPaint.color = BrandThemeApplier.resolveColor(context, R.attr.asAccent)
        valuePaint.color = BrandThemeApplier.resolveColor(context, R.attr.asTextPrimary)
        unitPaint.color = BrandThemeApplier.resolveColor(context, R.attr.asTextSecondary)
        gearPaint.color = BrandThemeApplier.resolveColor(context, R.attr.asAccent)
        invalidate()
    }

    fun setState(speedDisplayValue: Float, maxValue: Float, unit: String, gear: String) {
        maxSpeed = maxValue.coerceAtLeast(1f)
        unitLabel = unit
        gearLabel = gear
        val target = speedDisplayValue.coerceIn(0f, maxSpeed)
        if (kotlin.math.abs(target - displayedSpeed) < 0.25f) {
            displayedSpeed = target
            invalidate()
            return
        }
        animator?.cancel()
        animator = ValueAnimator.ofFloat(displayedSpeed, target).apply {
            duration = 320L
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                displayedSpeed = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val size = min(width, height).toFloat()
        if (size <= 0f) return

        val stroke = (size * 0.09f).coerceAtLeast(10f)
        trackPaint.strokeWidth = stroke
        progressPaint.strokeWidth = stroke

        val pad = stroke * 0.85f
        val left = (width - size) / 2f + pad
        val top = (height - size) / 2f + pad
        arcRect.set(left, top, left + size - pad * 2f, top + size - pad * 2f)

        val startAngle = 140f
        val sweepTotal = 260f
        val progressSweep = sweepTotal * (displayedSpeed / maxSpeed).coerceIn(0f, 1f)

        canvas.drawArc(arcRect, startAngle, sweepTotal, false, trackPaint)
        if (progressSweep > 0.5f) {
            canvas.drawArc(arcRect, startAngle, progressSweep, false, progressPaint)
        }

        val cx = width / 2f
        val cy = height / 2f
        valuePaint.textSize = size * 0.26f
        unitPaint.textSize = size * 0.085f
        gearPaint.textSize = size * 0.11f

        canvas.drawText(displayedSpeed.toInt().toString(), cx, cy + size * 0.06f, valuePaint)
        canvas.drawText(unitLabel, cx, cy + size * 0.18f, unitPaint)
        canvas.drawText(gearLabel, cx, cy + size * 0.34f, gearPaint)
    }

    override fun onDetachedFromWindow() {
        animator?.cancel()
        super.onDetachedFromWindow()
    }
}
