package org.fossify.gallery.helpers

import android.animation.Animator
import android.animation.TimeInterpolator
import android.animation.ValueAnimator
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.animation.DecelerateInterpolator
import android.view.animation.LinearInterpolator
import org.fossify.commons.extensions.beGone
import org.fossify.commons.extensions.beVisible
import org.fossify.gallery.views.VaultPullIndicatorView
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Pull-to-open gesture for the encrypted vault.
 *
 * 1. While pulling past [PRE_PULL_START_DP], only a thin horizontal light slit softly opens at the
 *    top edge under the search bar in the active theme's `primary` hue; the lock and disc stay
 *    hidden until threshold is crossed.
 * 2. Crossing [HOLD_OPEN_THRESHOLD_DP] drops the translucent surface disc and closed lock smoothly
 *    through the slit (0..460ms) while the slit closes (100..420ms).
 * 3. At exact [ARM_DELAY_MS] (580ms), `armed` becomes `true` with haptic feedback and triggers the
 *    armed glow reveal: the disc rim transitions from border to luminous theme glow, the backlit
 *    radial aura blooms, and the calm breathing glow starts, while the closed lock icon remains
 *    completely unchanged.
 * 4. Short/early releases only snap back; releasing once armed opens the vault.
 * 5. Hybrid retract: once the finger reverses below the threshold, the lock retraces its descent
 *    finger-linked (drop/aura derived from translation), the aura pre-fades by 55dp and stays
 *    capped by the indicator's album-edge guard, and the final exit below 26dp (or past the
 *    origin) animates through the slit instead of vanishing in one frame.
 */
