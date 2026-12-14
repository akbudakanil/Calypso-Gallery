package org.fossify.gallery

import org.fossify.gallery.helpers.VaultKeyfilePickerHelper
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VaultKeyfileBiometricHardeningTest : VaultLockPolicyTestBase() {

    @Test
    fun vaultUnlockKeyfilePillAndBiometricButtonShareHeightAndHideOptIn() {
        val layout = locateAppFile("src/main/res/layout/dialog_vault_security.xml").readText()
        val pillBlock = layout
            .substringAfter("android:id=\"@+id/vault_keyfile_factor_pill\"")
            .substringBefore("/>")
        val biometricBlock = layout
            .substringAfter("android:id=\"@+id/vault_biometric_btn\"")
            .substringBefore("/>")
        assertTrue(
            "Keyfile pill and biometric button must start at the same height",
            pillBlock.contains("android:minHeight=\"56dp\"") &&
                biometricBlock.contains("android:layout_height=\"56dp\"")
        )
        assertTrue(
            "Hidden pill must leave no reveal affordance in the layout",
            !layout.contains("vault_keyfile_factor_reveal")
        )

        val helper = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/helpers/VaultKeyfileAuthHelper.kt"
        ).readText()
        assertTrue(
            "Biometric height must track the pill height when a file name grows the pill",
            helper.contains("addOnLayoutChangeListener") &&
                helper.contains("setBiometricButtonHeight(binding.vaultBiometricBtn, height)")
        )
        assertTrue(
            "Opted-in hiding must remove the pill entirely, leaving no affordance behind",
            helper.contains("val showPill = !VaultKeyfileStorage.isFactorHiddenWhenNotSelected(activity)") &&
                !helper.contains("pillExpandedForSession") &&
                !helper.contains("vaultKeyfileFactorReveal")
        )
        assertTrue(
            "A keyfile-protected vault must leave the never-show mode on success",
            helper.contains("if (!removedInChangeMode && activeSelection != null)") &&
                helper.contains("VaultKeyfileStorage.setFactorHiddenWhenNotSelected(activity, false)")
        )
        val settingsKeyfile = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/activities/SettingsActivityVaultKeyfile.kt"
        ).readText()
        assertTrue(
            "Adding a keyfile in Settings must clear the hide preference",
            settingsKeyfile.contains("newSelection != null") &&
                settingsKeyfile.contains(
                    "VaultKeyfileStorage.setFactorHiddenWhenNotSelected(this, false)"
                )
        )

        val storage = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/helpers/vault/VaultKeyfileStorage.kt"
        ).readText()
        assertTrue(
            "Hide-when-not-selected must default to off (pill shown, deniability preserved)",
            storage.contains("PREF_HIDE_KEYFILE_FACTOR_WHEN_NOT_SELECTED") &&
                storage.contains("getBoolean(PREF_HIDE_KEYFILE_FACTOR_WHEN_NOT_SELECTED, false)")
        )
    }

    @Test
    fun vaultHideKeyfileToggleLivesInKeyfileModalNotSettingsList() {
        val settingsLayout = locateAppFile("src/main/res/layout/activity_settings.xml").readText()
        val settingsVault = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/activities/SettingsActivityVault.kt"
        ).readText()
        assertTrue(
            "Main settings list must not carry the hide toggle or its layout",
            !settingsLayout.contains("item_vault_keyfile_hide_factor") &&
                !settingsVault.contains("setupHideVaultKeyfileFactor") &&
                !settingsVault.contains("settings_hide_vault_keyfile_factor")
        )
        val modal = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/dialogs/VaultKeyfileModalDialog.kt"
        ).readText()
        assertTrue(
            "Hide toggle must appear only when showHideOnUnlockOption is enabled (Settings -> Keyfile)",
            modal.split("vault_keyfile_hide_on_unlock").size == 2 &&
                modal.contains("showHideOnUnlockOption: Boolean = false") &&
                modal.contains("if (showHideOnUnlockOption)") &&
                modal.contains("vault_keyfile_hide_note") &&
                modal.contains("VaultKeyfileStorage.setFactorHiddenWhenNotSelected(activity, hideField)") &&
                modal.contains("vault_keyfile_apply") &&
                !modal.contains("CommitRemember(val rememberLocation: Boolean, val hideField: Boolean)")
        )
        val settingsKeyfile = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/activities/SettingsActivityVaultKeyfile.kt"
        ).readText()
        val authHelper = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/helpers/VaultKeyfileAuthHelper.kt"
        ).readText()
        assertTrue(
            "Only Settings -> Keyfile may enable showHideOnUnlockOption; vault creation/password change must not",
            settingsKeyfile.contains("showHideOnUnlockOption = true") &&
                !authHelper.contains("showHideOnUnlockOption = true")
        )
    }

    @Test
    fun postRebootBiometricPolicyWiringAndDirectBootReceiverContractsHold() {
        val manifestText = locateAppFile("src/main/AndroidManifest.xml").readText()
        assertTrue(
            "AndroidManifest.xml must declare directBootAware VaultBootReceiver for " +
                "LOCKED_BOOT_COMPLETED and BOOT_COMPLETED",
            manifestText.contains("android:name=\".receivers.VaultBootReceiver\"") &&
                manifestText.contains("android:directBootAware=\"true\"") &&
                manifestText.contains("android.intent.action.LOCKED_BOOT_COMPLETED") &&
                manifestText.contains("android.intent.action.BOOT_COMPLETED")
        )

        val appText = locateAppFile("src/main/kotlin/org/fossify/gallery/App.kt").readText()
        assertTrue(
            "App.kt must enforce post-reboot boot policy on startup",
            appText.contains("VaultBootGate.enforceBootPolicyIfNeeded(this)")
        )

        val securitySettings = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/activities/SettingsActivityVaultSecurity.kt"
        ).readText()
        val toggleBody = securitySettings
            .substringAfter("internal fun SettingsActivity.setupVaultBiometricRequirePasswordAfterReboot()")
            .substringBefore("private fun SettingsActivity.showBiometricUnavailableDialog()")
        assertTrue(
            "Post-reboot biometric toggle must require vault verification before changing",
            toggleBody.contains("requireVaultPassword(verifyOnly = true)") &&
                toggleBody.contains("VaultBootGate.onRequirePasswordAfterRebootToggled(")
        )
    }

    @Test
    fun keyfileChangeResetsBiometricsAndOffersReenrollment() {
        val keyfileHelper = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/helpers/CryptoManagerKeyfile.kt"
        ).readText()
        val rewrapBody = keyfileHelper
            .substringAfter("internal fun CryptoManager.rewrapVaultHeaderForKeyfileChange(")
            .substringBefore("internal fun CryptoManager.applyCredentialSetupConfig(")
        assertTrue(
            "Keyfile header rewrap must clear biometric bindings after persisting the new header",
            rewrapBody.contains("if (persisted) {") &&
                rewrapBody.contains("clearBiometricKey(context)")
        )

        val settingsKeyfile = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/activities/SettingsActivityVaultKeyfile.kt"
        ).readText()
        val applyBody = settingsKeyfile
            .substringAfter("private fun SettingsActivity.applyKeyfileHeaderRewrap(")
        assertTrue(
            "Keyfile change UI must refresh settings and re-offer biometrics when they were enabled",
            applyBody.contains("val wasBiometricEnabled = config.isVaultBiometricEnabled") &&
                applyBody.contains("setupVaultSettings()") &&
                applyBody.contains("VaultBiometricOfferDialog.showIfNeeded(") &&
                applyBody.contains("hasKeyfile = hasNewKeyfile") &&
                applyBody.contains("onFinished = onFinished")
        )
    }

    @Test
    fun sameKeyfileReplacementGuardRejectsIdenticalMaterial() {
        val material = ByteArray(32) { (it + 7).toByte() }
        val sameCopy = material.copyOf()
        val different = material.copyOf().apply { this[0] = (this[0].toInt() xor 1).toByte() }

        assertTrue(
            "Identical keyfile material must be detected",
            VaultKeyfilePickerHelper.isSameKeyfileMaterial(material, sameCopy)
        )
        assertFalse(
            "Different keyfile material must be allowed",
            VaultKeyfilePickerHelper.isSameKeyfileMaterial(material, different)
        )

        val settingsKeyfile = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/activities/SettingsActivityVaultKeyfile.kt"
        ).readText()
        assertTrue(
            "Settings ReplacePick must pass currentKeyfile to rejectSameMaterialAs",
            settingsKeyfile.contains("rejectSameMaterialAs = currentKeyfile")
        )

        val authHelper = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/helpers/VaultKeyfileAuthHelper.kt"
        ).readText()
        assertTrue(
            "Setup and password-change ReplacePick must pass active/initial selection to rejectSameMaterialAs",
            authHelper.contains("rejectSameMaterialAs = helper.activeSelection") &&
                authHelper.contains("rejectSameMaterialAs = helper.initialSelection")
        )
    }
}
