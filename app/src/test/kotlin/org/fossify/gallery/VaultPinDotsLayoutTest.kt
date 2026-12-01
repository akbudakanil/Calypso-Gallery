package org.fossify.gallery

import org.fossify.gallery.helpers.VAULT_PIN_DOTS_MAX_LENGTH
import org.fossify.gallery.views.VaultPinDotsView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VaultPinDotsLayoutTest {

    @Test
    fun pinDotsMaxLengthIsCappedAtTwelve() {
        assertEquals(EXPECTED_MAX_SLOTS, VAULT_PIN_DOTS_MAX_LENGTH)
        assertEquals(EXPECTED_MAX_SLOTS, VaultPinDotsView.MAX_SLOTS)
    }

    @Test
    fun compactCapsuleStaysLegibleAndWithinKeypadWidthAcrossFourToTwelveDigits() {
        val m4 = VaultPinDotsView.computeCapsuleMetrics(MIN_PIN_SLOTS)
        val m6 = VaultPinDotsView.computeCapsuleMetrics(SIX_SLOTS)
        val m8 = VaultPinDotsView.computeCapsuleMetrics(EIGHT_SLOTS)
        val m10 = VaultPinDotsView.computeCapsuleMetrics(TEN_SLOTS)
        val m12 = VaultPinDotsView.computeCapsuleMetrics(EXPECTED_MAX_SLOTS)

        assertEquals(BASE_DOT_DP, m4.dotDp, DELTA)
        assertEquals(BASE_DOT_DP, m8.dotDp, DELTA)
        assertEquals(TEN_DIGIT_DOT_DP, m10.dotDp, DELTA)
        assertEquals(MIN_DOT_DP, m12.dotDp, DELTA)

        assertEquals(FOUR_DIGIT_WIDTH_DP, m4.capsuleWidthDp, DELTA)
        assertEquals(SIX_DIGIT_WIDTH_DP, m6.capsuleWidthDp, DELTA)
        assertEquals(EIGHT_DIGIT_WIDTH_DP, m8.capsuleWidthDp, DELTA)
        assertEquals(TWELVE_DIGIT_WIDTH_DP, m12.capsuleWidthDp, DELTA)

        for (count in MIN_PIN_SLOTS..EXPECTED_MAX_SLOTS) {
            val metrics = VaultPinDotsView.computeCapsuleMetrics(count)
            assertTrue(
                "Capsule width (${metrics.capsuleWidthDp}dp) at $count digits must fit inside ${KEYPAD_WIDTH_DP}dp",
                metrics.capsuleWidthDp <= KEYPAD_WIDTH_DP,
            )
            val pulsedDiameter = metrics.dotDp * MAX_PULSE_MULTIPLIER
            assertTrue(
                "Pulsed dots ($pulsedDiameter dp) must not overlap step (${metrics.stepDp} dp) at $count digits",
                metrics.stepDp - pulsedDiameter >= MIN_PULSED_GAP_DP,
            )
        }
    }

    private companion object {
        const val MIN_PIN_SLOTS = 4
        const val SIX_SLOTS = 6
        const val EIGHT_SLOTS = 8
        const val TEN_SLOTS = 10
        const val EXPECTED_MAX_SLOTS = 12
        const val KEYPAD_WIDTH_DP = 258f
        const val BASE_DOT_DP = 9.2f
        const val TEN_DIGIT_DOT_DP = 8.6f
        const val MIN_DOT_DP = 8.0f
        const val FOUR_DIGIT_WIDTH_DP = 109.7f
        const val SIX_DIGIT_WIDTH_DP = 152.7f
        const val EIGHT_DIGIT_WIDTH_DP = 195.7f
        const val TWELVE_DIGIT_WIDTH_DP = 247.9f
        const val MAX_PULSE_MULTIPLIER = 1.38f
        const val MIN_PULSED_GAP_DP = 7.0f
        const val DELTA = 0.05f
    }
}
