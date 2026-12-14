package org.fossify.gallery

import org.fossify.gallery.helpers.VaultLockPolicy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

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
}