class VaultPullGestureHandler(
    internal val containerView: View,
    internal val indicatorView: VaultPullIndicatorView,
    private val isListAtTop: () -> Boolean,
    private val paletteProvider: () -> AppearancePalette,
    private val dispatchToChildren: (MotionEvent) -> Unit,
    private val onVaultOpen: () -> Unit,
) {
    private val touchSlop = ViewConfiguration.get(containerView.context).scaledTouchSlop
    internal val density = containerView.context.resources.displayMetrics.density
    private val prePullStart = PRE_PULL_START_DP * density
    private val holdThreshold = HOLD_OPEN_THRESHOLD_DP * density
    internal val retractThreshold = RETRACT_HIDE_THRESHOLD_DP * density

    private var startRawX = 0f
    private var startRawY = 0f
    private var gestureStarted = false
    private var cancelDispatched = false
    internal var thresholdMet = false
    internal var armed = false
    internal var armRunnable: Runnable? = null
    internal val choreographyAnimators = mutableListOf<Animator>()
    internal var breatheAnimator: ValueAnimator? = null
    internal var retracting = false
    internal var finalExitRunning = false
    internal var retractStartTranslation = 0f
    internal var retractStartDrop = 0f
    internal var retractStartAura = 0f
    internal var retractStartWarmup = 0f
    internal var retractStartSwell = 1f

    internal val linearInterpolator = LinearInterpolator()

    internal val easeOutCubicInterpolator = TimeInterpolator { t ->
        val inv = 1f - t.coerceIn(0f, 1f)
        1f - inv * inv * inv
    }

    internal val easeInOutSineInterpolator = TimeInterpolator { t ->
        (-(cos(PI * t.coerceIn(0f, 1f)) - 1.0) / 2.0).toFloat()
    }

    internal val dropSettleInterpolator = TimeInterpolator { t ->
        if (t < DROP_SETTLE_SPLIT) {
            val u = t / DROP_SETTLE_SPLIT
            val quad = if (u < 0.5f) 2f * u * u else 1f - (-2f * u + 2f) * (-2f * u + 2f) / 2f
            quad * (1f + DROP_SETTLE_OVERSHOOT)
        } else {
            val u = (t - DROP_SETTLE_SPLIT) / (1f - DROP_SETTLE_SPLIT)
            val inv = 1f - u
            (1f + DROP_SETTLE_OVERSHOOT) - DROP_SETTLE_OVERSHOOT * (1f - inv * inv * inv)
        }
    }

    fun handleTouchEvent(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                gestureStarted = isListAtTop()
                if (gestureStarted) {
                    startRawX = ev.rawX
                    startRawY = ev.rawY
                    indicatorView.applyTonePalette(VaultPullTonePalette.resolve(paletteProvider()))
                }
                resetThresholdState()
                cancelDispatched = false
            }

            MotionEvent.ACTION_MOVE -> {
                if (gestureStarted) {
                    val deltaX = abs(ev.rawX - startRawX)
                    val deltaY = ev.rawY - startRawY
                    if (deltaY > 0 && (cancelDispatched || deltaY > deltaX)) {
                        val translation = computeRubberBandTranslationPx(deltaY, density)
                        if (translation > touchSlop || cancelDispatched) {
                            if (!cancelDispatched) {
                                cancelDispatched = true
                                val cancelEvent = MotionEvent.obtain(ev).apply { action = MotionEvent.ACTION_CANCEL }
                                dispatchToChildren(cancelEvent)
                                cancelEvent.recycle()
                            }
                            containerView.translationY = translation
                            indicatorView.pullTranslationPx = translation

                            when {
                                translation >= holdThreshold -> {
                                    if (!thresholdMet) {
                                        thresholdMet = true
                                        triggerThresholdEnter(translation)
                                    } else if (retracting) {
                                        resumeThresholdEnter(translation)
                                    }
                                }

                                thresholdMet && translation >= prePullStart -> {
                                    // Hybrid retract (incl. the 76..95dp hysteresis band): the lock
                                    // retraces its descent finger-linked and the aura pre-fades
                                    // instead of snapping off in a single frame.
                                    applyTrackingRetract(translation)
                                }

                                thresholdMet -> {
                                    startFinalExit()
                                }

                                translation >= prePullStart -> {
                                    val preFraction = ((translation - prePullStart) / (holdThreshold - prePullStart))
                                        .coerceIn(0f, 1f)
                                    showPrePullSlit(preFraction)
                                }

                                else -> {
                                    thresholdMet = false
                                    armed = false
                                    hideIndicator()
                                }
                            }
                            return true
                        }
                    } else if (deltaY <= 0 && containerView.translationY > 0f) {
                        if (indicatorView.visibility == View.VISIBLE) {
                            startFinalExit()
                        } else {
                            containerView.translationY = 0f
                            thresholdMet = false
                            armed = false
                            hideIndicator()
                        }
                        if (isListAtTop()) gestureStarted = false
                    }
                }
            }

            MotionEvent.ACTION_UP -> {
                if (gestureStarted) {
                    val shouldOpenVault = thresholdMet && armed && !finalExitRunning
                    resetGesture()
                    gestureStarted = false
                    if (shouldOpenVault) onVaultOpen()
                    if (cancelDispatched) return true
                }
            }

            MotionEvent.ACTION_CANCEL -> {
                if (gestureStarted) {
                    resetGesture()
                    gestureStarted = false
                }
            }
        }
        return false
    }

    private fun showPrePullSlit(preFraction: Float) {
        indicatorView.animate().cancel()
        indicatorView.alpha = 1f
        if (indicatorView.visibility != View.VISIBLE) {
            indicatorView.beVisible()
            indicatorView.bringToFront()
        }
        indicatorView.thresholdActive = false
        indicatorView.slitEnergy = preFraction * PRE_SLIT_MAX_ENERGY
        indicatorView.slitToneBoost = preFraction * PRE_SLIT_TONE_BOOST
    }

    private fun triggerThresholdEnter(translation: Float) {
        cancelChoreography()
        indicatorView.applyTonePalette(VaultPullTonePalette.resolve(paletteProvider()))
        indicatorView.animate().cancel()
        indicatorView.alpha = 1f
        indicatorView.pullTranslationPx = translation
        indicatorView.thresholdActive = true
        retracting = false
        indicatorView.glowGuardActive = false
        indicatorView.breathePhase = 0f
        if (indicatorView.visibility != View.VISIBLE) {
            indicatorView.beVisible()
            indicatorView.bringToFront()
        }

        if (!ValueAnimator.areAnimatorsEnabled()) {
            indicatorView.dropProgress = 1f
            indicatorView.discWarmupProgress = 1f
            indicatorView.slitEnergy = 0f
            indicatorView.toneProgress = 1f
            indicatorView.auraProgress = 1f
            indicatorView.shackleOpen = 0f
            indicatorView.swellScale = 1f
            armed = true
            indicatorView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            return
        }

        indicatorView.dropProgress = 0f
        indicatorView.discWarmupProgress = 0f
        indicatorView.toneProgress = 1f
        indicatorView.auraProgress = 0f
        indicatorView.shackleOpen = 0f
        indicatorView.swellScale = 1f
        indicatorView.slitEnergy = SLIT_PEAK_ENERGY
        indicatorView.slitToneBoost = 1f

        // 1. Surface disc + closed lock drop calmly through the top light slit (0..460ms)
        choreographyAnimators += ValueAnimator.ofFloat(0f, 1f).apply {
            duration = DROP_DURATION_MS
            interpolator = dropSettleInterpolator
            addUpdateListener { indicatorView.dropProgress = it.animatedValue as Float }
        }

        // 2. Translucent surface disc opacity warmup alongside the lock descent (0..280ms)
        choreographyAnimators += ValueAnimator.ofFloat(0f, 1f).apply {
            duration = DISC_WARMUP_DURATION_MS
            interpolator = linearInterpolator
            addUpdateListener { indicatorView.discWarmupProgress = it.animatedValue as Float }
        }

        // 3. Top slit closes serenely (100..420ms) well before the center aura begins (580ms)
        choreographyAnimators += ValueAnimator.ofFloat(0f, 1f).apply {
            startDelay = SLIT_CLOSE_DELAY_MS
            duration = SLIT_CLOSE_DURATION_MS
            interpolator = easeInOutSineInterpolator
            addUpdateListener { anim ->
                val t = anim.animatedValue as Float
                indicatorView.slitEnergy = SLIT_PEAK_ENERGY * (1f - t)
                indicatorView.slitToneBoost = 0.75f + 0.25f * (1f - t)
            }
        }

        choreographyAnimators.forEach { it.start() }
        armAfterDelay()
    }

    internal fun armAfterDelay() {
        val runnable = Runnable {
            armRunnable = null
            if (thresholdMet && containerView.translationY >= retractThreshold) {
                armed = true
                indicatorView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                // While retracting inside the hysteresis band the arm is latched but the
                // reveal is deferred; resumeThresholdEnter() blooms from the tracked state.
                if (!retracting) startArmedReveal()
            }
        }
        armRunnable = runnable
        indicatorView.postDelayed(runnable, ARM_DELAY_MS)
    }

    /**
     * Frame-locked armed reveal: starts strictly when `armed` flips to `true`, so the backlit
     * aura and glow rim never appear before releasing would succeed while the closed lock icon
     * stays unchanged.
     */
    private fun startArmedReveal() {
        if (!ValueAnimator.areAnimatorsEnabled()) return

        val currentAura = indicatorView.auraProgress
        val armedAnimators = listOf(
            // Backlit radial aura + disc deepening + quiet-border -> glow rim transition (360ms).
            // Starts from the tracked value so a resumed retract never pops the aura.
            ValueAnimator.ofFloat(currentAura, 1f).apply {
                duration = (AURA_BLOOM_DURATION_MS * (1f - currentAura)).toLong().coerceAtLeast(1L)
                interpolator = easeOutCubicInterpolator
                addUpdateListener { indicatorView.auraProgress = it.animatedValue as Float }
            },
            // Subtle +4.5% organic settle swell for the surface disc (380ms)
            ValueAnimator.ofFloat(0f, 1f).apply {
                duration = SWELL_DURATION_MS
                interpolator = linearInterpolator
                addUpdateListener { anim ->
                    val eased = easeInOutSineInterpolator.getInterpolation(anim.animatedValue as Float)
                    indicatorView.swellScale = 1f + SWELL_SCALE_AMPLITUDE * sin(eased * PI).toFloat()
                }
            },
        )

        choreographyAnimators.addAll(armedAnimators)
        armedAnimators.forEach { it.start() }
        startBreathing()
    }

    private fun hideIndicator() {
        cancelChoreography()
        indicatorView.animate().cancel()
        retracting = false
        indicatorView.resetVisualState()
        indicatorView.beGone()
    }

    private fun resetThresholdState() {
        thresholdMet = false
        armed = false
        retracting = false
        finalExitRunning = false
        cancelChoreography()
        cancelViewPropertyAnimators()
        indicatorView.resetVisualState()
    }

    private fun resetGesture() {
        containerView.animate()
            .translationY(0f)
            .setDuration(RESET_ANIM_MS)
            .setInterpolator(DecelerateInterpolator())
            .start()

        cancelChoreography()
        if (indicatorView.visibility == View.VISIBLE) {
            indicatorView.animate()
                .alpha(0f)
                .setDuration(RESET_ANIM_MS)
                .setInterpolator(DecelerateInterpolator())
                .withEndAction {
                    indicatorView.resetVisualState()
                    indicatorView.beGone()
                }
                .start()
        } else {
            indicatorView.resetVisualState()
        }

        thresholdMet = false
        armed = false
        retracting = false
    }

    internal fun cancelViewPropertyAnimators() {
        containerView.animate().cancel()
        indicatorView.animate().cancel()
    }

    internal fun cancelChoreography(cancelArmTimer: Boolean = true) {
        if (cancelArmTimer) {
            armRunnable?.let { indicatorView.removeCallbacks(it) }
            armRunnable = null
        }
        finalExitRunning = false
        choreographyAnimators.forEach { it.cancel() }
        choreographyAnimators.clear()
        breatheAnimator?.cancel()
        breatheAnimator = null
    }

    companion object {
        const val MAX_TRANSLATION_DP = 115f
        private const val PRE_PULL_START_DP = 26f
        const val HOLD_OPEN_THRESHOLD_DP = 95f
        const val RETRACT_HIDE_THRESHOLD_DP = 76f
        const val TRANSLATION_FACTOR = 0.45f
        private const val RUBBER_BAND_RESISTANCE = 0.45f

        /**
         * Linear pull up to [HOLD_OPEN_THRESHOLD_DP] (95dp), then smooth asymptotic rubber-band
         * damping toward [MAX_TRANSLATION_DP] (115dp) so the list feels cushioned instead of
         * hitting a hard wall or sagging unnecessarily far down the screen.
         */
        fun computeRubberBandTranslationPx(deltaYPx: Float, density: Float): Float {
            if (deltaYPx <= 0f || density <= 0f) return 0f
            val rawDp = (deltaYPx / density) * TRANSLATION_FACTOR
            if (rawDp <= HOLD_OPEN_THRESHOLD_DP) {
                return rawDp * density
            }
            val extraDp = rawDp - HOLD_OPEN_THRESHOLD_DP
            val budgetDp = MAX_TRANSLATION_DP - HOLD_OPEN_THRESHOLD_DP
            val scaledExtra = extraDp * RUBBER_BAND_RESISTANCE
            val dampedExtra = budgetDp * scaledExtra / (budgetDp + scaledExtra)
            return (HOLD_OPEN_THRESHOLD_DP + dampedExtra)
                .coerceAtMost(MAX_TRANSLATION_DP) * density
        }

        private const val PRE_SLIT_MAX_ENERGY = 0.72f
        private const val PRE_SLIT_TONE_BOOST = 0.50f
        private const val SLIT_PEAK_ENERGY = 0.86f

        internal const val DROP_DURATION_MS = 460L
        internal const val DISC_WARMUP_DURATION_MS = 280L
        private const val DROP_SETTLE_SPLIT = 0.62f
        private const val DROP_SETTLE_OVERSHOOT = 0.04f
        private const val SLIT_CLOSE_DELAY_MS = 100L
        internal const val SLIT_CLOSE_DURATION_MS = 320L
        const val ARM_DELAY_MS = 580L
        internal const val AURA_FADE_FLOOR_DP = 55f
        internal const val RETRACT_SLIT_ENERGY = 0.45f
        internal const val RETRACT_EXIT_DURATION_MS = 200L
        internal const val SMOOTHSTEP_COEFFICIENT = 3f
        internal const val SLIT_CLOSE_TONE_BASE = 0.75f
        internal const val SLIT_CLOSE_TONE_GAIN = 0.25f
        internal const val AURA_BLOOM_DURATION_MS = 360L
        internal const val SWELL_DURATION_MS = 380L
        private const val SWELL_SCALE_AMPLITUDE = 0.045f
        internal const val BREATHE_HALF_CYCLE_MS = 2000L
        private const val RESET_ANIM_MS = 270L
    }
}
