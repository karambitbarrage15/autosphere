package com.autosphere.design.acoustic

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import com.autosphere.design.R
import com.autosphere.design.theme.BrandThemeApplier
import kotlin.math.min

/**
 * Interactive top-down cabin acoustic focal-point pad for HARMAN Brand Experience demos.
 * Emits normalized coordinates (x in [-1, 1] left-to-right, y in [-1, 1] rear-to-front).
 */
class SoundStagePadView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    var onFocusChanged: ((focusX: Double, focusY: Double) -> Unit)? = null

    private var focusX: Float = 0f
    private var focusY: Float = 0.2f
    private var interactionEnabled: Boolean = true

    private val cabinRect = RectF()
    private val seatRect = RectF()

    private val cabinPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val cabinStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 4f
    }
    private val seatPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val wavePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
    }
    private val puckPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val puckCorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }

    init {
        refreshThemeColors()
    }

    fun refreshThemeColors() {
        cabinPaint.color = BrandThemeApplier.resolveColor(context, R.attr.asSurfaceElevated)
        cabinStroke.color = BrandThemeApplier.resolveColor(context, R.attr.asBorderSubtle)
        seatPaint.color = BrandThemeApplier.resolveColor(context, R.attr.asGaugeTrack)
        wavePaint.color = BrandThemeApplier.resolveColor(context, R.attr.asAccentSoft)
        puckPaint.color = BrandThemeApplier.resolveColor(context, R.attr.asAccent)
        puckCorePaint.color = BrandThemeApplier.resolveColor(context, R.attr.asTextPrimary)
        labelPaint.color = BrandThemeApplier.resolveColor(context, R.attr.asTextSecondary)
        invalidate()
    }

    fun setFocusNormalized(x: Double, y: Double) {
        focusX = x.toFloat().coerceIn(-1f, 1f)
        focusY = y.toFloat().coerceIn(-1f, 1f)
        invalidate()
    }

    fun setInteractionEnabled(enabled: Boolean) {
        interactionEnabled = enabled
        alpha = if (enabled) 1f else 0.5f
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val pad = 18f
        val cabinW = min(width * 0.68f, height * 0.62f)
        val cabinH = height - pad * 2f
        val left = (width - cabinW) / 2f
        val top = pad
        cabinRect.set(left, top, left + cabinW, top + cabinH)

        // Car cabin outline
        val corner = cabinW * 0.24f
        canvas.drawRoundRect(cabinRect, corner, corner, cabinPaint)
        canvas.drawRoundRect(cabinRect, corner, corner, cabinStroke)

        // Four stylized seats (FL, FR, RL, RR)
        val seatW = cabinW * 0.28f
        val seatH = cabinH * 0.20f
        drawSeat(canvas, left + cabinW * 0.14f, top + cabinH * 0.18f, seatW, seatH)
        drawSeat(canvas, left + cabinW * 0.58f, top + cabinH * 0.18f, seatW, seatH)
        drawSeat(canvas, left + cabinW * 0.14f, top + cabinH * 0.58f, seatW, seatH)
        drawSeat(canvas, left + cabinW * 0.58f, top + cabinH * 0.58f, seatW, seatH)

        // Speaker corner markers
        labelPaint.textSize = (cabinW * 0.08f).coerceAtLeast(18f)
        canvas.drawText("FL", left + 26f, top + 40f, labelPaint)
        canvas.drawText("FR", left + cabinW - 26f, top + 40f, labelPaint)
        canvas.drawText("RL", left + 26f, top + cabinH - 18f, labelPaint)
        canvas.drawText("RR", left + cabinW - 26f, top + cabinH - 18f, labelPaint)

        // Focal puck + concentric acoustic rings
        val px = cabinRect.centerX() + focusX * (cabinW * 0.36f)
        val py = cabinRect.centerY() - focusY * (cabinH * 0.36f)

        canvas.drawCircle(px, py, cabinW * 0.34f, wavePaint)
        canvas.drawCircle(px, py, cabinW * 0.22f, wavePaint)
        canvas.drawCircle(px, py, 22f, puckPaint)
        canvas.drawCircle(px, py, 8f, puckCorePaint)
    }

    private fun drawSeat(canvas: Canvas, x: Float, y: Float, w: Float, h: Float) {
        seatRect.set(x, y, x + w, y + h)
        canvas.drawRoundRect(seatRect, 14f, 14f, seatPaint)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!interactionEnabled || cabinRect.width() <= 0f) return false
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                val nx = ((event.x - cabinRect.centerX()) / (cabinRect.width() * 0.36f)).coerceIn(-1f, 1f)
                val ny = ((cabinRect.centerY() - event.y) / (cabinRect.height() * 0.36f)).coerceIn(-1f, 1f)
                focusX = nx
                focusY = ny
                invalidate()
                onFocusChanged?.invoke(nx.toDouble(), ny.toDouble())
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                parent?.requestDisallowInterceptTouchEvent(false)
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}
