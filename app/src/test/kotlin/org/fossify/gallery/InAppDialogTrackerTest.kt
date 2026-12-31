package org.fossify.gallery

import android.app.Activity
import org.fossify.gallery.helpers.AppRecentsLockController
import org.fossify.gallery.helpers.CryptoManager
import org.fossify.gallery.helpers.InAppDialogTracker
import org.fossify.gallery.helpers.VaultSessionManager
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class InAppDialogTrackerTest : VaultLockPolicyTestBase() {

    @Before
    fun resetTracker() {
        InAppDialogTracker.clearForTesting()
    }

    @After
    fun cleanTracker() {
        InAppDialogTracker.clearForTesting()
    }

    @Test
    fun tokenTrackingIsIdempotentAndSafeAcrossOverlappingWindows() {
        var notifications = 0
        InAppDialogTracker.onWindowTracked = { notifications++ }

        val first = Any()
        val second = Any()

        assertFalse(InAppDialogTracker.hasActiveWindow())
        InAppDialogTracker.track(first)
        InAppDialogTracker.track(first)
        assertTrue(InAppDialogTracker.hasActiveWindow())
        assertEquals(1, InAppDialogTracker.activeCount())
        assertEquals(1, notifications)

        InAppDialogTracker.track(second)
        assertEquals(2, InAppDialogTracker.activeCount())
        assertEquals(2, notifications)

        InAppDialogTracker.untrack(first)
        assertTrue(InAppDialogTracker.hasActiveWindow())
        assertEquals(1, InAppDialogTracker.activeCount())

        // Duplicate untrack must never underflow or throw.
        InAppDialogTracker.untrack(first)
        assertEquals(1, InAppDialogTracker.activeCount())

        InAppDialogTracker.untrack(second)
        assertFalse(InAppDialogTracker.hasActiveWindow())
        assertEquals(0, InAppDialogTracker.activeCount())
    }

    @Test
    fun api37FocusCheckAllowsLockWhenTopResumedStaysSetButBlocksOnDialogOrFocus() {
        val controller = AppRecentsLockController()
        val activity = Activity()
        CryptoManager.installSessionForTesting(ByteArray(32) { 1 })

        controller.onActivityTopResumed(activity)
        controller.onActivityWindowFocusChanged(activity, false)

        // Legacy Android 13/15 path keeps checking topResumedActivities.
        assertTrue(controller.shouldSkipPendingLock(requireNoTopResumed = true))
        // Android 17 live-Recents path checks focusedActivities + InAppDialogTracker.
        assertFalse(controller.shouldSkipPendingLock(requireNoTopResumed = false))

        // Active in-app dialog/popup blocks the API 37 focus-based lock.
        val dialogToken = Any()
        InAppDialogTracker.track(dialogToken)
        assertTrue(controller.shouldSkipPendingLock(requireNoTopResumed = false))
        InAppDialogTracker.untrack(dialogToken)
        assertFalse(controller.shouldSkipPendingLock(requireNoTopResumed = false))

        // Regaining window focus blocks the API 37 lock again.
        controller.onActivityWindowFocusChanged(activity, true)
        assertTrue(controller.shouldSkipPendingLock(requireNoTopResumed = false))

        // Losing focus while SAF picker is active still blocks the lock.
        controller.onActivityWindowFocusChanged(activity, false)
        VaultSessionManager.beginExternalSafPicker()
        try {
            assertTrue(controller.shouldSkipPendingLock(requireNoTopResumed = false))
        } finally {
            VaultSessionManager.endExternalSafPicker()
        }

        // Clearing vault keys skips pending lock.
        CryptoManager.clearKeys(testContext)
        assertTrue(controller.shouldSkipPendingLock(requireNoTopResumed = false))
    }

    @Test
    fun onlyTrackedDialogExtensionsCallsRawCommonsSetupDialogStuff() {
        val mainDir = locateAppFile("src/main/kotlin/org/fossify/gallery")
        val offenders = mainDir.walkTopDown()
            .filter { it.isFile && it.extension == "kt" && it.name != "TrackedDialogExtensions.kt" }
            .filter { file ->
                file.readLines().any { line ->
                    val trimmed = line.trim()
                    !trimmed.startsWith("//") && !trimmed.startsWith("*") &&
                        Regex("""\bsetupDialogStuff\(""").containsMatchIn(trimmed)
                }
            }
            .map { it.name }
            .toList()
        assertTrue(
            "App code must use setupTrackedDialogStuff() instead of raw setupDialogStuff(): $offenders",
            offenders.isEmpty(),
        )
    }

    @Test
    fun vaultReachableFilesAvoidUntrackedCommonsDialogsAndHookFloatingWindows() {
        val vaultReachableFiles = listOf(
            "src/main/kotlin/org/fossify/gallery/activities/MainActivity.kt",
            "src/main/kotlin/org/fossify/gallery/activities/MediaActivity.kt",
            "src/main/kotlin/org/fossify/gallery/activities/ViewPagerActivity.kt",
            "src/main/kotlin/org/fossify/gallery/activities/PhotoVideoActivity.kt",
            "src/main/kotlin/org/fossify/gallery/activities/SearchActivity.kt",
            "src/main/kotlin/org/fossify/gallery/activities/VideoPlayerActivity.kt",
            "src/main/kotlin/org/fossify/gallery/adapters/DirectoryAdapter.kt",
            "src/main/kotlin/org/fossify/gallery/adapters/MediaAdapter.kt",
            "src/main/kotlin/org/fossify/gallery/dialogs/PickDirectoryDialog.kt",
            "src/main/kotlin/org/fossify/gallery/dialogs/SaveAsDialog.kt",
            "src/main/kotlin/org/fossify/gallery/dialogs/ResizeWithPathDialog.kt",
            "src/main/kotlin/org/fossify/gallery/dialogs/ExportFavoritesDialog.kt",
            "src/main/kotlin/org/fossify/gallery/dialogs/ChangeFileThumbnailStyleDialog.kt",
            "src/main/kotlin/org/fossify/gallery/dialogs/SlideshowDialog.kt",
            "src/main/kotlin/org/fossify/gallery/extensions/Activity.kt",
            "src/main/kotlin/org/fossify/gallery/extensions/ActivityRecycleBin.kt",
            "src/main/kotlin/org/fossify/gallery/extensions/ActivityVaultDecrypt.kt",
        )
        val forbiddenRegex = Regex(
            """\b(FilePickerDialog|ConfirmationDialog|RadioGroupDialog|FolderLockingNoticeDialog|""" +
                """CreateNewFolderDialog|RenameItemDialog|RenameItemsDialog|PropertiesDialog)\(""",
        )
        for (relPath in vaultReachableFiles) {
            val content = locateAppFile(relPath).readText()
            assertFalse(
                "$relPath must not call untracked Commons dialog",
                forbiddenRegex.containsMatchIn(content),
            )
        }

        assertTrue(
            locateAppFile("src/main/kotlin/org/fossify/gallery/extensions/ActivityTransferConflicts.kt")
                .readText().contains("conflictDialog.view.root.trackAsInAppWindow()"),
        )
        assertTrue(
            locateAppFile("src/main/kotlin/org/fossify/gallery/extensions/VirtualAlbumConflictHelper.kt")
                .readText().contains("conflictDialog.view.root.trackAsInAppWindow()"),
        )
        assertTrue(
            locateAppFile("src/main/kotlin/org/fossify/gallery/adapters/MediaAdapter.kt")
                .readText().contains("renameDialog.dialog?.trackAsInAppWindow()"),
        )
        assertTrue(
            locateAppFile("src/main/kotlin/org/fossify/gallery/helpers/CalypsoOverflowMenuPopup.kt")
                .readText().contains("cardContainer.trackAsInAppWindow()"),
        )
        assertTrue(
            locateAppFile("src/main/kotlin/org/fossify/gallery/fragments/PlaybackSpeedFragment.kt")
                .readText().contains("binding.root.trackAsInAppWindow()"),
        )
        assertTrue(
            locateAppFile("src/main/kotlin/org/fossify/gallery/helpers/ScreenCapturePolicy.kt")
                .readText().contains("trackAsInAppWindow()"),
        )
        assertTrue(
            locateAppFile("src/main/kotlin/org/fossify/gallery/activities/SimpleActivity.kt")
                .readText().contains("InAppDialogTracker.track(sdk30DeleteDialogToken)"),
        )
    }
}
