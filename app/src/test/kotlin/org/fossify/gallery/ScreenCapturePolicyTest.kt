package org.fossify.gallery

import android.os.Build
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
                    bools.flatMap { vaultPref ->
                        bools.flatMap { vaultSurface ->
                            bools.map { supportsRecents ->
                                ScreenCaptureState(
                                    surface = surface,
                                    globalBlockScreenshots = global,
                                    isVaultUnlocked = unlocked,
                                    blockVaultScreenshots = vaultPref,
                                    isVaultSurface = vaultSurface,
                                    supportsRecentsScreenshotControl = supportsRecents,
                                )
                            }
                        }
                    }
                }
            }
        }
        assertEquals(64, cases.size)
        for (state in cases) {
            val effectiveVaultBlock = !state.supportsRecentsScreenshotControl || state.blockVaultScreenshots
            val expectedCapture = state.surface == ScreenCaptureSurface.CREDENTIAL ||
                state.globalBlockScreenshots ||
                (state.isVaultUnlocked && effectiveVaultBlock)
            val expectedHarden = expectedCapture || state.isVaultUnlocked || state.isVaultSurface
            val protection = ScreenCapturePolicy.evaluate(state)
            assertEquals("Capture mismatch for $state", expectedCapture, ScreenCapturePolicy.shouldProtect(state))
            assertEquals("Harden mismatch for $state", expectedHarden, ScreenCapturePolicy.shouldHardenWindow(state))
            assertEquals("Evaluate capture mismatch for $state", expectedCapture, protection.blockCapture)
            assertEquals("Evaluate harden mismatch for $state", expectedHarden, protection.hardenWindow)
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
            "Ordinary plain windows must not be capture-blocked by pending reauth or app-password state alone",
            ScreenCapturePolicy.shouldProtect(testContext, ScreenCaptureSurface.ORDINARY, Build.VERSION_CODES.TIRAMISU)
        )
        val plainPending = ScreenCapturePolicy.evaluate(
            context = testContext,
            surface = ScreenCaptureSurface.ORDINARY,
            isVaultSurface = false,
            sdkInt = Build.VERSION_CODES.TIRAMISU,
        )
        assertFalse("Plain Settings/gallery must not be hardened during pending reauth", plainPending.hardenWindow)

        val vaultSurfacePending = ScreenCapturePolicy.evaluate(
            context = testContext,
            surface = ScreenCaptureSurface.ORDINARY,
            isVaultSurface = true,
            sdkInt = Build.VERSION_CODES.TIRAMISU,
        )
        assertFalse("Vault surface stays unblocked for FLAG_SECURE when locked", vaultSurfacePending.blockCapture)
        assertTrue(
            "Vault surfaces must keep Recents/overlay/autofill hardening even when locked",
            vaultSurfacePending.hardenWindow
        )

        assertTrue(
            "Credential surfaces must remain protected even when global and vault prefs are off",
            ScreenCapturePolicy.shouldProtect(
                testContext,
                ScreenCaptureSurface.CREDENTIAL,
                Build.VERSION_CODES.TIRAMISU
            )
        )

        // Unlock vault in RAM -> ordinary windows are protected when blockVaultScreenshots is on.
        CryptoManager.installSessionForTesting(ByteArray(32) { 7 })
        assertTrue(
            "Ordinary windows must be protected while vault is unlocked and blockVaultScreenshots is on",
            ScreenCapturePolicy.shouldProtect(
                testContext,
                ScreenCaptureSurface.ORDINARY,
                Build.VERSION_CODES.TIRAMISU
            )
        )

        // API 33+: turning off blockVaultScreenshots lifts FLAG_SECURE but keeps Recents & window hardening ON.
        cfg.blockVaultScreenshots = false
        val api33Unlocked = ScreenCapturePolicy.evaluate(
            context = testContext,
            surface = ScreenCaptureSurface.ORDINARY,
            isVaultSurface = true,
            sdkInt = Build.VERSION_CODES.TIRAMISU,
        )
        assertFalse("API 33+ allows screenshots when blockVaultScreenshots is off", api33Unlocked.blockCapture)
        assertTrue(
            "API 33+ must keep Recents/overlay/autofill hardening ON while vault is unlocked",
            api33Unlocked.hardenWindow
        )

        // API 32 and below: FLAG_SECURE stays mandatory in unlocked vault even if pref is false.
        val api32Unlocked = ScreenCapturePolicy.evaluate(
            context = testContext,
            surface = ScreenCaptureSurface.ORDINARY,
            isVaultSurface = true,
            sdkInt = Build.VERSION_CODES.S_V2,
        )
        assertTrue("API 32 and below must force FLAG_SECURE while vault is unlocked", api32Unlocked.blockCapture)
        assertTrue("API 32 and below must keep window hardening ON while vault is unlocked", api32Unlocked.hardenWindow)
        assertFalse(ScreenCapturePolicy.canAllowVaultScreenshots(Build.VERSION_CODES.S_V2))
        assertTrue(ScreenCapturePolicy.canAllowVaultScreenshots(Build.VERSION_CODES.TIRAMISU))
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
            "Global toggle must hide vault screenshot row when enabled or below API 33 and refresh foreground window",
            globalToggle.contains("settingsBlockVaultScreenshotsHolder.beVisibleIf(") &&
                globalToggle.contains("ScreenCapturePolicy.canAllowVaultScreenshots()") &&
                globalToggle.contains("applyScreenCapturePolicy()")
        )

        val vaultSettings = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/activities/SettingsActivityVault.kt"
        ).readText()
        assertTrue(
            "Vault settings must gate the vault screenshot toggle on API 33+ Recents control",
            vaultSettings.contains("ScreenCapturePolicy.canAllowVaultScreenshots()")
        )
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
