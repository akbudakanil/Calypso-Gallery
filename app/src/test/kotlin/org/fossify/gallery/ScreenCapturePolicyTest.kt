package org.fossify.gallery

import org.fossify.gallery.extensions.config
import org.fossify.gallery.helpers.CryptoManager
import org.fossify.gallery.helpers.ScreenCapturePolicy
import org.fossify.gallery.helpers.ScreenCaptureState
import org.fossify.gallery.helpers.ScreenCaptureSurface
import org.fossify.gallery.helpers.VaultSessionManager
import org.fossify.gallery.helpers.globalBlockScreenshots
import org.fossify.gallery.helpers.globalBlockScreenshotsMigrated
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests for ADR 0015 (Screen-Capture Protection Policy) and ADR 0016 (Asymmetric Re-Auth)
 * covering the pure policy formula, one-time upgrade migration, and Activity/dialog contracts.
 */
class ScreenCapturePolicyTest : VaultLockPolicyTestBase() {

    @Test
    fun purePolicyMatchesFormulaAcrossFullTruthTable() {
        val bools = listOf(false, true)
        val cases = ScreenCaptureSurface.entries.flatMap { surface ->
            bools.flatMap { global ->
                bools.flatMap { unlocked ->
                    bools.map { vaultPref ->
                        ScreenCaptureState(surface, global, unlocked, vaultPref)
                    }
                }
            }
        }
        assertEquals(16, cases.size)
        for (state in cases) {
            val expected = state.surface == ScreenCaptureSurface.CREDENTIAL ||
                state.globalBlockScreenshots ||
                (state.isVaultUnlocked && state.blockVaultScreenshots)
            assertEquals("Mismatch for $state", expected, ScreenCapturePolicy.shouldProtect(state))
        }
    }

    @Test
    fun pendingReauthAndAppPasswordDoNotAffectOrdinaryProtectionAfterMigration() {
        val cfg = testContext.config
        cfg.globalBlockScreenshotsMigrated = true
        cfg.globalBlockScreenshots = false
        cfg.blockVaultScreenshots = true
        cfg.isAppPasswordProtectionOn = true

        // Simulate 30-minute resume window while vault keys are wiped from RAM.
        CryptoManager.clearKeys(testContext)
        cfg.temporarilyShowHidden = true
        VaultSessionManager.onAppBackgrounded(testContext)
        assertFalse("Vault keys must be wiped", CryptoManager.isVaultUnlocked)

        assertFalse(
            "Ordinary windows must not be protected by pending reauth or app-password state alone",
            ScreenCapturePolicy.shouldProtect(testContext, ScreenCaptureSurface.ORDINARY)
        )
        assertTrue(
            "Credential surfaces must remain protected even when global and vault prefs are off",
            ScreenCapturePolicy.shouldProtect(testContext, ScreenCaptureSurface.CREDENTIAL)
        )

        // Unlock vault in RAM -> ordinary windows are now protected when blockVaultScreenshots is on.
        CryptoManager.installSessionForTesting(ByteArray(32) { 7 })
        assertTrue(
            "Ordinary windows must be protected while vault is unlocked and blockVaultScreenshots is on",
            ScreenCapturePolicy.shouldProtect(testContext, ScreenCaptureSurface.ORDINARY)
        )
        cfg.blockVaultScreenshots = false
        assertFalse(
            "Ordinary windows must not be protected when both global and vault prefs are off",
            ScreenCapturePolicy.shouldProtect(testContext, ScreenCaptureSurface.ORDINARY)
        )
    }

    @Test
    fun oneTimeMigrationPreservesAppPasswordUsersWithoutOverwritingLaterChanges() {
        val cfg = testContext.config
        cfg.isAppPasswordProtectionOn = true
        assertFalse(cfg.globalBlockScreenshotsMigrated)

        ScreenCapturePolicy.ensureGlobalMigration(cfg)
        assertTrue(cfg.globalBlockScreenshotsMigrated)
        assertTrue(
            "Upgraded profile with app password on must start with global protection on",
            cfg.globalBlockScreenshots
        )

        // User turns global protection off later: migration must never re-impose it.
        cfg.globalBlockScreenshots = false
        ScreenCapturePolicy.ensureGlobalMigration(cfg)
        assertFalse(
            "Migration must not overwrite a user's subsequent change",
            cfg.globalBlockScreenshots
        )
    }

