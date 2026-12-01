package org.fossify.gallery.views

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Shared Canvas renderer for the canonical 24x24 Calypso vault lock glyph (Option A: balanced
 * stroke weights, left-hinged shackle opening to the right, opaque `surface` body occlusion,
 * and balanced rounded-pill keyhole).
 */
internal class VaultLockGlyphRenderer {
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

    private val shacklePath = Path()
    private val shackleArcRect = RectF()
    private val bodyRect = RectF()
    private val keyholeStemRect = RectF()

    @Suppress("LongParameterList")
    fun drawPullLock(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        sizePx: Float,
        strokeWidthPx: Float,
        strokeColor: Int,
        bodyFillColor: Int,
        shackleOpen: Float,
    ) {
        val u = sizePx / VIEWPORT_UNITS
        val strokeUnits = if (u > 0f) strokeWidthPx / u else DEFAULT_PULL_STROKE_UNITS
        val ox = cx - HALF_UNITS * u
        val oy = cy - lockGlyphCenterY(shackleOpen, strokeUnits) * u

        strokePaint.strokeWidth = strokeWidthPx
        strokePaint.color = strokeColor

        // Shackle hinges around the left post and swings upward/open on the right.
        canvas.save()
        if (shackleOpen > SHACKLE_OPEN_EPSILON) {
            val pivotX = ox + SHACKLE_LEFT_X * u
            val pivotY = oy + SHACKLE_PIVOT_Y * u
            val degrees = -Math.toDegrees((shackleOpen * PULL_SHACKLE_OPEN_RADIANS).toDouble()).toFloat()
            canvas.translate(pivotX, pivotY)
            canvas.rotate(degrees)
            canvas.translate(-pivotX, -pivotY - shackleOpen * PULL_SHACKLE_LIFT_UNITS * u)
        }
        shacklePath.reset()
        shacklePath.moveTo(ox + SHACKLE_LEFT_X * u, oy + SHACKLE_BASE_Y * u)
        shacklePath.lineTo(ox + SHACKLE_LEFT_X * u, oy + SHACKLE_ARC_CENTER_Y * u)
        shackleArcRect.set(
            ox + SHACKLE_LEFT_X * u,
            oy + (SHACKLE_ARC_CENTER_Y - SHACKLE_ARC_RADIUS) * u,
            ox + (SHACKLE_LEFT_X + SHACKLE_ARC_DIAMETER) * u,
            oy + (SHACKLE_ARC_CENTER_Y + SHACKLE_ARC_RADIUS) * u,
        )
        shacklePath.arcTo(shackleArcRect, ARC_START_DEG, ARC_SWEEP_DEG, false)
        shacklePath.lineTo(
            ox + SHACKLE_RIGHT_X * u,
            oy + (SHACKLE_BASE_Y - shackleOpen * PULL_SHACKLE_RIGHT_TRIM_UNITS) * u,
        )
        canvas.drawPath(shacklePath, strokePaint)
        canvas.restore()

        drawBodyAndKeyhole(canvas, ox, oy, u, strokeColor, bodyFillColor, strokeColor)
    }

    @Suppress("LongParameterList")
    fun drawShutterLock(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        sizePx: Float,
        strokeWidthPx: Float,
        strokeColor: Int,
        bodyFillColor: Int,
        keyholeColor: Int,
        openProgress: Float,
    ) {
        val u = sizePx / VIEWPORT_UNITS
        val ox = cx - HALF_UNITS * u
        val oy = cy - SHUTTER_OPTICAL_CENTER_Y * u

        strokePaint.strokeWidth = strokeWidthPx
        strokePaint.color = strokeColor

        // Shackle pivots cleanly around the lower-left joint so the right leg opens upward.
        canvas.save()
        if (openProgress > SHACKLE_OPEN_EPSILON) {
            val pivotX = ox + SHACKLE_LEFT_X * u
            val pivotY = oy + SHACKLE_BASE_Y * u
            canvas.translate(pivotX, pivotY)
            canvas.rotate(-SHUTTER_OPEN_DEGREES * openProgress)
            canvas.translate(-pivotX, -pivotY)
        }
        shacklePath.reset()
        shacklePath.moveTo(ox + SHACKLE_LEFT_X * u, oy + SHACKLE_BASE_Y * u)
        shacklePath.lineTo(ox + SHACKLE_LEFT_X * u, oy + SHACKLE_ARC_CENTER_Y * u)
        shackleArcRect.set(
            ox + SHACKLE_LEFT_X * u,
            oy + (SHACKLE_ARC_CENTER_Y - SHACKLE_ARC_RADIUS) * u,
            ox + (SHACKLE_LEFT_X + SHACKLE_ARC_DIAMETER) * u,
            oy + (SHACKLE_ARC_CENTER_Y + SHACKLE_ARC_RADIUS) * u,
        )
        shacklePath.arcTo(shackleArcRect, ARC_START_DEG, ARC_SWEEP_DEG, false)
        shacklePath.lineTo(ox + SHACKLE_RIGHT_X * u, oy + SHACKLE_BASE_Y * u)
        canvas.drawPath(shacklePath, strokePaint)
        canvas.restore()

        drawBodyAndKeyhole(canvas, ox, oy, u, strokeColor, bodyFillColor, keyholeColor)
    }

