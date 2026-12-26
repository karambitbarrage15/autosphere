package com.autosphere.design.parking

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import com.autosphere.design.R
import com.autosphere.design.theme.BrandThemeApplier
import kotlin.math.min

/** Rear parking proximity arc visualization shown when simulated gear shifts to Reverse (R). */
class ParkSensorArcView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    private var distanceCm: Int = 180
    private val arcRect = RectF()
    private val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = 14f
    }
    private val carPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }

    private val okColor = BrandThemeApplier.resolveColor(context, R.attr.asOk)
    private val cautionColor = BrandThemeApplier.resolveColor(context, R.attr.asCaution)
    private val criticalColor = BrandThemeApplier.resolveColor(context, R.attr.asCritical)
    private val dimTrack = BrandThemeApplier.resolveColor(context, R.attr.asGaugeTrack)

    init {
        carPaint.color = BrandThemeApplier.resolveColor(context, R.attr.asSurfaceElevated)
        textPaint.color = BrandThemeApplier.resolveColor(context, R.attr.asTextPrimary)
    }

    fun setDistanceCm(cm: Int) {
        distanceCm = cm.coerceIn(15, 220)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val topY = height * 0.24f
        val maxR = min(width * 0.42f, height * 0.62f)

        // Stylized rear bumper silhouette
        canvas.drawRoundRect(cx - 72f, topY - 40f, cx + 72f, topY + 26f, 20f, 20f, carPaint)

        val thresholds = listOf(160, 110, 65)
        thresholds.forEachIndexed { idx, threshold ->
            val radius = maxR * (1f - idx * 0.26f)
            arcRect.set(cx - radius, topY - radius * 0.55f, cx + radius, topY + radius)
            arcPaint.color = when {
                distanceCm > threshold -> dimTrack
                idx == 2 -> criticalColor
                idx == 1 -> cautionColor
                else -> okColor
            }
            canvas.drawArc(arcRect, 35f, 110f, false, arcPaint)
        }

        textPaint.textSize = 44f
        canvas.drawText("$distanceCm cm", cx, height - 34f, textPaint)
    }
}
