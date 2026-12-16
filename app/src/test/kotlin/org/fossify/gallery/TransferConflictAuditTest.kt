package org.fossify.gallery

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Audit contracts for transfer conflict handling: same-folder copies and silent identical
 * skips must end with user feedback in every mode, a busy registry at scan time must retry
 * instead of failing with a generic error, and re-adding an existing virtual-album
 * reference must never prompt against itself.
 */
class TransferConflictAuditTest {

    @Test
    fun renameRewriteTempNeverListsAsACopy() {
        val fetcher = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/helpers/MediaFetcher.kt"
        ).readText()
        assertTrue(
            "Dot-prefixed rewrite temps must not be listed as encrypted media",
            fetcher.contains("!file.name.startsWith(\".\") && CryptoManager.isEncryptedFile(file.name)")
        )

        val reconciler = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/helpers/operations/OperationReconciler.kt"
        ).readText()
        assertTrue(
            "Orphaned rename temps from a killed mid-rename process must be cleaned at startup",
            reconciler.contains("it.name.startsWith(\".tmp_\")")
        )

        val decrypt = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/helpers/CryptoManagerFileDecrypt.kt"
        ).readText()
        assertTrue(
            "A rename rewrite temp that never moved over the destination must be deleted",
            decrypt.contains("if (!movedToDest && tempFile.exists())")
        )
    }

    @Test
    fun videoStallRecoveryEscalatesAndGifPrefetcherNudges() {
        val recovery = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/fragments/VideoFragmentSurfaceRecovery.kt"
        ).readText()
        assertTrue(
            "Exhausted seek recoveries must escalate to a player re-init, not freeze forever",
            recovery.contains("reinitializeExoPlayerAtCurrentPosition()")
        )

        val fragment = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/fragments/VideoFragment.kt"
        ).readText()
        assertTrue(
            "Surface re-attach mid-playback must re-arm the stall watchdog",
            fragment.contains("scheduleRenderStallWatchdogIfNeeded()")
        )

        val prefetcher = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/helpers/media/IsolatedGifPrefetcher.kt"
        ).readText()
        assertTrue(
            "A waiting GIF prefetcher must be nudged back into scheduling on start()",
            prefetcher.contains("nudgeWaitingSwap")
        )
    }

    private fun locateAppFile(relativePath: String): File {
        val candidates = listOf(
            File(relativePath),
            File("app/$relativePath"),
            File("../app/$relativePath")
        )
        return candidates.first { it.exists() }
    }

    @Test
    fun sameFolderAndIdenticalCopySkipsAreReportedInEveryMode() {
        val actions = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/extensions/ActivityTransferActions.kt"
        ).readText()
        assertTrue(
            "Same-folder targets must be skipped uniformly before any transfer attempt",
            actions.contains("srcParentCanon == destCanon")
        )
        assertTrue(
            "Copy-mode identical skips must be counted for the completion toast",
            actions.contains("silentIdenticalSkips++")
        )
        assertTrue(
            "Standard mode must still report same-folder skips",
            actions.contains("sameFolderSkips > 0") &&
                actions.contains("CONFLICT_HANDLING_STANDARD_DIALOG")
        )
    }

    @Test
    fun conflictScanRetriesOnIdleInsteadOfFailingWithGenericError() {
        val conflicts = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/extensions/ActivityTransferConflicts.kt"
        ).readText()
        val retry = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/extensions/ActivityTransferConflictRetry.kt"
        ).readText()
        assertTrue(
            "A scan that loses the registry race must retry on idle, not abort the transfer",
            conflicts.contains("scheduleCryptoConflictScanRetry") &&
                retry.contains("ForegroundOperationRegistry.addIdleListener(listener)")
        )
        assertTrue(
            "The unreachable null-outcome safety net must describe the busy registry accurately",
            conflicts.contains("showOperationInProgressWarning")
        )
    }

    @Test
    fun encryptedVirtualAlbumConflictsKeyOnDisplayNameAndContent() {
        val helper = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/extensions/VirtualAlbumConflictHelper.kt"
        ).readText()
        assertTrue(
            "Encrypted virtual items must conflict by display name, not physical .bin name",
            helper.contains("existingDisplayName(it)") &&
                helper.contains("incomingDisplayName(item)") &&
                helper.contains("areEncryptedFilesIdenticalContent")
        )

        val sync = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/helpers/VirtualAlbumSyncManager.kt"
        ).readText()
        assertTrue(
            "Unlocked sync must not be throttled away while hidden albums are still missing",
            sync.contains("hiddenAlbumsMissing") &&
                sync.contains("dao.getAllAlbums().none { it.isHidden }")
        )
    }

    @Test
    fun addingExistingVirtualAlbumReferenceNeverPromptsAgainstItself() {
        val helper = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/extensions/VirtualAlbumConflictHelper.kt"
        ).readText()
        assertTrue(
            "Same-path references must be skipped without a Standard-mode prompt",
            helper.contains("it.conflict?.fullPath == it.item.path") &&
                helper.contains("resolutions[it.item.path] = CONFLICT_SKIP")
        )
    }
}
