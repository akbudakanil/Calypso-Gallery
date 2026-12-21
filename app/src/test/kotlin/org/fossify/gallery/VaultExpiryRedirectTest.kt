package org.fossify.gallery

import org.fossify.gallery.activities.decryptVaultSearchQueryAfterUnlock
import org.fossify.gallery.activities.encryptVaultSearchQueryForLock
import org.fossify.gallery.extensions.config
import org.fossify.gallery.helpers.CryptoManager
import org.fossify.gallery.helpers.VAULT_HEADER_FILE
import org.fossify.gallery.helpers.VaultLockPolicy
import org.fossify.gallery.helpers.VaultSessionManager
import org.fossify.gallery.helpers.vault.VaultLockAwareSurface
import org.fossify.gallery.helpers.vault.VaultSurfaceLockRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class VaultExpiryRedirectTest : VaultLockPolicyTestBase() {

    @Test
    fun redirectsExpiredOrProcessRestoredVaultSurfaceToHomeOnlyAfterReauthExpires() {
        assertFalse(
            VaultLockPolicy.shouldRedirectExpiredVaultToHome(
                isVaultSurface = false,
                isVaultUnlocked = false,
                requiresVaultReauth = false
            )
        )
        assertFalse(
            VaultLockPolicy.shouldRedirectExpiredVaultToHome(
                isVaultSurface = true,
                isVaultUnlocked = true,
                requiresVaultReauth = false
            )
        )
        assertFalse(
            "Within the 30-minute re-auth window, VaultLockActivity must resume in place instead of redirecting",
            VaultLockPolicy.shouldRedirectExpiredVaultToHome(
                isVaultSurface = true,
                isVaultUnlocked = false,
                requiresVaultReauth = true
            )
        )
        assertTrue(
            "Once 30-min re-auth expires or after process death, vault surfaces must redirect under the curtain",
            VaultLockPolicy.shouldRedirectExpiredVaultToHome(
                isVaultSurface = true,
                isVaultUnlocked = false,
                requiresVaultReauth = false
            )
        )
    }

    @Test
    fun expiredVaultSurfacesStayCurtainedAndRedirectToHomeWithoutInPlacePrompt() {
        val appText = locateAppFile("src/main/kotlin/org/fossify/gallery/App.kt").readText()
        assertTrue(
            "App privacy curtain must stay opaque when an expired vault surface is redirecting home",
            appText.contains("activity.isExpiredVaultHomeRedirectNeeded()")
        )
        assertTrue(
            "App must redirect expired vault surfaces in onActivityStarted before onResume draws",
            appText.substringAfter("override fun onActivityStarted(")
                .substringBefore("override fun onActivityResumed(")
                .contains("maybeRedirectExpiredVaultToHome(activity)")
        )

        val redirectText = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/extensions/VaultHomeRedirect.kt"
        ).readText()
        assertTrue(redirectText.contains("is VaultLockActivity -> true"))
        assertTrue(redirectText.contains("Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK"))
        assertTrue(redirectText.contains("overridePendingTransition(0, 0)"))

        val mainText = locateAppFile("src/main/kotlin/org/fossify/gallery/activities/MainActivity.kt").readText()
        assertTrue(mainText.contains("registerVaultSessionExpiryHook"))
        assertTrue(mainText.contains("binding.directoriesGrid.adapter = null"))
        assertTrue(mainText.contains("override fun isVaultSessionSurface()"))
        assertFalse(mainText.contains("promptVaultUnlock"))

        val mediaText = locateAppFile("src/main/kotlin/org/fossify/gallery/activities/MediaActivity.kt").readText()
        assertTrue(mediaText.contains("override fun isVaultSessionSurface()"))
        assertTrue(mediaText.contains("album_toolbar_title"))
        assertFalse(mediaText.contains("promptVaultUnlock"))

        val pagerText = locateAppFile("src/main/kotlin/org/fossify/gallery/activities/ViewPagerActivity.kt").readText()
        assertTrue(pagerText.contains("override fun isVaultSessionSurface()"))
        assertFalse(pagerText.contains("promptVaultUnlock"))

        val searchText = locateAppFile("src/main/kotlin/org/fossify/gallery/activities/SearchActivity.kt").readText()
        assertTrue(searchText.contains("registerVaultSessionExpiryHook"))
        assertTrue(searchText.contains("binding.searchGrid.adapter = null"))
        assertTrue(searchText.contains("override fun isVaultSessionSurface()"))

        val videoPlayerText = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/activities/VideoPlayerActivity.kt"
        ).readText()
        assertTrue(videoPlayerText.contains("override fun isVaultSessionSurface()"))
        assertTrue(videoPlayerText.contains("handleExpiredVaultInResume()"))

        val videoPlayerVaultText = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/activities/VideoPlayerActivityVault.kt"
        ).readText()
        assertTrue(videoPlayerVaultText.contains("binding.videoSurface.visibility = View.INVISIBLE"))

        val photoVideoText = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/activities/PhotoVideoActivity.kt"
        ).readText()
        assertTrue(photoVideoText.contains("override fun isVaultSessionSurface()"))
        assertTrue(photoVideoText.contains("handleExpiredVaultInResume()"))
    }

    @Test
    fun allVaultSurfacesRegisterImmediateLockTimePixelAndMetadataScrubHooks() {
        val photoFragmentText = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/fragments/PhotoFragment.kt"
        ).readText()
        assertTrue(photoFragmentText.contains("registerVaultPhotoLockHook()"))
        assertTrue(photoFragmentText.contains("unregisterVaultPhotoLockHook()"))
        assertTrue(photoFragmentText.contains("maybeReloadEncryptedPhotoOnResume()"))

        val photoVaultText = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/fragments/PhotoFragmentVault.kt"
        ).readText()
        assertTrue(photoVaultText.contains("bitmap.eraseColor(0)"))
        assertTrue(photoVaultText.contains("binding.subsamplingView.recycle()"))
        assertTrue(photoVaultText.contains("clearIsolatedGifDrawable()"))

        val videoVaultText = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/fragments/VideoFragmentVault.kt"
        ).readText()
        assertTrue(videoVaultText.contains("scrubVideoPreviewBitmapOnVaultLock()"))
        assertTrue(videoVaultText.contains("bitmap.eraseColor(0)"))

        val videoPlayerVaultText = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/activities/VideoPlayerActivityVault.kt"
        ).readText()
        assertTrue(videoPlayerVaultText.contains("binding.videoToolbar.title = \"\""))

        val mainText = locateAppFile("src/main/kotlin/org/fossify/gallery/activities/MainActivity.kt").readText()
        assertTrue(mainText.contains("registerVaultSurfaceLockHook { scrubVaultDirectoriesOnLock() }"))
        assertTrue(mainText.contains("consumeVaultReloadAfterLockOnResume()"))
        assertTrue(mainText.contains("scrubVaultDirectoriesOnDestroy()"))

        val mediaText = locateAppFile("src/main/kotlin/org/fossify/gallery/activities/MediaActivity.kt").readText()
        assertTrue(mediaText.contains("registerVaultSurfaceLockHook { scrubVaultMediaGridOnLock() }"))
        assertTrue(mediaText.contains("consumeVaultReloadAfterLockOnResume()"))
        assertTrue(mediaText.contains("scrubVaultMediaGridOnDestroy()"))

        val pagerText = locateAppFile("src/main/kotlin/org/fossify/gallery/activities/ViewPagerActivity.kt").readText()
        assertTrue(pagerText.contains("registerVaultSurfaceLockHook { scrubVaultPagerOnLock() }"))
        assertTrue(pagerText.contains("maybeReloadVaultPagerOnResume()"))
        assertTrue(pagerText.contains("scrubVaultPagerOnDestroy()"))

        val searchText = locateAppFile("src/main/kotlin/org/fossify/gallery/activities/SearchActivity.kt").readText()
        assertTrue(searchText.contains("registerVaultSurfaceLockHook { scrubVaultSearchOnLock() }"))
        assertTrue(searchText.contains("maybeReloadVaultSearchOnResume()"))
        assertTrue(searchText.contains("scrubVaultSearchOnDestroy()"))

        val photoVideoText = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/activities/PhotoVideoActivity.kt"
        ).readText()
        assertTrue(photoVideoText.contains("registerVaultSurfaceLockHook { scrubVaultSingleViewerOnLock() }"))
        assertTrue(photoVideoText.contains("maybeRestoreVaultSingleViewerTitleOnResume()"))
        assertTrue(photoVideoText.contains("scrubVaultSingleViewerOnDestroy()"))

        val surfaceCleanupText = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/activities/VaultSurfaceLockCleanup.kt"
        ).readText()
        assertTrue(surfaceCleanupText.contains("is MediaAdapter -> adapter.media.clear()"))
        assertTrue(surfaceCleanupText.contains("is DirectoryAdapter -> adapter.dirs.clear()"))
        assertTrue(surfaceCleanupText.contains("GridLayoutManager.DefaultSpanSizeLookup()"))
        assertTrue(surfaceCleanupText.contains("decoration.items = ArrayList()"))
        assertTrue(surfaceCleanupText.contains("fragment.arguments?.remove(MEDIUM)"))

        val viewerHandlersText = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/activities/VaultViewerLockHandlers.kt"
        ).readText()
        assertTrue(viewerHandlersText.contains("fun MyPagerAdapter.scrubForVaultLock()"))
        assertTrue(viewerHandlersText.contains("media.clear()"))

        val frameMonitorText = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/fragments/VideoFragmentFrameMonitor.kt"
        ).readText()
        assertTrue(
            frameMonitorText.substringAfter("stopAllRenderWatchdogs()")
                .contains("mFrameStallState.reset()")
        )

        val asyncTaskText = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/asynctasks/GetMediaAsynctask.kt"
        ).readText()
        assertTrue(asyncTaskText.contains("mCachedMediaSnapshot = emptyList()"))
    }

    @Test
    fun vaultSearchQueryIsEncryptedBeforeKeyWipeAndUnreadableWhileLocked() {
        val vaultDir = File(tempRoot, "SecretsSearch").apply { mkdirs() }
        File(vaultDir, VAULT_HEADER_FILE).writeBytes("FGVLT".toByteArray(Charsets.US_ASCII) + ByteArray(32))
        testContext.config.vaultRootPath = vaultDir.absolutePath
        testContext.config.temporarilyShowHidden = true
        CryptoManager.cachedVaultRoot = vaultDir

        val vmk = ByteArray(32) { 29 }
        val kek = ByteArray(32) { 31 }
        CryptoManager.installSessionForTesting(vmk, kek)

        var scrubbed = false
        var encryptedBlob: String? = null
        val surface = object : VaultLockAwareSurface {
            override fun onVaultLockedScrub() {
                if (scrubbed) return
                scrubbed = true
                encryptedBlob = encryptVaultSearchQueryForLock(testContext, "secret passport scan")
            }
        }
        VaultSurfaceLockRegistry.register(surface)
        try {
            VaultSessionManager.onAppBackgrounded(testContext)

            assertFalse(CryptoManager.isVaultUnlocked)
            assertTrue(encryptedBlob != null && encryptedBlob!!.startsWith("FVSTR:"))
            assertFalse(encryptedBlob!!.contains("passport"))
            assertNull(decryptVaultSearchQueryAfterUnlock(encryptedBlob))
            assertNull(decryptVaultSearchQueryAfterUnlock("plaintext_query"))

            CryptoManager.installSessionForTesting(vmk, kek)
            assertEquals("secret passport scan", decryptVaultSearchQueryAfterUnlock(encryptedBlob))
        } finally {
            VaultSurfaceLockRegistry.unregister(surface)
        }
    }

    @Test
    fun backgroundAndScreenOffScrubRegisteredSurfacesWhilePreservingRandomOrderUntilExpiry() {
        val vaultDir = File(tempRoot, "SecretsScrub").apply { mkdirs() }
        File(vaultDir, VAULT_HEADER_FILE).writeBytes("FGVLT".toByteArray(Charsets.US_ASCII) + ByteArray(32))
        testContext.config.vaultRootPath = vaultDir.absolutePath
        testContext.config.temporarilyShowHidden = true
        CryptoManager.cachedVaultRoot = vaultDir

        val vmk = ByteArray(32) { 37 }
        CryptoManager.installSessionForTesting(vmk)
        val file1 = File(vaultDir, "a1.bin").absolutePath
        val file2 = File(vaultDir, "b2.bin").absolutePath
        org.fossify.gallery.helpers.RandomOrderManager.setMediaOrder(vaultDir.absolutePath, listOf(file2, file1))

        var scrubCalls = 0
        val surface = object : VaultLockAwareSurface {
            override fun onVaultLockedScrub() {
                scrubCalls++
            }
        }
        VaultSurfaceLockRegistry.register(surface)
        try {
            VaultSessionManager.onAppBackgrounded(testContext)
            assertFalse(CryptoManager.isVaultUnlocked)
            assertTrue(scrubCalls >= 1)

            // Within the 30-min window, vault random order stays intact for seamless resume after re-auth.
            val items = arrayListOf<org.fossify.gallery.models.ThumbnailItem>(
                org.fossify.gallery.models.Medium(
                    null, "a1", file1, vaultDir.absolutePath, 1L, 1L, 1L, 1, 0, false, 0L, 0L
                ),
                org.fossify.gallery.models.Medium(
                    null, "b2", file2, vaultDir.absolutePath, 1L, 1L, 1L, 1, 0, false, 0L, 0L
                ),
            )
            assertTrue(
                org.fossify.gallery.helpers.RandomOrderManager.applyStoredMediaOrderToThumbnailItems(
                    items,
                    vaultDir.absolutePath
                )
            )

            // Full 30-min expiry clears vault random orders too.
            VaultSessionManager.lockNow(testContext)
            assertFalse(
                org.fossify.gallery.helpers.RandomOrderManager.applyStoredMediaOrderToThumbnailItems(
                    items,
                    vaultDir.absolutePath
                )
            )
        } finally {
            VaultSurfaceLockRegistry.unregister(surface)
            org.fossify.gallery.helpers.RandomOrderManager.resetForTests()
        }
    }
}
