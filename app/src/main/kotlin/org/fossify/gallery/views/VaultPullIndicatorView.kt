package org.fossify.gallery.views

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import org.fossify.gallery.helpers.AppearancePalette
import org.fossify.gallery.helpers.VaultPullTonePalette
import kotlin.math.min

/**
 * Dedicated Canvas renderer for the pull-to-vault indicator.
 *
 * Anchored flush at the top of the scrolling content holder (never translated vertically), so
 * parent `clipChildren` can never slice the lock or its radial aura mid-air:
 *  1. Phase 1 (pulling -> threshold): only a subtle horizontal light slit opens at `y = 0` directly
 *     under the pinned search bar in the theme's `primary` hue; the lock and disc stay hidden until
 *     the pull crosses threshold.
 *  2. Phase 2 (threshold -> armed): the surface disc and closed lock descend smoothly through the
 *     slit while the slit closes completely.
 *  3. Phase 3 (armed): the disc rim transitions from quiet border to luminous theme glow and the
 *     ringless radial aura blooms, while the closed lock icon remains completely unchanged.
 *  4. Hybrid retract: while [glowGuardActive] the aura radius stays capped at [AURA_RADIUS_DP]
 *     and is clamped to the free gap above the albums, fading with the clamped fraction, so the
 *     glow never overlaps album thumbnails while the lock retraces its descent.
 */
