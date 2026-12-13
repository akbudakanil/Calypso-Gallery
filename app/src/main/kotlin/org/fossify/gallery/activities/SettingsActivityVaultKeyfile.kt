package org.fossify.gallery.activities

import android.view.View
import org.fossify.commons.extensions.beVisibleIf
import org.fossify.commons.extensions.isExternalStorageManager
import org.fossify.commons.extensions.toast
import org.fossify.commons.helpers.PROTECTION_PIN
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.commons.helpers.isRPlus
import org.fossify.gallery.R
import org.fossify.gallery.dialogs.VaultBiometricOfferDialog
import org.fossify.gallery.dialogs.VaultKeyfileModalDialog
import org.fossify.gallery.dialogs.VaultNoticeDialog
import org.fossify.gallery.dialogs.VaultSecurityDialog
import org.fossify.gallery.extensions.config
import org.fossify.gallery.helpers.CryptoManager
import org.fossify.gallery.helpers.PROTECTION_PASSWORD
import org.fossify.gallery.helpers.VaultCredentialPolicy
import org.fossify.gallery.helpers.VaultKeyfilePickerHelper
import org.fossify.gallery.helpers.VaultKeyfilePickerHelper.KeyfileSelection
import org.fossify.gallery.helpers.VaultSessionManager
import org.fossify.gallery.helpers.getVaultProtectionType
import org.fossify.gallery.helpers.rewrapVaultHeaderForKeyfileChange
import org.fossify.gallery.helpers.vault.VaultKeyfileStorage

/**
 * Settings -> Encrypted Vault -> Keyfile management (`O6-A`, `4a`-`4d`).
 *
 * The row title remains static to preserve plausible deniability (`O3-B`).
 * All modifications require manual credential verification (`allowBiometrics = false`) first.
 */
internal fun SettingsActivity.setupVaultKeyfile() {
    val holder = binding.settingsVaultManagementCard.findViewById<View>(R.id.settings_vault_keyfile_holder)
        ?: return
    val vaultExists = doesVaultExist()
    val hasStoragePermission = !(isRPlus() && !isExternalStorageManager())
    holder.beVisibleIf(hasStoragePermission && vaultExists)

    holder.setOnClickListener {
        if (!doesVaultExist()) return@setOnClickListener
        val currentType = CryptoManager.getVaultProtectionType(this)
            ?: if (config.hiddenProtectionType == PROTECTION_PASSWORD) PROTECTION_PASSWORD else PROTECTION_PIN

        var verifiedSecret: CharArray? = null
        var verifiedKeyfile: KeyfileSelection? = null
        fun cleanupAuth() {
            verifiedSecret?.fill('\u0000')
            verifiedSecret = null
            verifiedKeyfile?.wipe()
            verifiedKeyfile = null
            VaultSessionManager.lockVaultIfOutsideSession(this)
        }

        VaultSecurityDialog(
            activity = this,
            requiredHash = config.hiddenPasswordHash,
            showTabIndex = currentType,
            minimalist = false,
            allowBiometrics = false,
            verifyOnly = false,
            onAuthCompleted = { secret, keyfile, _, _ ->
                verifiedSecret = secret?.copyOf()
                verifiedKeyfile = keyfile?.copy()
            }
        ) { _, _, success ->
            val secret = verifiedSecret
            if (!success || secret == null) {
                cleanupAuth()
                return@VaultSecurityDialog
            }
            val currentKeyfile = verifiedKeyfile
            if (currentKeyfile == null) {
                openSettingsAddKeyfileModal(secret, ::cleanupAuth)
            } else {
                openSettingsManageKeyfileModal(secret, currentKeyfile, ::cleanupAuth)
            }
        }
    }
}