    @Suppress("LongParameterList")
    private fun drawBodyAndKeyhole(
        canvas: Canvas,
        ox: Float,
        oy: Float,
        u: Float,
        strokeColor: Int,
        bodyFillColor: Int,
        keyholeColor: Int,
    ) {
        bodyRect.set(
            ox + BODY_LEFT_X * u,
            oy + BODY_TOP_Y * u,
            ox + BODY_RIGHT_X * u,
            oy + BODY_BOTTOM_Y * u,
        )
        fillPaint.color = bodyFillColor
        canvas.drawRoundRect(bodyRect, BODY_CORNER_RADIUS * u, BODY_CORNER_RADIUS * u, fillPaint)
        strokePaint.color = strokeColor
        canvas.drawRoundRect(bodyRect, BODY_CORNER_RADIUS * u, BODY_CORNER_RADIUS * u, strokePaint)

        fillPaint.color = keyholeColor
        canvas.drawCircle(ox + HALF_UNITS * u, oy + KEYHOLE_CENTER_Y * u, KEYHOLE_DOT_RADIUS * u, fillPaint)
        keyholeStemRect.set(
            ox + (HALF_UNITS - KEYHOLE_STEM_HALF_WIDTH) * u,
            oy + KEYHOLE_STEM_TOP_Y * u,
            ox + (HALF_UNITS + KEYHOLE_STEM_HALF_WIDTH) * u,
            oy + KEYHOLE_STEM_BOTTOM_Y * u,
        )
        canvas.drawRoundRect(
            keyholeStemRect,
            KEYHOLE_STEM_HALF_WIDTH * u,
            KEYHOLE_STEM_HALF_WIDTH * u,
            fillPaint,
        )
    }

    companion object {
        const val PULL_STROKE_DP = 1.70f
        const val SHUTTER_STROKE_DP = 2.00f
        const val TUTORIAL_STROKE_DP = 1.40f
        const val PIN_PREVIEW_STROKE_DP = 1.45f
        const val DEFAULT_PULL_STROKE_UNITS = 1.316f

        private const val VIEWPORT_UNITS = 24f
        private const val HALF_UNITS = 12f
        private const val SHACKLE_LEFT_X = 8.31f
        private const val SHACKLE_RIGHT_X = 15.69f
        private const val SHACKLE_PIVOT_Y = 8.31f
        private const val SHACKLE_BASE_Y = 8.54f
        private const val SHACKLE_ARC_CENTER_Y = 6.46f
        private const val SHACKLE_ARC_RADIUS = 3.69f
        private const val SHACKLE_ARC_DIAMETER = 7.38f

        private const val PULL_SHACKLE_OPEN_RADIANS = 0.34f
        private const val PULL_SHACKLE_LIFT_UNITS = 2.0f
        private const val PULL_SHACKLE_RIGHT_TRIM_UNITS = 1.0f

        private const val SHUTTER_OPEN_DEGREES = 26f
        private const val SHUTTER_OPTICAL_CENTER_Y = 10.615385f

        private const val BODY_LEFT_X = 6.46f
        private const val BODY_TOP_Y = 8.31f
        private const val BODY_RIGHT_X = 17.54f
        private const val BODY_BOTTOM_Y = 18.46f
        private const val BODY_CORNER_RADIUS = 2.31f

        private const val KEYHOLE_CENTER_Y = 12.23f
        private const val KEYHOLE_DOT_RADIUS = 0.94f
        private const val KEYHOLE_STEM_HALF_WIDTH = 0.39f
        private const val KEYHOLE_STEM_TOP_Y = 13.05f
        private const val KEYHOLE_STEM_BOTTOM_Y = 15.41f

        private const val ARC_START_DEG = 180f
        private const val ARC_SWEEP_DEG = 180f
        private const val SHACKLE_OPEN_EPSILON = 0.001f
        private const val CENTER_SAMPLE_STEPS = 12

        /**
         * Computes the true vertical optical center of the lock silhouette in 24x24 icon space,
         * accounting for the left-hinged shackle's counter-clockwise rotation and lift at
         * [shackleOpen] so the glyph stays optically centered inside the circular disc.
         */
        internal fun lockGlyphCenterY(
            shackleOpen: Float,
            strokeUnits: Float = DEFAULT_PULL_STROKE_UNITS,
        ): Float {
            val o = shackleOpen.coerceAtLeast(0f)
            val angle = -(o * PULL_SHACKLE_OPEN_RADIANS).toDouble()
            val sinA = sin(angle).toFloat()
            val cosA = cos(angle).toFloat()
            val lift = o * PULL_SHACKLE_LIFT_UNITS
            val halfStroke = strokeUnits / 2f

            fun rotatedY(x: Float, y: Float): Float {
                val dx = x - SHACKLE_LEFT_X
                val dy = y - SHACKLE_PIVOT_Y - lift
                return SHACKLE_PIVOT_Y + dx * sinA + dy * cosA
            }

            var top = min(
                rotatedY(SHACKLE_LEFT_X, SHACKLE_BASE_Y),
                min(
                    rotatedY(SHACKLE_LEFT_X, SHACKLE_ARC_CENTER_Y),
                    rotatedY(SHACKLE_RIGHT_X, SHACKLE_BASE_Y - o * PULL_SHACKLE_RIGHT_TRIM_UNITS),
                ),
            )
            for (i in 0..CENTER_SAMPLE_STEPS) {
                val theta = PI + (PI * i) / CENTER_SAMPLE_STEPS
                val ax = HALF_UNITS + SHACKLE_ARC_RADIUS * cos(theta).toFloat()
                val ay = SHACKLE_ARC_CENTER_Y + SHACKLE_ARC_RADIUS * sin(theta).toFloat()
                top = min(top, rotatedY(ax, ay))
            }
            val bottom = BODY_BOTTOM_Y + halfStroke
            return ((top - halfStroke) + bottom) / 2f
        }
    }
}
