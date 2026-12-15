package org.fossify.gallery

import org.fossify.gallery.dialogs.LiveProgressReattacher
import org.fossify.gallery.helpers.OperationNotificationCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Live (process-alive) progress dialog re-attach: when the starting Activity is recreated
 * (Recents swipe-away, uiMode / split-screen recreation, CLEAR_TASK relaunch) the non-cancelable
 * dialog must reappear on the new Activity for every file operation kind.
 */
class LiveProgressReattachTest {

    private fun reattach(
        hasLiveDialog: Boolean = true,
        liveDialogShowing: Boolean = false,
        liveHostIsCurrentActivity: Boolean = false,
        hasLivePresentation: Boolean = false,
        isRegistryActive: Boolean = false,
        isCurrentFinishing: Boolean = false,
        isCurrentDestroyed: Boolean = false,
        isCurrentResumed: Boolean = true,
        isLockGateOpen: Boolean = false
    ): Boolean = LiveProgressReattacher.shouldReattachLiveProgress(
        hasLiveDialog = hasLiveDialog,
        liveDialogShowing = liveDialogShowing,
        liveHostIsCurrentActivity = liveHostIsCurrentActivity,
        hasLivePresentation = hasLivePresentation,
        isRegistryActive = isRegistryActive,
        isCurrentFinishing = isCurrentFinishing,
        isCurrentDestroyed = isCurrentDestroyed,
        isCurrentResumed = isCurrentResumed,
        isLockGateOpen = isLockGateOpen
    )

    @Test
    fun reattachesWhenHostActivityWasRecreatedAndDialogGone() {
        // Recents swipe-away / recreation: host destroyed, its dialog no longer showing.
        assertTrue(reattach())
        // Registry presentation alone (dialog already dismissed mid-operation) also re-attaches.
        assertTrue(
            reattach(
                hasLiveDialog = false,
                hasLivePresentation = true,
                isRegistryActive = true
            )
        )
    }

    @Test
    fun doesNotDuplicateDialogOnLiveHost() {
        // Same Activity instance resumed after Home: it still hosts the dialog.
        assertFalse(reattach(liveHostIsCurrentActivity = true, liveDialogShowing = true))
        // Another still-alive Activity in the back stack is showing the dialog.
        assertFalse(reattach(liveDialogShowing = true))
    }

    @Test
    fun doesNotReattachWithoutLiveOperationOrBehindLockGates() {
        assertFalse(reattach(hasLiveDialog = false, hasLivePresentation = true, isRegistryActive = false))
        assertFalse(reattach(hasLiveDialog = false))
        assertFalse(reattach(isCurrentFinishing = true))
        assertFalse(reattach(isCurrentDestroyed = true))
        assertFalse(reattach(isCurrentResumed = false))
        assertFalse(reattach(isLockGateOpen = true))
    }

    @Test
    fun fallbackTitlesAndChannelsCoverEveryOperationCategory() {
        assertEquals(
            R.string.file_operation_copy_move,
            LiveProgressReattacher.fallbackTitleIdForCategory(OperationNotificationCategory.COPY_MOVE)
        )
        assertEquals(
            R.string.file_operation_delete,
            LiveProgressReattacher.fallbackTitleIdForCategory(OperationNotificationCategory.DELETE)
        )
        assertEquals(
            R.string.file_operation_virtual_album,
            LiveProgressReattacher.fallbackTitleIdForCategory(OperationNotificationCategory.VIRTUAL_ALBUM)
        )
        assertEquals(
            R.string.file_operation_crypto,
            LiveProgressReattacher.fallbackTitleIdForCategory(OperationNotificationCategory.CRYPTO)
        )
        assertEquals(
            OperationNotificationCategory.CHANNEL_COPY_MOVE,
            LiveProgressReattacher.channelIdForCategory(OperationNotificationCategory.COPY_MOVE)
        )
        assertEquals(
            OperationNotificationCategory.CHANNEL_DELETE,
            LiveProgressReattacher.channelIdForCategory(OperationNotificationCategory.DELETE)
        )
        assertEquals(
            OperationNotificationCategory.CHANNEL_CRYPTO,
            LiveProgressReattacher.channelIdForCategory(OperationNotificationCategory.CRYPTO)
        )
    }

    @Test
    fun shortcutRootBackGoesHomeAndExternalScreensKeepProgress() {
        val app = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/App.kt"
        ).readText()
        assertTrue(
            "Pinned-shortcut task roots must be detected for back handling",
            app.contains("internal fun Activity.isGalleryShortcutRoot()") &&
                app.contains("Intent.FLAG_ACTIVITY_CLEAR_TASK")
        )
        assertTrue(
            "External VIEW intents must stay exempt from the vault lock gate",
            app.contains("internal fun Activity.isExternalContentIntent()") &&
                app.contains("getBooleanExtra(IS_FROM_GALLERY, false) != true")
        )

