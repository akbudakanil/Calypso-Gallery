package org.fossify.gallery

import org.fossify.gallery.helpers.CryptoDualProgressTracker
import org.fossify.gallery.helpers.OperationProgressFormatter
import org.junit.Assert.assertEquals
import org.junit.Test

class OperationProgressFormatterTest {
    @Test
    fun computePercentHandlesZeroNegativeAndOutOfRangeValues() {
        assertEquals(0, OperationProgressFormatter.computePercent(0, 0))
        assertEquals(0, OperationProgressFormatter.computePercent(5, 0))
        assertEquals(0, OperationProgressFormatter.computePercent(-3, 10))
        assertEquals(50, OperationProgressFormatter.computePercent(5, 10))
        assertEquals(100, OperationProgressFormatter.computePercent(15, 10))
    }

    @Test
    fun formatCountSummarySupportsByteScaledProgressBar() {
        assertEquals(
            "0 / 4 (0%)",
            OperationProgressFormatter.formatCountSummary(current = 0, total = 4)
        )
        assertEquals(
            "1 / 4 (75%)",
            OperationProgressFormatter.formatCountSummary(
                current = 1,
                total = 4,
                barCurrent = 750,
                barMax = 1000
            )
        )
        assertEquals(
            "2 / 4 (50%)",
            OperationProgressFormatter.formatCountSummary(
                current = 2,
                total = 4,
                barCurrent = 0,
                barMax = 0
            )
        )
    }

    @Test
    fun resolveNotificationContentTextUsesExplicitTextOrSummaryUnlessIndeterminate() {
        assertEquals(
            "photo.jpg",
            OperationProgressFormatter.resolveNotificationContentText(
                current = 3,
                max = 10,
                indeterminate = false,
                explicitText = "photo.jpg"
            )
        )
        assertEquals(
            "3 / 10 (30%)",
            OperationProgressFormatter.resolveNotificationContentText(
                current = 3,
                max = 10,
                indeterminate = false,
                explicitText = ""
            )
        )
        assertEquals(
            "",
            OperationProgressFormatter.resolveNotificationContentText(
                current = 0,
                max = 1,
                indeterminate = true,
                explicitText = ""
            )
        )
    }

    @Test
    fun cryptoDualProgressTrackerTracksIndependentTransferAndCleanupBarsWithByteGranularity() {
        val tracker = CryptoDualProgressTracker(
            totalItems = 2,
            totalBytes = 1000L,
            isEncrypt = true
        )

        val midFirstTransfer = tracker.updateTransferBytes(bytesDone = 250L, itemTotalBytes = 500L)
        assertEquals(0, midFirstTransfer.transferCurrent)
        assertEquals(2, midFirstTransfer.transferTotal)
        assertEquals(250, midFirstTransfer.transferBarCurrent)
        assertEquals(0, midFirstTransfer.cleanupBarCurrent)
        assertEquals(175, midFirstTransfer.notificationCurrent) // 250 * 70 / 100

        val doneFirstTransfer = tracker.completeTransferItem(500L)
        assertEquals(1, doneFirstTransfer.transferCurrent)
        assertEquals(500, doneFirstTransfer.transferBarCurrent)
        assertEquals(0, doneFirstTransfer.cleanupCurrent)
        assertEquals(350, doneFirstTransfer.notificationCurrent)

        val midFirstCleanup = tracker.updateCleanupBytes(bytesDone = 250L, itemTotalBytes = 500L)
        assertEquals(0, midFirstCleanup.cleanupCurrent)
        assertEquals(250, midFirstCleanup.cleanupBarCurrent)
        assertEquals(425, midFirstCleanup.notificationCurrent) // (500*70 + 250*30) / 100

        val doneFirstCleanup = tracker.completeCleanupItem(500L)
        assertEquals(1, doneFirstCleanup.cleanupCurrent)
        assertEquals(500, doneFirstCleanup.cleanupBarCurrent)
        assertEquals(500, doneFirstCleanup.notificationCurrent)

        val doneAll = tracker.completeSkippedItem(500L)
        assertEquals(2, doneAll.transferCurrent)
        assertEquals(1000, doneAll.transferBarCurrent)
        assertEquals(2, doneAll.cleanupCurrent)
        assertEquals(1000, doneAll.cleanupBarCurrent)
        assertEquals(1000, doneAll.notificationCurrent)
    }

    @Test
    fun cryptoDualProgressTrackerUsesPerItemFractionWithoutEndSnap() {
        // Heterogeneous sizes: first item is 900 of the (underestimated) 1000 total bytes.
        // The old growing-denominator model lagged at 810/1000 and snapped to 1000 at the end.
        val tracker = CryptoDualProgressTracker(
            totalItems = 2,
            totalBytes = 1000L,
            isEncrypt = true
        )

        val nearEndOfFirst = tracker.updateTransferBytes(bytesDone = 810L, itemTotalBytes = 900L)
        assertEquals(450, nearEndOfFirst.transferBarCurrent)

        val firstDone = tracker.completeTransferItem(900L)
        assertEquals(500, firstDone.transferBarCurrent)

        val midSecond = tracker.updateTransferBytes(bytesDone = 50L, itemTotalBytes = 100L)
        assertEquals(750, midSecond.transferBarCurrent)

        val allDone = tracker.completeTransferItem(100L)
        assertEquals(1000, allDone.transferBarCurrent)

        // Zero initial byte total (single stream without an estimate) must not jump to max.
        val single = CryptoDualProgressTracker(totalItems = 1, totalBytes = 0L, isEncrypt = false)
        assertEquals(500, single.updateTransferBytes(bytesDone = 50L, itemTotalBytes = 100L).transferBarCurrent)
        assertEquals(1000, single.completeTransferItem(100L).transferBarCurrent)
    }

    @Test
    fun cryptoDualProgressTrackerWeightsDecryptNotificationAndThrottlesByteUpdates() {
        val tracker = CryptoDualProgressTracker(
            totalItems = 2,
            totalBytes = 1000L,
            isEncrypt = false
        )

        val s1 = tracker.completeTransferItem(500L)
        assertEquals(500, s1.transferBarCurrent)
        assertEquals(0, s1.cleanupBarCurrent)
        assertEquals(475, s1.notificationCurrent) // 500 * 95 / 100

        assertEquals(true, tracker.shouldPublishUiUpdate(s1, nowMs = 1_000L, minIntervalMs = 80L))

        val byteTick = tracker.updateTransferBytes(bytesDone = 100L, itemTotalBytes = 500L)
        assertEquals(false, tracker.shouldPublishUiUpdate(byteTick, nowMs = 1_020L, minIntervalMs = 80L))
        assertEquals(true, tracker.shouldPublishUiUpdate(byteTick, nowMs = 1_100L, minIntervalMs = 80L))

        val doneCleanup1 = tracker.completeCleanupItem(500L)
        // Item count changed (cleanupCurrent 0 -> 1), so publishes immediately even within interval.
        assertEquals(true, tracker.shouldPublishUiUpdate(doneCleanup1, nowMs = 1_110L, minIntervalMs = 80L))
    }
}
