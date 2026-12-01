package org.fossify.gallery

import org.fossify.gallery.helpers.FolderCryptoPhase
import org.fossify.gallery.helpers.FolderCryptoProgress
import org.fossify.gallery.helpers.FolderCryptoProgressTracker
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
    fun folderCryptoProgressTrackerKeepsTrueItemCountsAcross70And30PercentPhases() {
        val tracker = FolderCryptoProgressTracker(totalItems = 770)
        tracker.beginFolder()

        val midTransfer = tracker.onProgress(
            FolderCryptoProgress(
                phase = FolderCryptoPhase.TRANSFER,
                current = 385,
                total = 770,
                barCurrent = 35,
                barMax = 100
            )
        )
        assertEquals(385, midTransfer.current)
        assertEquals(770, midTransfer.total)
        assertEquals(35, midTransfer.barCurrent)
        assertEquals("385 / 770 (35%)", OperationProgressFormatter.formatCountSummary(
            midTransfer.current,
            midTransfer.total,
            midTransfer.barCurrent,
            midTransfer.barMax
        ))

        val endTransfer = tracker.onProgress(
            FolderCryptoProgress(
                phase = FolderCryptoPhase.TRANSFER,
                current = 770,
                total = 770,
                barCurrent = 70,
                barMax = 100
            )
        )
        assertEquals(770, endTransfer.current)
        assertEquals(70, endTransfer.barCurrent)
        assertEquals("770 / 770 (70%)", OperationProgressFormatter.formatCountSummary(
            endTransfer.current,
            endTransfer.total,
            endTransfer.barCurrent,
            endTransfer.barMax
        ))

        val midCleanup = tracker.onProgress(
            FolderCryptoProgress(
                phase = FolderCryptoPhase.CLEANUP,
                current = 385,
                total = 770,
                barCurrent = 85,
                barMax = 100
            )
        )
        assertEquals(385, midCleanup.current)
        assertEquals(770, midCleanup.total)
        assertEquals(85, midCleanup.barCurrent)

        val endCleanup = tracker.onProgress(
            FolderCryptoProgress(
                phase = FolderCryptoPhase.CLEANUP,
                current = 770,
                total = 770,
                barCurrent = 100,
                barMax = 100
            )
        )
        assertEquals(770, endCleanup.current)
        assertEquals(100, endCleanup.barCurrent)
    }

    @Test
    fun folderCryptoProgressTrackerAggregatesMultipleFoldersAndPublishesPhaseTransitions() {
        val tracker = FolderCryptoProgressTracker(totalItems = 150)

        tracker.beginFolder()
        val f1Transfer = tracker.onProgress(FolderCryptoProgress(FolderCryptoPhase.TRANSFER, 100, 100, 70, 100))
        val f1Cleanup = tracker.onProgress(FolderCryptoProgress(FolderCryptoPhase.CLEANUP, 100, 100, 100, 100))
        assertEquals(100, f1Transfer.current)
        assertEquals(46, f1Transfer.barCurrent)
        assertEquals(100, f1Cleanup.current)
        assertEquals(90, f1Cleanup.barCurrent)

        tracker.beginFolder()
        val f2Transfer = tracker.onProgress(FolderCryptoProgress(FolderCryptoPhase.TRANSFER, 50, 50, 70, 100))
        val f2Cleanup = tracker.onProgress(FolderCryptoProgress(FolderCryptoPhase.CLEANUP, 50, 50, 100, 100))
        assertEquals(150, f2Transfer.current)
        assertEquals(70, f2Transfer.barCurrent)
        assertEquals(150, f2Cleanup.current)
        assertEquals(100, f2Cleanup.barCurrent)

        val t1 = FolderCryptoProgress(FolderCryptoPhase.TRANSFER, 10, 150, 4, 100)
        val t2 = FolderCryptoProgress(FolderCryptoPhase.TRANSFER, 11, 150, 5, 100)
        val c1 = FolderCryptoProgress(FolderCryptoPhase.CLEANUP, 1, 150, 70, 100)
        assertEquals(true, tracker.shouldPublishUiUpdate(t1, nowMs = 1_000L, minIntervalMs = 80L))
        assertEquals(false, tracker.shouldPublishUiUpdate(t2, nowMs = 1_020L, minIntervalMs = 80L))
        assertEquals(true, tracker.shouldPublishUiUpdate(c1, nowMs = 1_020L, minIntervalMs = 80L))
    }
}