private fun SettingsActivity.openSettingsAddKeyfileModal(
    verifiedSecret: CharArray,
    onDone: () -> Unit
) {
    VaultKeyfileModalDialog.showCreationSelectModal(
        activity = this,
        titleRes = R.string.vault_keyfile_add_title,
    ) { action ->
        when (action) {
            is VaultKeyfileModalDialog.CreationSelectAction.CreateKeyx -> {
                VaultKeyfilePickerHelper.launchCreateKeyxFlow(
                    activity = this,
                    onSelected = { picked ->
                        applyKeyfileHeaderRewrap(
                            verifiedSecret = verifiedSecret,
                            newSelection = picked,
                            // Creation-select offers no remember toggle (no keyfile
                            // exists yet); it can be enabled later in the manage modal.
                            // This is a new keyfile, so any previously remembered
                            // location (for a since-removed/replaced file) is forgotten.
                            remember = false,
                            forgetExistingUri = true,
                            onFinished = onDone
                        )
                    },
                    // Abandoning the create/selection flow returns to this modal
                    // (still authenticated) instead of leaving to Settings.
                    onCancelled = { openSettingsAddKeyfileModal(verifiedSecret, onDone) }
                )
            }
            is VaultKeyfileModalDialog.CreationSelectAction.PickExisting -> {
                VaultKeyfilePickerHelper.launchPickExistingFlow(
                    activity = this,
                    onSelected = { picked ->
                        applyKeyfileHeaderRewrap(
                            verifiedSecret = verifiedSecret,
                            newSelection = picked,
                            remember = false,
                            forgetExistingUri = true,
                            onFinished = onDone
                        )
                    },
                    onCancelled = { openSettingsAddKeyfileModal(verifiedSecret, onDone) }
                )
            }
            VaultKeyfileModalDialog.CreationSelectAction.Dismiss -> onDone()
        }
    }
}

private fun SettingsActivity.openSettingsManageKeyfileModal(
    verifiedSecret: CharArray,
    currentKeyfile: KeyfileSelection,
    onDone: () -> Unit,
    initialRemembered: Boolean? = null
) {
    // Reopening after an abandoned confirmation/selection flow restores the
    // pending remember-location toggle the user had set when they left.
    val wasRemembered = initialRemembered ?: (VaultKeyfileStorage.getRememberedUri(this) != null)
    VaultKeyfileModalDialog.showSettingsManageModal(
        activity = this,
        currentPath = currentKeyfile.displayName,
        isCurrentlyRemembered = wasRemembered
    ) { action ->
        when (action) {
            is VaultKeyfileModalDialog.SettingsManageAction.CommitRemember -> {
                if (action.rememberLocation) {
                    currentKeyfile.uri?.let { VaultKeyfileStorage.persistRememberedUri(this, it) }
                    toast(R.string.vault_keyfile_updated_success)
                } else {
                    VaultKeyfileStorage.forgetRememberedUri(this)
                    toast(R.string.vault_keyfile_forget_location_done)
                }
                onDone()
            }
            // A replacement is a brand-new keyfile: remember-location always resets to
            // off for it (created .keyx or picked file alike), whatever the checkbox
            // state for the current file was. The checkbox only applies when the user
            // keeps the current file via CommitRemember above.
            is VaultKeyfileModalDialog.SettingsManageAction.ReplaceCreate -> {
                VaultKeyfileModalDialog.showDataLossWarningConfirm(
                    activity = this,
                    onContinue = {
                        VaultKeyfilePickerHelper.launchCreateKeyxFlow(
                            activity = this,
                            onSelected = { picked ->
                                applyKeyfileHeaderRewrap(
                                    verifiedSecret = verifiedSecret,
                                    newSelection = picked,
                                    remember = false,
                                    forgetExistingUri = true,
                                    onFinished = onDone
                                )
                            },
                            // Leaving the create/selection flow (picker back/cancel,
                            // write failure) returns here, still authenticated.
                            onCancelled = {
                                openSettingsManageKeyfileModal(
                                    verifiedSecret, currentKeyfile, onDone, action.rememberLocation
                                )
                            }
                        )
                    },
                    // Cancelling the confirmation returns to this management
                    // modal instead of exiting to Settings (no re-auth needed).
                    onCancel = {
                        openSettingsManageKeyfileModal(
                            verifiedSecret, currentKeyfile, onDone, action.rememberLocation
                        )
                    }
                )
            }
            is VaultKeyfileModalDialog.SettingsManageAction.ReplacePick -> {
                VaultKeyfileModalDialog.showDataLossWarningConfirm(
                    activity = this,
                    onContinue = {
                        VaultKeyfilePickerHelper.launchPickExistingFlow(
                            activity = this,
                            onSelected = { picked ->
                                applyKeyfileHeaderRewrap(
                                    verifiedSecret = verifiedSecret,
                                    newSelection = picked,
                                    remember = false,
                                    forgetExistingUri = true,
                                    onFinished = onDone
                                )
                            },
                            // Leaving the selection flow (picker back/cancel, small-file
                            // rejection, unreadable-file dismissal) returns here.
                            onCancelled = {
                                openSettingsManageKeyfileModal(
                                    verifiedSecret, currentKeyfile, onDone, action.rememberLocation
                                )
                            }
                        )
                    },
                    onCancel = {
                        openSettingsManageKeyfileModal(
                            verifiedSecret, currentKeyfile, onDone, action.rememberLocation
                        )
                    }
                )
            }
            is VaultKeyfileModalDialog.SettingsManageAction.Remove -> {
                confirmRemoveKeyfile(
                    verifiedSecret = verifiedSecret,
                    onDone = onDone,
                    onReturnToManage = {
                        openSettingsManageKeyfileModal(
                            verifiedSecret, currentKeyfile, onDone, action.rememberLocation
                        )
                    }
                )
            }
            VaultKeyfileModalDialog.SettingsManageAction.Cancel -> onDone()
        }
    }
}