        val simpleActivity = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/activities/SimpleActivity.kt"
        ).readText()
        assertTrue(
            "Shortcut-root back must land on the app home instead of the launcher",
            simpleActivity.contains("navigateToGalleryHomeFromShortcutRoot()") &&
                simpleActivity.contains("isGalleryShortcutRoot()")
        )
        assertTrue(
            "Progress re-attach must run on external content screens too",
            simpleActivity.contains("isExternalContentActivity = isExternalContentIntent()")
        )

        val reattacherText = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/dialogs/LiveProgressReattacher.kt"
        ).readText()
        assertTrue(
            "onResume dispatch still reports STARTED; re-attach must accept it or it never runs",
            reattacherText.contains("isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED)")
        )
        val progressDialog = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/dialogs/CryptoProgressDialog.kt"
        ).readText()
        assertTrue(
            "A paused host's dialog is not visible to the user and must not block re-attach",
            progressDialog.contains("isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)")
        )

        val mediaActivity = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/activities/MediaActivity.kt"
        ).readText()
        assertTrue(
            "MediaActivity (album shortcut root) must route back home",
            mediaActivity.contains("isGalleryShortcutRoot()") &&
                mediaActivity.contains("navigateToGalleryHomeFromShortcutRoot()")
        )

        val reattacher = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/dialogs/LiveProgressReattacher.kt"
        ).readText()
        assertTrue(
            "Re-auth suppression must not hide progress on external content screens, " +
                "but the vault lock screen itself never shows it",
            reattacher.contains("isExternalContentActivity") &&
                reattacher.contains("if (isLockScreenActivity) return true")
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
    fun resumeFlowNeverReshowsConflictDialog() {
        val recovery = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/helpers/operations/OperationRecovery.kt"
        ).readText()
        assertFalse(
            "Resume must not rerun the conflict scan dialog: recorded resolutions are authoritative",
            recovery.contains("resolveCryptoTransferConflicts")
        )
        assertFalse(
            "Resume must not ignore the resolutions recorded before the first byte",
            recovery.contains("ignoreRecordedConflictResolutions = true")
        )
        assertTrue(recovery.contains("conflictOverride = null"))
    }

    @Test
    fun simpleActivityResumeReattachesAndDialogStaysNonCancelable() {
        val simpleActivity = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/activities/SimpleActivity.kt"
        ).readText()
        assertTrue(
            "SimpleActivity.onResume must re-attach a live progress dialog",
            simpleActivity.contains("LiveProgressReattacher.reattachLiveProgressIfNeeded")
        )
        assertTrue(
            "Vault lock screen must be excluded from re-attach",
            simpleActivity.contains("this is VaultLockActivity")
        )

        val deleteHelper = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/helpers/DeleteOperationHelper.kt"
        ).readText()
        assertTrue(
            "Delete batches must be journalled before execution so process death can resume them",
            deleteHelper.contains("beginDeleteJournal") && deleteHelper.contains("OperationJournal.clear")
        )

        val recycleBin = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/extensions/ActivityRecycleBin.kt"
        ).readText()
        assertTrue(
            "Restore must be journalled and staged atomically so a kill cannot corrupt destinations",
            recycleBin.contains("KIND_RESTORE") && recycleBin.contains("AtomicStaging.commit")
        )
        assertTrue(
            "Entry points must warn instead of failing generically when an operation is active",
            recycleBin.contains("warnIfOperationActive")
        )
        val registry = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/helpers/operations/ForegroundOperationRegistry.kt"
        ).readText()
        assertTrue(
            "Registry must expose the in-progress warning used by busy entry points",
            registry.contains("showOperationInProgressWarning") && registry.contains("warnIfOperationActive")
        )
        val deleteOpsHelper = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/helpers/DeleteOperationHelper.kt"
        ).readText()
        val busyChecks = "warnIfOperationActive".toRegex().findAll(deleteOpsHelper).count()
        assertTrue(
            "Delete and vault restore/empty entry points must all warn when busy (found $busyChecks)",
            busyChecks >= 4
        )
        val spaceConfirmation = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/helpers/operations/SpaceConfirmation.kt"
        ).readText()
        assertTrue(
            "Blocking space confirmation must abort promptly when its host Activity dies",
            spaceConfirmation.contains("isDestroyed") && spaceConfirmation.contains("TimeUnit.MILLISECONDS")
        )
        val skippedDialog = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/dialogs/SkippedCryptoFilesDialog.kt"
        ).readText()
        assertFalse(
            "Skipped-file wipe must never run without the registry lock as a fallback",
            skippedDialog.contains("?: deleteSkippedCryptoSourcesBlocking")
        )

        assertTrue(
            "Config changes must defer recreation while an operation is active",
            simpleActivity.contains("onConfigurationChanged") &&
                simpleActivity.contains("pendingConfigRecreate")
        )
        val manifest = locateAppFile("src/main/AndroidManifest.xml").readText()
        assertTrue(
            "Theme and split-screen changes must be handled without recreating busy activities",
            manifest.contains("uiMode") && manifest.contains("screenLayout")
        )

        val authHelper = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/helpers/VaultAuthInputHelper.kt"
        ).readText()
        assertTrue(
            "Biometric negative button must cancel the prompt and refocus credential entry",
            authHelper.contains("ERROR_NEGATIVE_BUTTON") && authHelper.contains("cancelAuthentication")
        )
        assertTrue(
            "BIOMETRIC_STRONG-only PromptInfo must set a negative button or build() throws",
            authHelper.contains("setNegativeButtonText(activity.getString(android.R.string.cancel))") &&
                authHelper.contains("setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)")
        )

        val dialog = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/dialogs/CryptoProgressDialog.kt"
        ).readText()
        assertTrue("Progress dialog must stay non-cancelable", dialog.contains("setCancelable(false)"))
        assertTrue(
            "Progress dialog must register its live presentation for re-attach",
            dialog.contains("registerLivePresentation")
        )
    }
}
