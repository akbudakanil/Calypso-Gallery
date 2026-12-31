package org.fossify.gallery.activities

import android.content.res.ColorStateList
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import org.fossify.commons.extensions.beVisibleIf
import org.fossify.commons.extensions.getAlertDialogBuilder
import org.fossify.commons.extensions.isExternalStorageManager
import org.fossify.gallery.extensions.setupTrackedDialogStuff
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
import org.fossify.gallery.extensions.normalizeCustomFontLineHeightRecursively
import org.fossify.gallery.helpers.AppearanceManager
import org.fossify.gallery.helpers.CompactDialogSizing
import org.fossify.gallery.helpers.CryptoManager
import org.fossify.gallery.helpers.PROTECTION_PASSWORD
import org.fossify.gallery.helpers.ThemedDialogUi
import org.fossify.gallery.helpers.VaultCredentialPolicy
import org.fossify.gallery.helpers.VaultKeyfilePickerHelper
import org.fossify.gallery.helpers.VaultKeyfilePickerHelper.KeyfileSelection
import org.fossify.gallery.helpers.VaultSessionManager
import org.fossify.gallery.helpers.applyScreenCapturePolicy
import org.fossify.gallery.helpers.getVaultProtectionType
import org.fossify.gallery.helpers.operations.ForegroundOperationRegistry
import org.fossify.gallery.helpers.rewrapVaultHeaderForKeyfileChange
import org.fossify.gallery.helpers.vault.VaultKeyfileStorage

private const val KEYFILE_PROGRESS_SIZE_DP = 28f
private const val KEYFILE_PROGRESS_MARGIN_END_DP = 14f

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
        showHideOnUnlockOption = true,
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
                            // rejection, same-file rejection, unreadable-file dismissal)
                            // returns here.
                            onCancelled = {
                                openSettingsManageKeyfileModal(
                                    verifiedSecret, currentKeyfile, onDone, action.rememberLocation
                                )
                            },
                            rejectSameMaterialAs = currentKeyfile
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

private fun SettingsActivity.showKeyfileUpdatingDialog(): () -> Unit {
    val palette = AppearanceManager.resolve(this, config)
    val density = resources.displayMetrics.density
    val root = ThemedDialogUi.createDialogCard(this, palette, density)
    root.addView(
        ThemedDialogUi.createTitle(this, getString(R.string.vault_keyfile_title), palette, density),
    )

    val progressRow = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }
    val spinnerSize = ThemedDialogUi.dp(KEYFILE_PROGRESS_SIZE_DP, density)
    val spinner = ProgressBar(this).apply {
        isIndeterminate = true
        indeterminateTintList = ColorStateList.valueOf(palette.primary)
        layoutParams = LinearLayout.LayoutParams(spinnerSize, spinnerSize).apply {
            marginEnd = ThemedDialogUi.dp(KEYFILE_PROGRESS_MARGIN_END_DP, density)
        }
    }
    val messageView = TextView(this).apply {
        text = getString(org.fossify.commons.R.string.saving)
        includeFontPadding = false
        setTextColor(palette.secondary)
        setTextSize(
            TypedValue.COMPLEX_UNIT_PX,
            resources.getDimension(R.dimen.compact_dialog_body_medium_text_size),
        )
        layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
    }
    progressRow.addView(spinner)
    progressRow.addView(messageView)
    root.addView(progressRow)

    var progressDialog: AlertDialog? = null
    var dismissedBeforeShow = false
    val builder = getAlertDialogBuilder()
        .setView(root)
        .setCancelable(false)

    setupTrackedDialogStuff(root, builder, cancelOnTouchOutside = false) { alertDialog ->
        root.normalizeCustomFontLineHeightRecursively()
        alertDialog.applyScreenCapturePolicy()
        alertDialog.setCancelable(false)
        alertDialog.setCanceledOnTouchOutside(false)
        CompactDialogSizing.applyResponsiveWidth(activity = this, dialog = alertDialog)
        if (dismissedBeforeShow) {
            runCatching { alertDialog.dismiss() }
        } else {
            progressDialog = alertDialog
        }
    }

    return {
        dismissedBeforeShow = true
        runCatching { progressDialog?.dismiss() }
        progressDialog = null
    }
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
    val dismissProgress = showKeyfileUpdatingDialog()
    val appContext = applicationContext
    ensureBackgroundThread {
        val ok = try {
            ForegroundOperationRegistry.withOperation(appContext, "vault-keyfile-rewrap") {
                CryptoManager.rewrapVaultHeaderForKeyfileChange(appContext, secretCopy, materialCopy)
            } ?: false
        } finally {
            secretCopy.fill('\u0000')
            materialCopy?.fill(0)
        }
        if (ok) {
            // Apply keyfile prefs right after the atomic header rename succeeds so a sudden
            // process kill cannot leave header and keyfile preferences diverged.
            if (hasNewKeyfile) {
                VaultKeyfileStorage.setFactorHiddenWhenNotSelected(this, false)
            }
            if (forgetExistingUri) {
                VaultKeyfileStorage.forgetRememberedUri(this)
            }
            if (remember && targetUri != null) {
                VaultKeyfileStorage.persistRememberedUri(this, targetUri)
            }
        }
        runOnUiThread {
            dismissProgress()
            if (ok) {
                if (!isFinishing && !isDestroyed) {
                    setupVaultSettings()
                }
                appContext.toast(R.string.vault_keyfile_updated_success)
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
                appContext.toast(org.fossify.commons.R.string.an_error_occurred)
                onFinished()
            }
        }
    }
}
