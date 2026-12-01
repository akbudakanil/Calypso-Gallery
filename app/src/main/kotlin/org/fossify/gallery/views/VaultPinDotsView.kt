package org.fossify.gallery.views

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import android.view.animation.DecelerateInterpolator
import org.fossify.gallery.helpers.VAULT_PIN_DOTS_MAX_LENGTH

/**
 * Draws a compact, fit-content pill capsule with one dot slot per PIN digit (up to 12 digits):
 * solid dots for entered digits, an active theme-tinted ring for the next digit, and quiet
 * outlined rings for remaining slots.
 *
 * Uses adaptive dot diameter (`9.2dp -> 8.0dp`) and step (`21.5dp -> 18.9dp`) for 9..12 digits so
 * long PINs remain legible and well inside the 258dp keypad width even during unlock wave pulses.
 *
 * The view is purely presentational - it never stores or derives the secret itself.
 */
class VaultPinDotsView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    internal data class CapsuleMetrics(
        val dotDp: Float,
        val stepDp: Float,
        val padHDp: Float,
        val capsuleWidthDp: Float,
        val capsuleHeightDp: Float,
        val ringStrokeDp: Float,
    )

    var slotCount: Int = 0
        private set
    private var filledCount = 0
    private val dotPulse = FloatArray(MAX_SLOTS)
    private val slotAnim = FloatArray(MAX_SLOTS)
    private val slotAnimators = arrayOfNulls<ValueAnimator>(MAX_SLOTS)
    private val pulseAnimators = arrayOfNulls<ValueAnimator>(MAX_SLOTS)

    private val capsuleRect = RectF()
    private val capsuleFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val capsuleBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val filledPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val ringFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val ringStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val activeRingStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }

    init {
        filledPaint.color = Color.WHITE
        ringFillPaint.color = Color.TRANSPARENT
        ringStrokePaint.color = Color.GRAY
        activeRingStrokePaint.color = Color.WHITE
        capsuleFillPaint.color = Color.TRANSPARENT
        capsuleBorderPaint.color = Color.TRANSPARENT
    }

    /** [count] is the total number of slots; [filled] how many of them the user has entered. */
    fun setDots(count: Int, filled: Int) {
        val nextCount = count.coerceIn(0, MAX_SLOTS)
        val nextFilled = filled.coerceIn(0, nextCount)
        if (slotCount == nextCount && filledCount == nextFilled) return
        val previousFilled = filledCount
        slotCount = nextCount
        filledCount = nextFilled

        val animateSlots = ValueAnimator.areAnimatorsEnabled()
        for (index in 0 until MAX_SLOTS) {
            val target = if (index < nextFilled) 1f else 0f
            val changed = (index < nextFilled) != (index < previousFilled)
            if (animateSlots && changed && index < nextCount) {
                animateSlot(index, slotAnim[index], target)
            } else {
                slotAnimators[index]?.cancel()
                slotAnimators[index] = null
                slotAnim[index] = target
            }
        }
        invalidate()
    }

    /** One-shot confirmation pulse used by the shutter unlock motion. */
    fun pulseDot(index: Int) {
        if (index !in 0 until slotCount) return
        pulseAnimators[index]?.cancel()
        pulseAnimators[index] = ValueAnimator.ofFloat(0f, 1f, 0f).apply {
            duration = UNLOCK_PULSE_DURATION_MS
            interpolator = DecelerateInterpolator()
            addUpdateListener { animator ->
                dotPulse[index] = animator.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    fun setColors(filledColor: Int, ringFillColor: Int, ringStrokeColor: Int) {
        filledPaint.color = filledColor
        ringFillPaint.color = ringFillColor
        ringStrokePaint.color = ringStrokeColor
        invalidate()
    }

    fun setCapsuleStyle(capsuleFillColor: Int, capsuleBorderColor: Int, activeRingColor: Int) {
        capsuleFillPaint.color = capsuleFillColor
        capsuleBorderPaint.color = capsuleBorderColor
        activeRingStrokePaint.color = activeRingColor
        invalidate()
    }

    override fun onDetachedFromWindow() {
        for (index in 0 until MAX_SLOTS) {
            slotAnimators[index]?.cancel()
            slotAnimators[index] = null
            pulseAnimators[index]?.cancel()
            pulseAnimators[index] = null
        }
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (slotCount <= 0 || width <= 0 || height <= 0) return

        val density = resources.displayMetrics.density
        val metrics = computeCapsuleMetrics(slotCount)
        val dotDiameter = metrics.dotDp * density
        val maxWidth = (width - paddingLeft - paddingRight).toFloat().coerceAtLeast(dotDiameter)
        val pillWidth = minOf(metrics.capsuleWidthDp * density, maxWidth)
        val pillHeight = minOf(metrics.capsuleHeightDp * density, height.toFloat())
        val centerY = height / 2f

        val pillLeft = (width - pillWidth) / 2f
        val pillTop = centerY - pillHeight / 2f
        val pillRadius = pillHeight / 2f
        capsuleRect.set(pillLeft, pillTop, pillLeft + pillWidth, pillTop + pillHeight)

        if (Color.alpha(capsuleFillPaint.color) > 0) {
            canvas.drawRoundRect(capsuleRect, pillRadius, pillRadius, capsuleFillPaint)
        }
        if (Color.alpha(capsuleBorderPaint.color) > 0) {
            capsuleBorderPaint.strokeWidth = CAPSULE_BORDER_STROKE_DP * density
            canvas.drawRoundRect(capsuleRect, pillRadius, pillRadius, capsuleBorderPaint)
        }

        val padH = metrics.padHDp * density
        val availableSpan = (pillWidth - padH * 2f - dotDiameter).coerceAtLeast(0f)
        val step = if (slotCount > 1) minOf(metrics.stepDp * density, availableSpan / (slotCount - 1)) else 0f
        val totalSpan = (slotCount - 1) * step
        val startX = width / 2f - totalSpan / 2f
        val baseRadius = dotDiameter / 2f

        val idleStroke = metrics.ringStrokeDp * density
        val activeStroke = (metrics.ringStrokeDp + ACTIVE_RING_STROKE_GAIN_DP) * density
        ringStrokePaint.strokeWidth = idleStroke
        activeRingStrokePaint.strokeWidth = activeStroke

        for (index in 0 until slotCount) {
            val centerX = startX + index * step
            val anim = slotAnim[index]
            val pulseRadius = baseRadius * (1f + PULSE_SCALE_GAIN * dotPulse[index])

            if (anim > SLOT_VISIBLE_EPSILON) {
                val scale = POP_SCALE_BASE + POP_SCALE_GAIN * easeOutBack(anim)
                canvas.drawCircle(centerX, centerY, pulseRadius * scale, filledPaint)
            } else {
                val isNext = index == filledCount && filledCount < slotCount
                val strokeWidth = if (isNext) activeStroke else idleStroke
                val ringRadius = (pulseRadius - strokeWidth / 2f).coerceAtLeast(1f)
                if (ringFillPaint.color != Color.TRANSPARENT) {
                    canvas.drawCircle(centerX, centerY, ringRadius, ringFillPaint)
                }
                val paint = if (isNext) activeRingStrokePaint else ringStrokePaint
                canvas.drawCircle(centerX, centerY, ringRadius, paint)
            }
        }
    }

    private fun animateSlot(index: Int, from: Float, to: Float) {
        slotAnimators[index]?.cancel()
        slotAnimators[index] = ValueAnimator.ofFloat(from, to).apply {
            duration = if (to > from) SLOT_ENTER_DURATION_MS else SLOT_DELETE_DURATION_MS
            addUpdateListener { animator ->
                slotAnim[index] = animator.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    private fun easeOutBack(t: Float): Float {
        val u = t.coerceIn(0f, 1f) - 1f
        return 1f + (POP_BACK_OVERSHOOT + 1f) * u * u * u + POP_BACK_OVERSHOOT * u * u
    }

    companion object {
        const val MAX_SLOTS = VAULT_PIN_DOTS_MAX_LENGTH

        private const val BASE_EXPAND_THRESHOLD = 8
        private const val TIGHT_PAD_THRESHOLD = 11
        private const val THIN_RING_THRESHOLD = 10

        private const val BASE_DOT_DP = 9.2f
        private const val MIN_DOT_DP = 8.0f
        private const val DOT_SLOPE_DP = 0.30f

        private const val BASE_STEP_DP = 21.5f
        private const val MIN_STEP_DP = 18.9f
        private const val STEP_SLOPE_DP = 0.65f

        private const val BASE_PAD_H_DP = 18f
        private const val TIGHT_PAD_H_DP = 16f
        private const val CAPSULE_HEIGHT_DP = 34f
        private const val CAPSULE_BORDER_STROKE_DP = 0.9f

        private const val BASE_RING_STROKE_DP = 1.25f
        private const val THIN_RING_STROKE_DP = 1.15f
        private const val ACTIVE_RING_STROKE_GAIN_DP = 0.15f

        private const val SLOT_VISIBLE_EPSILON = 0.01f
        private const val POP_SCALE_BASE = 0.65f
        private const val POP_SCALE_GAIN = 0.35f
        private const val POP_BACK_OVERSHOOT = 1.35f
        private const val PULSE_SCALE_GAIN = 0.38f

        private const val SLOT_ENTER_DURATION_MS = 160L
        private const val SLOT_DELETE_DURATION_MS = 115L
        private const val UNLOCK_PULSE_DURATION_MS = 340L

        internal fun computeCapsuleMetrics(slotCount: Int): CapsuleMetrics {
            val count = slotCount.coerceIn(1, MAX_SLOTS)
            val extra = (count - BASE_EXPAND_THRESHOLD).coerceAtLeast(0)
            val dotDp = (BASE_DOT_DP - extra * DOT_SLOPE_DP).coerceAtLeast(MIN_DOT_DP)
            val stepDp = (BASE_STEP_DP - extra * STEP_SLOPE_DP).coerceAtLeast(MIN_STEP_DP)
            val padHDp = if (count >= TIGHT_PAD_THRESHOLD) TIGHT_PAD_H_DP else BASE_PAD_H_DP
            val spanDp = (count - 1) * stepDp
            val capsuleWidthDp = spanDp + dotDp + padHDp * 2f
            val ringStrokeDp = if (count <= THIN_RING_THRESHOLD) BASE_RING_STROKE_DP else THIN_RING_STROKE_DP
            return CapsuleMetrics(
                dotDp = dotDp,
                stepDp = stepDp,
                padHDp = padHDp,
                capsuleWidthDp = capsuleWidthDp,
                capsuleHeightDp = CAPSULE_HEIGHT_DP,
                ringStrokeDp = ringStrokeDp,
            )
        }
    }
}