    @Test
    fun freshInstallDefaultsGlobalProtectionOff() {
        val cfg = testContext.config
        cfg.isAppPasswordProtectionOn = false

        ScreenCapturePolicy.ensureGlobalMigration(cfg)
        assertTrue(cfg.globalBlockScreenshotsMigrated)
        assertFalse("New install must default global protection off", cfg.globalBlockScreenshots)
    }

    @Test
    fun credentialSurfacesAndSettingsFollowAdr0015AndAdr0016() {
        val credentialFiles = listOf(
            "src/main/kotlin/org/fossify/gallery/activities/VaultLockActivity.kt",
            "src/main/kotlin/org/fossify/gallery/activities/AppUnlockActivity.kt",
            "src/main/kotlin/org/fossify/gallery/dialogs/VaultSecurityDialog.kt",
            "src/main/kotlin/org/fossify/gallery/dialogs/AppSecurityDialog.kt",
        )
        for (path in credentialFiles) {
            val text = locateAppFile(path).readText()
            assertTrue(
                "$path must classify itself as ScreenCaptureSurface.CREDENTIAL",
                text.contains("applyScreenCapturePolicy(ScreenCaptureSurface.CREDENTIAL)")
            )
        }

        val simpleActivity = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/activities/SimpleActivity.kt"
        ).readText()
        val onResumeBody = simpleActivity.substringAfter("override fun onResume()")
            .substringBefore("override fun onStop()")
        assertTrue(onResumeBody.contains("applyScreenCapturePolicy()"))
        assertFalse(
            "SimpleActivity.onResume must not read isReauthPending for capture protection",
            onResumeBody.contains("isReauthPending")
        )

        val recovery = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/helpers/operations/OperationRecovery.kt"
        ).readText()
        assertEquals(
            "Both interrupted-operation dialogs in OperationRecovery must apply ScreenCapturePolicy",
            2,
            Regex("""alertDialog\.applyScreenCapturePolicy\(\)""").findAll(recovery).count()
        )

        val vaultSecurity = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/activities/SettingsActivityVaultSecurity.kt"
        ).readText()
        val globalToggle = vaultSecurity
            .substringAfter("internal fun SettingsActivity.setupGlobalBlockScreenshots()")
            .substringBefore("internal fun SettingsActivity.setupExcludedItemPasswordProtection()")
        val disableBranch = globalToggle
            .substringAfter("if (config.globalBlockScreenshots)")
            .substringBefore("} else {")
        val enableBranch = globalToggle.substringAfter("} else {")
        assertTrue(
            "Disabling global screenshot protection must require device-owner auth (ADR 0015 / 0016)",
            disableBranch.contains("requireDeviceOwner") &&
                disableBranch.contains("config.globalBlockScreenshots = false")
        )
        assertTrue(
            "Enabling global screenshot protection must apply immediately without auth (ADR 0016)",
            !enableBranch.contains("requireDeviceOwner") &&
                enableBranch.contains("config.globalBlockScreenshots = true")
        )
        assertTrue(
            "Global toggle must hide vault screenshot row when enabled and refresh foreground window",
            globalToggle.contains("settingsBlockVaultScreenshotsHolder.beVisibleIf(") &&
                globalToggle.contains("applyScreenCapturePolicy()")
        )

        val vaultSettings = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/activities/SettingsActivityVault.kt"
        ).readText()
        val blockVaultBody = vaultSettings
            .substringAfter("private fun SettingsActivity.setupBlockVaultScreenshots()")
            .substringBefore("private fun SettingsActivity.setupHideVaultKeyPresses()")
        assertEquals(
            "Changing blockVaultScreenshots must refresh foreground window immediately in both branches",
            2,
            Regex("""applyScreenCapturePolicy\(\)""").findAll(blockVaultBody).count()
        )
    }
}
