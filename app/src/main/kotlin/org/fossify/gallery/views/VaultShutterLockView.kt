package org.fossify.gallery.views

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import androidx.core.graphics.ColorUtils

/**
 * Lock glyph used by the vault "shutter" unlock motion.
 *
 * Delegates geometry to [VaultLockGlyphRenderer] (Option A balanced stroke, left-hinged shackle
 * opening to the right, opaque surface body fill, and rounded-pill keyhole) while preserving the
 * confirmation glow burst and pure presentational contract.
 */
class VaultShutterLockView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    /** 0 = closed, 1 = fully lifted shackle. */
    var openProgress: Float = 0f
        set(value) {
            field = value.coerceIn(0f, 1f)
            invalidate()
        }

    /** 0..1 confirmation glow burst behind the glyph. */
    var glow: Float = 0f
        set(value) {
            field = value.coerceIn(0f, 1f)
            invalidate()
        }

    private var strokeColor: Int = Color.WHITE
    private var surfaceColor: Int = Color.BLACK
    private var keyholeColor: Int = Color.WHITE

    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val lockGlyphRenderer = VaultLockGlyphRenderer()

    fun setColors(strokeColor: Int, surfaceColor: Int, keyholeColor: Int) {
        this.strokeColor = strokeColor
        this.surfaceColor = surfaceColor
        this.keyholeColor = keyholeColor
        glowPaint.color = ColorUtils.setAlphaComponent(strokeColor, GLOW_ALPHA)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (width <= 0 || height <= 0) return

        val sizePx = minOf(width, height).toFloat()
        val cx = width / 2f
        val cy = height / 2f

        if (glow > 0f) {
            val glowRadius = (GLOW_BASE_RADIUS + glow * GLOW_EXPAND_RADIUS) / ART_SIZE * sizePx
            canvas.drawCircle(cx, cy, glowRadius, glowPaint)
        }

        val strokeWidthPx = sizePx * (VaultLockGlyphRenderer.SHUTTER_STROKE_DP / SHUTTER_BASE_SIZE_DP)
        lockGlyphRenderer.drawShutterLock(
            canvas = canvas,
            cx = cx,
            cy = cy,
            sizePx = sizePx,
            strokeWidthPx = strokeWidthPx,
            strokeColor = strokeColor,
            bodyFillColor = surfaceColor,
            keyholeColor = keyholeColor,
            openProgress = openProgress,
        )
    }

    companion object {
        private const val ART_SIZE = 104f
        private const val SHUTTER_BASE_SIZE_DP = 40f
        private const val GLOW_ALPHA = 26
        private const val GLOW_BASE_RADIUS = 26f
        private const val GLOW_EXPAND_RADIUS = 12f
    }
}
