package com.autosphere.design.gauge

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View
import com.autosphere.design.R
import com.autosphere.design.theme.BrandThemeApplier

/** Compact Canvas sparkline rendering recent Room telemetry speed & motor-temp trends. */
class TelemetrySparklineView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    private var speedSeries: List<Float> = emptyList()
    private var tempSeries: List<Float> = emptyList()

    private val speedPath = Path()
    private val tempPath = Path()
    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
    }
    private val speedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 5f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val tempPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 4f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    init {
        refreshThemeColors()
    }

    fun refreshThemeColors() {
        gridPaint.color = BrandThemeApplier.resolveColor(context, R.attr.asBorderSubtle)
        speedPaint.color = BrandThemeApplier.resolveColor(context, R.attr.asAccent)
        tempPaint.color = BrandThemeApplier.resolveColor(context, R.attr.asCaution)
        invalidate()
    }

    fun setSeries(speedsKmh: List<Float>, motorTempsC: List<Float>) {
        speedSeries = speedsKmh
        tempSeries = motorTempsC
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val midY = h / 2f
        canvas.drawLine(0f, midY, w, midY, gridPaint)
        canvas.drawLine(0f, h - 4f, w, h - 4f, gridPaint)

        drawSeries(canvas, speedSeries, 0f, 160f, speedPath, speedPaint, w, h)
        drawSeries(canvas, tempSeries, 30f, 120f, tempPath, tempPaint, w, h)
    }

    private fun drawSeries(
        canvas: Canvas,
        values: List<Float>,
        minVal: Float,
        maxVal: Float,
        path: Path,
        paint: Paint,
        w: Float,
        h: Float,
    ) {
        if (values.size < 2) return
        path.reset()
        val stepX = w / (values.size - 1).coerceAtLeast(1)
        val span = (maxVal - minVal).coerceAtLeast(1f)
        values.forEachIndexed { index, raw ->
            val ratio = ((raw - minVal) / span).coerceIn(0f, 1f)
            val x = index * stepX
            val y = h - 10f - ratio * (h - 20f)
            if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        canvas.drawPath(path, paint)
    }
}