private fun SettingsActivity.confirmRemoveKeyfile(
    verifiedSecret: CharArray,
    onDone: () -> Unit,
    onReturnToManage: () -> Unit
) {
    // ADR 0012 D1 revised last-factor guard: removing the keyfile from a vault whose
    // secret is shorter than 4 characters would leave it password-only below the floor.
    // This guard applies to removal only; replacing the keyfile stays unrestricted.
    if (!VaultCredentialPolicy.canRemoveKeyfile(verifiedSecret.size)) {
        VaultNoticeDialog(
            activity = this,
            title = getString(R.string.vault_keyfile_remove_requires_password_title),
            message = getString(R.string.vault_keyfile_remove_requires_password_body),
            positiveText = getString(org.fossify.commons.R.string.ok),
            cancelable = true,
            canceledOnTouchOutside = false,
            alignSingleActionEnd = true,
            // Dismissing the guard returns to management, still authenticated.
            onPositive = onReturnToManage,
            onCancel = onReturnToManage
        )
        return
    }
    VaultNoticeDialog(
        activity = this,
        title = getString(R.string.vault_keyfile_remove_confirm_title),
        message = getString(R.string.vault_keyfile_remove_confirm_body),
        positiveText = getString(R.string.vault_keyfile_remove_confirm_action),
        negativeText = getString(org.fossify.commons.R.string.cancel),
        cancelable = true,
        canceledOnTouchOutside = false,
        filledPositiveButton = true,
        onPositive = {
            applyKeyfileHeaderRewrap(
                verifiedSecret = verifiedSecret,
                newSelection = null,
                remember = false,
                forgetExistingUri = true,
                onFinished = onDone
            )
        },
        // Cancelling/backing out returns to management instead of Settings.
        onNegative = onReturnToManage,
        onCancel = onReturnToManage
    )
}

private fun SettingsActivity.applyKeyfileHeaderRewrap(
    verifiedSecret: CharArray,
    newSelection: KeyfileSelection?,
    remember: Boolean,
    forgetExistingUri: Boolean,
    onFinished: () -> Unit
) {
    val hasNewKeyfile = newSelection != null
    val wasBiometricEnabled = config.isVaultBiometricEnabled
    val secretCopy = verifiedSecret.copyOf()
    val materialCopy = newSelection?.material?.copyOf()
    val targetUri = newSelection?.uri
    newSelection?.wipe()
    ensureBackgroundThread {
        val ok = try {
            CryptoManager.rewrapVaultHeaderForKeyfileChange(this, secretCopy, materialCopy)
        } finally {
            secretCopy.fill('\u0000')
            materialCopy?.fill(0)
        }
        runOnUiThread {
            if (ok) {
                // Adding a keyfile makes the vault keyfile-protected, so the
                // never-show-the-field preference (only offered without one) ends.
                if (hasNewKeyfile) {
                    VaultKeyfileStorage.setFactorHiddenWhenNotSelected(this, false)
                }
                if (forgetExistingUri) {
                    VaultKeyfileStorage.forgetRememberedUri(this)
                }
                if (remember && targetUri != null) {
                    VaultKeyfileStorage.persistRememberedUri(this, targetUri)
                }
                setupVaultSettings()
                // Removing the keyfile (no new selection) deserves a "removed" confirmation,
                // not the generic "setting updated" message used for add/replace.
                val successMessage = if (!hasNewKeyfile) {
                    R.string.vault_keyfile_change_removed_note
                } else {
                    R.string.vault_keyfile_updated_success
                }
                toast(successMessage)
                if (wasBiometricEnabled && !isFinishing && !isDestroyed) {
                    // Keep the vault unlocked in RAM until the offer dialog completes or is
                    // cancelled; otherwise completeBiometricSetup() returns false silently.
                    config.vaultBiometricOfferShown = false
                    VaultBiometricOfferDialog.showIfNeeded(
                        activity = this,
                        hasKeyfile = hasNewKeyfile,
                        onFinished = onFinished
                    )
                } else {
                    onFinished()
                }
            } else {
                toast(org.fossify.commons.R.string.an_error_occurred)
                onFinished()
            }
        }
    }
}
