package org.fossify.gallery.helpers

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.view.View
import android.view.animation.DecelerateInterpolator
import org.fossify.commons.extensions.beGone

/**
 * Hybrid finger-linked retract for [VaultPullGestureHandler] (Proposal D).
 *
 * Extracted as internal extensions so the gesture handler class stays within the detekt
 * function budget. While retracting, drop/aura/warmup are derived from the live translation
 * relative to the values captured when the reversal began, so the lock retraces its descent
 * continuously. The indicator's album-edge glow guard (radius capped at 46dp) stays active
 * for the whole retract and final exit, so no glow ever overlaps the album thumbnails.
 */

private fun smoothstep(x: Float): Float {
    val t = x.coerceIn(0f, 1f)
    return t * t * (VaultPullGestureHandler.SMOOTHSTEP_COEFFICIENT - 2f * t)
}

/** Calm ambient breathing pulse (alpha only; the glow radius stays capped at 46dp). */
internal fun VaultPullGestureHandler.startBreathing(startDelayMs: Long = VaultPullGestureHandler.SWELL_DURATION_MS) {
    breatheAnimator?.cancel()
    breatheAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
        startDelay = startDelayMs
        duration = VaultPullGestureHandler.BREATHE_HALF_CYCLE_MS
        repeatCount = ValueAnimator.INFINITE
        repeatMode = ValueAnimator.REVERSE
        interpolator = easeInOutSineInterpolator
        addUpdateListener { indicatorView.breathePhase = it.animatedValue as Float }
        start()
    }
}

internal fun VaultPullGestureHandler.captureRetractStart(translation: Float) {
    retractStartTranslation = translation.coerceAtLeast(1f)
    retractStartDrop = indicatorView.dropProgress
    retractStartAura = indicatorView.auraProgress
    retractStartWarmup = indicatorView.discWarmupProgress
    retractStartSwell = indicatorView.swellScale
}

internal fun VaultPullGestureHandler.enterRetract(translation: Float) {
    retracting = true
    captureRetractStart(translation)
    // Motion animators yield to the finger; a pending arm timer deliberately survives
    // so hysteresis jitter near the threshold never cancels an in-progress arm.
    cancelChoreography(cancelArmTimer = false)
    cancelViewPropertyAnimators()
    indicatorView.glowGuardActive = true
    indicatorView.breathePhase = 0f
}

internal fun VaultPullGestureHandler.applyTrackingRetract(translation: Float) {
    if (finalExitRunning) {
        cancelChoreography()
        cancelViewPropertyAnimators()
        indicatorView.alpha = 1f
        retracting = false
    }
    if (!retracting) enterRetract(translation)
    val translationDp = translation / density
    val startDp = retractStartTranslation / density
    val dropFactor = smoothstep(translationDp / startDp.coerceAtLeast(1f))
    indicatorView.dropProgress = retractStartDrop * dropFactor
    val auraSpanDp = (startDp - VaultPullGestureHandler.AURA_FADE_FLOOR_DP).coerceAtLeast(1f)
    val auraFactor = ((translationDp - VaultPullGestureHandler.AURA_FADE_FLOOR_DP) / auraSpanDp).coerceIn(0f, 1f)
    indicatorView.auraProgress = retractStartAura * auraFactor
    indicatorView.discWarmupProgress = retractStartWarmup * dropFactor
    indicatorView.swellScale = 1f + (retractStartSwell - 1f) * dropFactor
    indicatorView.slitEnergy = (1f - dropFactor) * VaultPullGestureHandler.RETRACT_SLIT_ENERGY
    indicatorView.slitToneBoost = indicatorView.slitEnergy
    if (translation < retractThreshold) {
        armed = false
    }
}