class VaultPullIndicatorView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    private var tonePalette: VaultPullTonePalette =
        VaultPullTonePalette.resolve(AppearancePalette.DARK)

    /** Current downward translation of the list below, in pixels. */
    var pullTranslationPx: Float = 0f
        set(value) {
            if (field != value) {
                field = value.coerceAtLeast(0f)
                invalidate()
            }
        }

    /** True once the pull has crossed the hold-open threshold. */
    var thresholdActive: Boolean = false
        set(value) {
            if (field != value) {
                field = value
                invalidate()
            }
        }

    /** 0..1+ drop settle progress (may overshoot slightly to ~1.04). */
    var dropProgress: Float = 0f
        set(value) {
            if (field != value) {
                field = value
                invalidate()
            }
        }

    /** 0..1 intensity of the top light slit (closes before the center aura begins). */
    var slitEnergy: Float = 0f
        set(value) {
            val clamped = value.coerceIn(0f, 1f)
            if (field != clamped) {
                field = clamped
                invalidate()
            }
        }

    /** 0..1 tonal shift for the top slit (muted -> vivid primary). */
    var slitToneBoost: Float = 0f
        set(value) {
            val clamped = value.coerceIn(0f, 1f)
            if (field != clamped) {
                field = clamped
                invalidate()
            }
        }

    /** Constant-hue tonal progress for the lock icon (kept at 1f so the lock icon stays unchanged). */
    var toneProgress: Float = 1f
        set(value) {
            val clamped = value.coerceIn(0f, 1f)
            if (field != clamped) {
                field = clamped
                invalidate()
            }
        }

    /** True while finger-linked retract is active: cap the aura to the gap above the albums. */
    var glowGuardActive: Boolean = false
        set(value) {
            if (field != value) {
                field = value
                invalidate()
            }
        }

    /** 0..1 bloom progress of the ringless center aura (starts only after slit closes). */
    var auraProgress: Float = 0f
        set(value) {
            val clamped = value.coerceIn(0f, 1f)
            if (field != clamped) {
                field = clamped
                invalidate()
            }
        }

    /** 0..1 calm breathing oscillation while armed and held (ambient pulse). */
    var breathePhase: Float = 0f
        set(value) {
            val clamped = value.coerceIn(0f, 1f)
            if (field != clamped) {
                field = clamped
                invalidate()
            }
        }

    /** 0..1 early disc opacity warmup while descending from the top slit (0..280ms). */
    var discWarmupProgress: Float = 0f
        set(value) {
            val clamped = value.coerceIn(0f, 1f)
            if (field != clamped) {
                field = clamped
                invalidate()
            }
        }

    /** 0..1.06 shackle unlock progress (0 while descending, springs open when armed). */
    var shackleOpen: Float = 0f
        set(value) {
            val clamped = value.coerceIn(0f, SHACKLE_OPEN_MAX)
            if (field != clamped) {
                field = clamped
                invalidate()
            }
        }

    /** Gentle organic swell multiplier around 1.0 when arming completes. */
    var swellScale: Float = 1f
        set(value) {
            val clamped = value.coerceAtLeast(SWELL_SCALE_MIN)
            if (field != clamped) {
                field = clamped
                invalidate()
            }
        }

    private val shaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val discFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val discRimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val lockGlyphRenderer = VaultLockGlyphRenderer()

    private var cachedMaskBg: Int = 0
    private var cachedMaskHeight: Float = -1f
    private var topMaskShader: LinearGradient? = null

    fun applyTonePalette(newPalette: VaultPullTonePalette) {
        if (tonePalette != newPalette) {
            tonePalette = newPalette
            topMaskShader = null
            invalidate()
        }
    }

    fun resetVisualState() {
        pullTranslationPx = 0f
        glowGuardActive = false
        thresholdActive = false
        dropProgress = 0f
        discWarmupProgress = 0f
        slitEnergy = 0f
        slitToneBoost = 0f
        toneProgress = 1f
        auraProgress = 0f
        shackleOpen = 0f
        swellScale = 1f
        breathePhase = 0f
        alpha = 1f
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        if (!thresholdActive && slitEnergy <= MIN_VISIBLE_EPSILON) return

        val density = resources.displayMetrics.density
        val cx = w / 2f
        val pal = tonePalette

        // Phase 2 & 3: Descending surface disc + static closed lock -> armed radial aura & rim glow
        if (thresholdActive) {
            val minCenterY = MIN_CENTER_Y_DP * density
            val targetY = (pullTranslationPx / 2f).coerceAtLeast(minCenterY)
            val startY = -START_ABOVE_DP * density
            val cy = startY + (targetY - startY) * dropProgress
            val exitAlpha = ((cy + EXIT_FADE_LEAD_DP * density) / (EXIT_FADE_SPAN_DP * density))
                .coerceIn(0f, 1f)
            val discFade = (exitAlpha * (DISC_WARMUP_BASE + DISC_WARMUP_GAIN * discWarmupProgress))
                .coerceIn(0f, 1f)
            val discRadius = (DISC_RADIUS_DP * (DISC_MIN_SCALE + DISC_SCALE_SPAN * auraProgress) * swellScale) * density

            if (auraProgress > MIN_VISIBLE_EPSILON) {
                drawCenterAura(canvas, cx, cy, discRadius, density, pal)
            }

            if (discFade > DISC_FADE_MIN_EPSILON) {
                drawSurfaceDisc(canvas, cx, cy, discRadius, discFade, density, pal)
            }

            if (exitAlpha > MIN_VISIBLE_EPSILON) {
                lockGlyphRenderer.drawPullLock(
                    canvas = canvas,
                    cx = cx,
                    cy = cy,
                    sizePx = LOCK_SIZE_DP * density,
                    strokeWidthPx = VaultLockGlyphRenderer.PULL_STROKE_DP * density,
                    strokeColor = VaultPullTonePalette.withAlpha(pal.armedColor, exitAlpha),
                    bodyFillColor = VaultPullTonePalette.withAlpha(pal.surfaceColor, exitAlpha),
                    shackleOpen = 0f,
                )
            }

            // Soft top feather mask over the emerging lock & disc only (drawn beneath the slit so
            // the slit's own glow never gets a dark band underneath the hairline).
            drawTopFeatherMask(canvas, w, density, pal)
        }

        // Phase 1: Horizontal light slit + smooth elliptical downward glow flush at y = 0
        if (slitEnergy > MIN_VISIBLE_EPSILON) {
            drawTopSlit(canvas, cx, density, pal)
        }
    }

    private fun drawTopSlit(
        canvas: Canvas,
        cx: Float,
        density: Float,
        pal: VaultPullTonePalette,
    ) {
        val slitColor = VaultPullTonePalette.blendRgb(pal.mutedColor, pal.glowColor, slitToneBoost)
        val slitW = (SLIT_MIN_WIDTH_DP + slitEnergy * (SLIT_MAX_WIDTH_DP - SLIT_MIN_WIDTH_DP)) * density
        val rx = (slitW * 0.56f).coerceAtLeast(1f)
        val ry = (SLIT_BEAM_DEPTH_DP * (0.65f + 0.35f * slitEnergy) * density).coerceAtLeast(1f)

        val peakBeamAlpha = pal.slitPeakAlpha * slitEnergy
        val midBeamAlpha = pal.slitMidAlpha * slitEnergy

        // True elliptical radial dome: alpha reaches exact 0 along the curved boundary (rx, ry),
        // preventing any flat horizontal cutoff at the bottom of the glow.
        canvas.save()
        canvas.translate(cx, 0f)
        canvas.scale(1f, ry / rx)
        shaderPaint.shader = RadialGradient(
            0f,
            0f,
            rx,
            intArrayOf(
                VaultPullTonePalette.withAlpha(slitColor, peakBeamAlpha),
                VaultPullTonePalette.withAlpha(slitColor, midBeamAlpha),
                Color.TRANSPARENT,
            ),
            floatArrayOf(0f, 0.50f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawCircle(0f, 0f, rx, shaderPaint)
        canvas.restore()

        val lineAlpha = (if (pal.isLightBackground) 0.84f else 0.92f) * slitEnergy
        val halfSlit = slitW / 2f
        shaderPaint.shader = LinearGradient(
            cx - halfSlit,
            0f,
            cx + halfSlit,
            0f,
            intArrayOf(
                Color.TRANSPARENT,
                VaultPullTonePalette.withAlpha(slitColor, lineAlpha),
                Color.TRANSPARENT,
            ),
            floatArrayOf(0f, 0.50f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(cx - halfSlit, 0f, cx + halfSlit, SLIT_THICKNESS_DP * density, shaderPaint)
        shaderPaint.shader = null
    }

    private fun drawCenterAura(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        discRadius: Float,
        density: Float,
        pal: VaultPullTonePalette,
    ) {
        val ea = auraProgress
        // Radius cap: the aura never exceeds AURA_RADIUS_DP; breathing modulates alpha only.
        val nominalOuterDp = AURA_RADIUS_DP * (AURA_MIN_SCALE + AURA_SCALE_SPAN * ea)
        var guardFactor = 1f
        var outerDp = nominalOuterDp
        if (glowGuardActive) {
            val gapDp = (pullTranslationPx - cy) / density
            outerDp = min(nominalOuterDp, gapDp).coerceAtLeast(0f)
            guardFactor = if (nominalOuterDp > 0f) (outerDp / nominalOuterDp).coerceIn(0f, 1f) else 0f
        }
        val outerRadius = outerDp * density
        if (outerRadius <= 1f) return

        val auraColor = VaultPullTonePalette.blendRgb(
            pal.mutedColor,
            pal.glowColor,
            AURA_COLOR_BASE + AURA_COLOR_GAIN * ea,
        )
        val breatheBoost = if (pal.isLightBackground) AURA_BREATHE_LIGHT_BOOST else AURA_BREATHE_DARK_BOOST
        val peakAlpha = min(
            AURA_PEAK_CAP,
            (pal.auraPeakAlpha * AURA_GLOW_BOOST + breatheBoost * breathePhase) * ea,
        ) * guardFactor
        val midAlpha = min(
            AURA_MID_CAP,
            (pal.auraMidAlpha * AURA_GLOW_BOOST + breatheBoost * AURA_MID_BREATHE_FACTOR * breathePhase) * ea,
        ) * guardFactor

        // Backlit radial aura radiating cleanly from behind the elevated surface disc
        val innerStop = ((discRadius * AURA_INNER_DISC_FACTOR) / outerRadius)
            .coerceIn(AURA_INNER_MIN_STOP, AURA_INNER_MAX_STOP)
        val midStop = (innerStop + (1f - innerStop) * AURA_MID_BLEND)
            .coerceIn(innerStop + AURA_MID_MIN_DELTA, AURA_MID_MAX_STOP)
        shaderPaint.shader = RadialGradient(
            cx,
            cy,
            outerRadius,
            intArrayOf(
                VaultPullTonePalette.withAlpha(auraColor, peakAlpha),
                VaultPullTonePalette.withAlpha(auraColor, peakAlpha),
                VaultPullTonePalette.withAlpha(auraColor, midAlpha),
                Color.TRANSPARENT,
            ),
            floatArrayOf(0f, innerStop, midStop, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawCircle(cx, cy, outerRadius, shaderPaint)
        shaderPaint.shader = null
    }

    private fun drawSurfaceDisc(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        discRadius: Float,
        discFade: Float,
        density: Float,
        pal: VaultPullTonePalette,
    ) {
        val ea = auraProgress
        // Unified Surface-filled circular disc descending translucently with the lock and
        // deepening on arming so there is no sudden pop-in.
        val fillAlpha = (DISC_FILL_BASE_ALPHA + DISC_FILL_ARMED_GAIN * ea) * discFade
        discFillPaint.color = VaultPullTonePalette.withAlpha(pal.surfaceColor, fillAlpha)
        canvas.drawCircle(cx, cy, discRadius, discFillPaint)

        // Smooth rim transition: quiet border while descending -> luminous theme glow when armed
        val armedRim = pal.rimAlpha * RIM_ARMED_MULTIPLIER + RIM_BREATHE_GAIN * breathePhase
        val rimAlpha = (RIM_QUIET_ALPHA * (1f - ea) + armedRim * ea) * discFade
        val rimColor = VaultPullTonePalette.blendRgb(pal.borderColor, pal.glowColor, ea)
        discRimPaint.strokeWidth = (RIM_QUIET_STROKE_DP + RIM_STROKE_GAIN_DP * ea) * density
        discRimPaint.color = VaultPullTonePalette.withAlpha(rimColor, rimAlpha)
        canvas.drawCircle(cx, cy, discRadius, discRimPaint)
    }

    private fun drawTopFeatherMask(
        canvas: Canvas,
        widthPx: Float,
        density: Float,
        pal: VaultPullTonePalette,
    ) {
        val maskH = TOP_MASK_HEIGHT_DP * density
        if (topMaskShader == null || cachedMaskBg != pal.background || cachedMaskHeight != maskH) {
            cachedMaskBg = pal.background
            cachedMaskHeight = maskH
            topMaskShader = LinearGradient(
                0f,
                0f,
                0f,
                maskH,
                VaultPullTonePalette.withAlpha(pal.background, 0.88f),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP,
            )
        }
        maskPaint.shader = topMaskShader
        canvas.drawRect(0f, 0f, widthPx, maskH, maskPaint)
    }

    companion object {
        private const val MIN_VISIBLE_EPSILON = 0.005f
        private const val DISC_FADE_MIN_EPSILON = 0.01f
        private const val SHACKLE_OPEN_MAX = 1.06f
        private const val SWELL_SCALE_MIN = 0.5f

        private const val LOCK_SIZE_DP = 31f
        private const val DISC_RADIUS_DP = 25f
        private const val DISC_MIN_SCALE = 0.92f
        private const val DISC_SCALE_SPAN = 0.08f
        private const val DISC_WARMUP_BASE = 0.75f
        private const val DISC_WARMUP_GAIN = 0.25f
        private const val DISC_FILL_BASE_ALPHA = 0.84f
        private const val DISC_FILL_ARMED_GAIN = 0.12f

        private const val RIM_QUIET_ALPHA = 0.60f
        private const val RIM_ARMED_MULTIPLIER = 1.25f
        private const val RIM_BREATHE_GAIN = 0.07f
        private const val RIM_QUIET_STROKE_DP = 0.95f
        private const val RIM_STROKE_GAIN_DP = 0.20f

        private const val MIN_CENTER_Y_DP = 48f
        private const val START_ABOVE_DP = 16f
        private const val EXIT_FADE_LEAD_DP = 4f
        private const val EXIT_FADE_SPAN_DP = 24f
        private const val SLIT_MIN_WIDTH_DP = 32f
        private const val SLIT_MAX_WIDTH_DP = 104f
        private const val SLIT_BEAM_DEPTH_DP = 42f
        private const val SLIT_THICKNESS_DP = 2f

        private const val AURA_RADIUS_DP = 46f
        private const val AURA_MIN_SCALE = 0.78f
        private const val AURA_SCALE_SPAN = 0.22f
        private const val AURA_GLOW_BOOST = 1.06f
        private const val AURA_COLOR_BASE = 0.55f
        private const val AURA_COLOR_GAIN = 0.45f
        private const val AURA_BREATHE_LIGHT_BOOST = 0.04f
        private const val AURA_BREATHE_DARK_BOOST = 0.07f
        private const val AURA_MID_BREATHE_FACTOR = 0.40f
        private const val AURA_PEAK_CAP = 0.80f
        private const val AURA_MID_CAP = 0.45f
        private const val AURA_INNER_DISC_FACTOR = 0.72f
        private const val AURA_INNER_MIN_STOP = 0.15f
        private const val AURA_INNER_MAX_STOP = 0.55f
        private const val AURA_MID_BLEND = 0.48f
        private const val AURA_MID_MIN_DELTA = 0.05f
        private const val AURA_MID_MAX_STOP = 0.88f
        private const val TOP_MASK_HEIGHT_DP = 12f

        /**
         * Computes the true vertical optical center of the lock silhouette in 24x24 icon space,
         * accounting for the shackle's rotation and lift at [shackleOpen] so the glyph stays
         * optically centered inside the circular disc throughout the unlock animation.
         */
        internal fun lockGlyphCenterY(shackleOpen: Float): Float =
            VaultLockGlyphRenderer.lockGlyphCenterY(shackleOpen)
    }
}