internal fun VaultPullGestureHandler.resumeThresholdEnter(translation: Float) {
    val wasArmed = armed
    retracting = false
    finalExitRunning = false
    cancelChoreography(cancelArmTimer = false)
    cancelViewPropertyAnimators()
    indicatorView.alpha = 1f
    indicatorView.glowGuardActive = false
    indicatorView.pullTranslationPx = translation
    val currentDrop = indicatorView.dropProgress
    if (currentDrop < 1f) {
        choreographyAnimators += ValueAnimator.ofFloat(currentDrop, 1f).apply {
            duration = (VaultPullGestureHandler.DROP_DURATION_MS * (1f - currentDrop)).toLong().coerceAtLeast(1L)
            interpolator = dropSettleInterpolator
            addUpdateListener { indicatorView.dropProgress = it.animatedValue as Float }
        }
    }
    val currentWarmup = indicatorView.discWarmupProgress
    if (currentWarmup < 1f) {
        choreographyAnimators += ValueAnimator.ofFloat(currentWarmup, 1f).apply {
            duration = (VaultPullGestureHandler.DISC_WARMUP_DURATION_MS * (1f - currentWarmup))
                .toLong().coerceAtLeast(1L)
            interpolator = linearInterpolator
            addUpdateListener { indicatorView.discWarmupProgress = it.animatedValue as Float }
        }
    }
    val startSlit = indicatorView.slitEnergy
    if (startSlit > 0f) {
        choreographyAnimators += ValueAnimator.ofFloat(0f, 1f).apply {
            duration = VaultPullGestureHandler.SLIT_CLOSE_DURATION_MS
            interpolator = easeInOutSineInterpolator
            addUpdateListener { anim ->
                val t = anim.animatedValue as Float
                indicatorView.slitEnergy = startSlit * (1f - t)
                indicatorView.slitToneBoost =
                    VaultPullGestureHandler.SLIT_CLOSE_TONE_BASE +
                        VaultPullGestureHandler.SLIT_CLOSE_TONE_GAIN * (1f - t)
            }
        }
    }
    val currentAura = indicatorView.auraProgress
    if (wasArmed && currentAura < 1f) {
        choreographyAnimators += ValueAnimator.ofFloat(currentAura, 1f).apply {
            duration = (VaultPullGestureHandler.AURA_BLOOM_DURATION_MS * (1f - currentAura)).toLong().coerceAtLeast(1L)
            interpolator = easeOutCubicInterpolator
            addUpdateListener { indicatorView.auraProgress = it.animatedValue as Float }
        }
    }
    choreographyAnimators.forEach { it.start() }
    if (wasArmed) {
        startBreathing()
    } else if (armRunnable == null) {
        armAfterDelay()
    }
}

internal fun VaultPullGestureHandler.startFinalExit() {
    if (finalExitRunning || indicatorView.visibility != View.VISIBLE) return
    cancelChoreography()
    finalExitRunning = true
    retracting = false
    armed = false
    indicatorView.glowGuardActive = true
    indicatorView.breathePhase = 0f
    containerView.animate()
        .translationY(0f)
        .setDuration(VaultPullGestureHandler.RETRACT_EXIT_DURATION_MS)
        .setInterpolator(DecelerateInterpolator())
        .start()
    val dropAnimator = ValueAnimator.ofFloat(indicatorView.dropProgress, 0f).apply {
        duration = VaultPullGestureHandler.RETRACT_EXIT_DURATION_MS
        interpolator = easeInOutSineInterpolator
        addUpdateListener { indicatorView.dropProgress = it.animatedValue as Float }
    }
    dropAnimator.addListener(object : AnimatorListenerAdapter() {
        override fun onAnimationEnd(animation: Animator) {
            if (finalExitRunning) {
                finalExitRunning = false
                thresholdMet = false
                retracting = false
                indicatorView.resetVisualState()
                indicatorView.beGone()
            }
        }

        override fun onAnimationCancel(animation: Animator) {
            finalExitRunning = false
        }
    })
    val exitAnimators = listOf(
        dropAnimator,
        ValueAnimator.ofFloat(1f, 0f).apply {
            duration = VaultPullGestureHandler.RETRACT_EXIT_DURATION_MS
            interpolator = easeInOutSineInterpolator
            addUpdateListener { indicatorView.alpha = it.animatedValue as Float }
        },
        ValueAnimator.ofFloat(indicatorView.slitEnergy, 0f).apply {
            duration = VaultPullGestureHandler.RETRACT_EXIT_DURATION_MS
            interpolator = linearInterpolator
            addUpdateListener { indicatorView.slitEnergy = it.animatedValue as Float }
        }
    )
    choreographyAnimators.addAll(exitAnimators)
    exitAnimators.forEach { it.start() }
}
