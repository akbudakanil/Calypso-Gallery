package org.fossify.gallery.helpers

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.view.View
import androidx.core.graphics.ColorUtils
import org.fossify.commons.activities.BaseSimpleActivity
import org.fossify.commons.extensions.beGone
import org.fossify.commons.extensions.beVisible
import org.fossify.commons.extensions.beVisibleIf
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.gallery.R
import org.fossify.gallery.databinding.DialogVaultSecurityBinding
import org.fossify.gallery.dialogs.VaultKeyfileModalDialog
import org.fossify.gallery.extensions.config
import org.fossify.gallery.helpers.VaultKeyfilePickerHelper.KeyfileSelection
import org.fossify.gallery.helpers.vault.VaultKeyfileParser
import org.fossify.gallery.helpers.vault.VaultKeyfileStorage

private const val UNLOCK_ACTION_HEIGHT_DP = 56f
private const val CARD_CORNER_DP = 10f
private const val PILL_CORNER_DP = 24f
private const val RIPPLE_ALPHA = 0x1F
private const val TRANSLUCENT_ALPHA_LIGHT = 232
private const val TRANSLUCENT_ALPHA_DARK = 208
private const val TRANSLUCENT_BORDER_BLEND = 0.08f
private const val SWITCH_OFF_TRACK_BLEND = 0.38f
private const val LIGHT_LUMINANCE_THRESHOLD = 0.5

/**
 * Shared keyfile UI & state controller for [org.fossify.gallery.dialogs.VaultSecurityDialog]
 * (creation/change card + unlock pill) and [org.fossify.gallery.activities.VaultLockActivity]
 * (unlock pill). Keeps those files well within their `AGENTS.md` line ceilings.
 */
class VaultKeyfileAuthHelper(
    internal val activity: BaseSimpleActivity,
    internal val binding: DialogVaultSecurityBinding,
    private val isSetupMode: Boolean,
    internal val isChangePasswordMode: Boolean,
    initialKeyfile: KeyfileSelection? = null
) {
    internal var initialSelection: KeyfileSelection? = initialKeyfile?.copy()
    internal var activeSelection: KeyfileSelection? = initialKeyfile?.copy()
    internal var pendingRememberOnSuccess: Boolean = false
    internal var removedInChangeMode: Boolean = false
    internal var replacedInChangeMode: Boolean = false
    internal var suppressSwitchListener: Boolean = false
    internal var destroyed: Boolean = false
    internal var manualSelectionTouched: Boolean = false

    fun setup(translucentSurfaces: Boolean = false) {
        if (isSetupMode) {
            binding.vaultKeyfileFactorPill.beGone()
            binding.vaultKeyfileUnreachableLabel.beGone()
            binding.vaultKeyfileCard.beVisible()
            styleSetupKeyfileCard(activity, binding)
            refreshKeyfileCardLabel(activity, binding, activeSelection)
            binding.vaultKeyfileCard.setOnClickListener {
                // After an in-dialog removal there is no current keyfile to keep or
                // replace: reopen the creation flow (danger warning on top) instead of
                // the change modal with its "keep current file" option.
                val hasCurrentKeyfile = initialSelection != null || activeSelection != null
                if (isChangePasswordMode && !removedInChangeMode && hasCurrentKeyfile) {
                    VaultKeyfileAuthModals.openChangePasswordModal(activity, binding, this)
                } else {
                    VaultKeyfileAuthModals.openCreationModal(activity, this)
                }
            }
        } else {
            binding.vaultKeyfileCard.beGone()
            binding.vaultKeyfileUnreachableLabel.beGone()
            styleUnlockKeyfilePill(activity, binding, translucentSurfaces)
            // Keep the biometric button exactly as tall as the keyfile pill: the pill
            // grows by one line when a file name is shown, so a fixed biometric height
            // would look thinner whenever a keyfile is selected or remembered.
            binding.vaultKeyfileFactorPill.addOnLayoutChangeListener { _, _, top, _, bottom, _, _, _, _ ->
                val height = bottom - top
                if (height > 0) {
                    setBiometricButtonHeight(binding.vaultBiometricBtn, height)
                }
            }
            refreshUnlockKeyfilePillState()
            binding.vaultKeyfileFactorPill.setOnClickListener {
                VaultKeyfileAuthModals.launchUnlockKeyfilePicker(activity, binding, this)
            }
            binding.vaultKeyfileFactorSwitch.setOnCheckedChangeListener { _, isChecked ->
                if (suppressSwitchListener) return@setOnCheckedChangeListener
                if (isChecked && activeSelection == null) {
                    VaultKeyfileAuthModals.launchUnlockKeyfilePicker(
                        activity, binding, this, revertSwitchOnCancel = true
                    )
                } else {
                    refreshUnlockKeyfilePillState()
                }
            }
            VaultKeyfileAuthModals.preloadRememberedKeyfile(this)
        }
    }

    fun applyTheme(translucentSurfaces: Boolean = false) {
        if (isSetupMode) {
            styleSetupKeyfileCard(activity, binding)
        } else {
            styleUnlockKeyfilePill(activity, binding, translucentSurfaces)
            refreshUnlockKeyfilePillState()
        }
    }

    /**
     * Refreshes the unlock pill's file-name line and its visibility. When the user
     * opted in via [VaultKeyfileStorage.isFactorHiddenWhenNotSelected] (only offered
     * while no keyfile is present, in the keyfile creation/add modal), the pill never
     * appears on the password entry screen at all.
     */
    internal fun refreshUnlockKeyfilePillState() {
        val palette = AppearanceManager.resolve(activity, activity.config)
        val selection = activeSelection
        if (selection == null) {
            binding.vaultKeyfileFactorSub.beGone()
            binding.vaultKeyfileFactorSub.text = ""
        } else {
            binding.vaultKeyfileFactorSub.beVisible()
            binding.vaultKeyfileFactorSub.text = selection.displayName
            binding.vaultKeyfileFactorSub.setTextColor(
                if (binding.vaultKeyfileFactorSwitch.isChecked) palette.text else palette.secondary
            )
        }
        val showPill = !VaultKeyfileStorage.isFactorHiddenWhenNotSelected(activity)
        binding.vaultKeyfileFactorPill.beVisibleIf(showPill)
        if (!showPill) {
            val density = activity.resources.displayMetrics.density
            setBiometricButtonHeight(
                binding.vaultBiometricBtn,
                (UNLOCK_ACTION_HEIGHT_DP * density).toInt()
            )
        }
    }

    fun setEnabled(enabled: Boolean) {
        binding.vaultKeyfileCard.isEnabled = enabled
        binding.vaultKeyfileFactorPill.isEnabled = enabled
        binding.vaultKeyfileFactorSwitch.isEnabled = enabled
    }

    fun activeKeyfileMaterial(): ByteArray? {
        return if (isSetupMode) {
            activeSelection?.material
        } else if (binding.vaultKeyfileFactorSwitch.isChecked) {
            activeSelection?.material
        } else {
            null
        }
    }

    fun activeKeyfileCopy(): KeyfileSelection? {
        val sel = activeSelection ?: return null
        if (!isSetupMode && !binding.vaultKeyfileFactorSwitch.isChecked) return null
        return sel.copy()
    }

    fun hasActiveKeyfile(): Boolean = activeKeyfileMaterial() != null

    fun wasRemovedInChangeMode(): Boolean = isChangePasswordMode && removedInChangeMode

    fun commitPersistenceOnSuccess() {
        if (isSetupMode) {
            // A remembered location may only ever point at the vault's current keyfile:
            // removal, replacement, or finishing setup without any keyfile forgets it.
            // Keeping the current file (not removed/replaced, selection present) is untouched.
            if (removedInChangeMode || replacedInChangeMode || activeSelection == null) {
                VaultKeyfileStorage.forgetRememberedUri(activity)
            }
            if (!removedInChangeMode && pendingRememberOnSuccess) {
                activeSelection?.uri?.let { VaultKeyfileStorage.persistRememberedUri(activity, it) }
            }
            // A vault that ends up keyfile-protected must leave the never-show mode:
            // the preference is only offered while no keyfile is present.
            if (!removedInChangeMode && activeSelection != null) {
                VaultKeyfileStorage.setFactorHiddenWhenNotSelected(activity, false)
            }
        } else if (binding.vaultKeyfileFactorSwitch.isChecked) {
            // Remember-location is opted into only at setup / in Settings, never from
            // the unlock screen; a manual pick here must not persist or forget the
            // previously remembered URI.
            // A successful unlock with a keyfile proves this vault requires one, so
            // the hide preference no longer applies to it.
            if (activeSelection != null) {
                VaultKeyfileStorage.setFactorHiddenWhenNotSelected(activity, false)
            }
        }
    }

    fun wipe() {
        destroyed = true
        initialSelection?.wipe()
        initialSelection = null
        activeSelection?.wipe()
        activeSelection = null
    }
}

private object VaultKeyfileAuthModals {
    fun preloadRememberedKeyfile(helper: VaultKeyfileAuthHelper) {
        val activity = helper.activity
        val rememberedUri = VaultKeyfileStorage.getRememberedUri(activity) ?: return
        ensureBackgroundThread {
            val label = VaultKeyfileStorage.resolveDisplayLabel(activity, rememberedUri)
            val result = VaultKeyfileParser.parseUri(activity, rememberedUri, label)
            activity.runOnUiThread {
                val skip = helper.destroyed || helper.manualSelectionTouched ||
                    activity.isFinishing || activity.isDestroyed
                if (skip) {
                    if (result is VaultKeyfileParser.KeyfileParseResult.Success) result.wipe()
                    return@runOnUiThread
                }
                when (result) {
                    is VaultKeyfileParser.KeyfileParseResult.Success -> {
                        helper.activeSelection?.wipe()
                        helper.activeSelection = KeyfileSelection(rememberedUri, label, result.material)
                        helper.binding.vaultKeyfileUnreachableLabel.beGone()
                        setSwitchCheckedSilently(helper, true)
                        helper.refreshUnlockKeyfilePillState()
                    }
                    VaultKeyfileParser.KeyfileParseResult.EmptyFile,
                    is VaultKeyfileParser.KeyfileParseResult.ParseError -> {
                        setSwitchCheckedSilently(helper, false)
                        helper.binding.vaultKeyfileUnreachableLabel.beVisible()
                        helper.refreshUnlockKeyfilePillState()
                    }
                }
            }
        }
    }

    fun applyNewSetupSelection(
        helper: VaultKeyfileAuthHelper,
        picked: KeyfileSelection,
        remember: Boolean,
        replaced: Boolean
    ) {
        if (helper.destroyed) {
            picked.wipe()
            return
        }
        helper.activeSelection?.wipe()
        helper.activeSelection = picked
        helper.pendingRememberOnSuccess = remember
        helper.removedInChangeMode = false
        helper.replacedInChangeMode = replaced
        refreshKeyfileCardLabel(helper.activity, helper.binding, helper.activeSelection)
    }

    fun clearSelectionForRemove(helper: VaultKeyfileAuthHelper) {
        helper.activeSelection?.wipe()
        helper.activeSelection = null
        helper.pendingRememberOnSuccess = false
        if (helper.isChangePasswordMode) {
            helper.removedInChangeMode = helper.initialSelection != null
            helper.replacedInChangeMode = false
        }
        refreshKeyfileCardLabel(helper.activity, helper.binding, helper.activeSelection)
    }

    fun setSwitchCheckedSilently(helper: VaultKeyfileAuthHelper, checked: Boolean) {
        helper.suppressSwitchListener = true
        helper.binding.vaultKeyfileFactorSwitch.isChecked = checked
        helper.suppressSwitchListener = false
    }

    fun openCreationModal(activity: BaseSimpleActivity, helper: VaultKeyfileAuthHelper) {
        val current = helper.activeSelection
        if (current == null) {
            VaultKeyfileModalDialog.showCreationSelectModal(activity) { action ->
                when (action) {
                    is VaultKeyfileModalDialog.CreationSelectAction.CreateKeyx -> {
                        VaultKeyfilePickerHelper.launchCreateKeyxFlow(activity, { picked ->
                            // No remember toggle before a keyfile exists; it is offered
                            // afterwards in the creation-manage modal. In change mode
                            // after a removal this selection replaces the initial file,
                            // so the success commit must forget its remembered URI.
                            val replaced = helper.isChangePasswordMode && helper.initialSelection != null
                            applyNewSetupSelection(helper, picked, remember = false, replaced = replaced)
                        })
                    }
                    is VaultKeyfileModalDialog.CreationSelectAction.PickExisting -> {
                        VaultKeyfilePickerHelper.launchPickExistingFlow(activity, { picked ->
                            val replaced = helper.isChangePasswordMode && helper.initialSelection != null
                            applyNewSetupSelection(helper, picked, remember = false, replaced = replaced)
                        })
                    }
                    VaultKeyfileModalDialog.CreationSelectAction.Dismiss -> Unit
                }
            }
        } else {
            VaultKeyfileModalDialog.showCreationManageModal(
                activity = activity,
                currentPath = current.displayName,
                currentRemembered = helper.pendingRememberOnSuccess
            ) { action ->
                when (action) {
                    is VaultKeyfileModalDialog.CreationManageAction.RememberChanged -> {
                        helper.pendingRememberOnSuccess = action.rememberLocation
                    }
                    // A replacement is a brand-new keyfile: remember-location resets to
                    // off for it whatever the checkbox state for the current file was.
                    // The checkbox value only applies to the file it was shown for.
                    is VaultKeyfileModalDialog.CreationManageAction.ReplaceCreate -> {
                        VaultKeyfilePickerHelper.launchCreateKeyxFlow(activity, { picked ->
                            applyNewSetupSelection(
                                helper, picked, remember = false, replaced = helper.isChangePasswordMode
                            )
                        })
                    }
                    is VaultKeyfileModalDialog.CreationManageAction.ReplacePick -> {
                        VaultKeyfilePickerHelper.launchPickExistingFlow(
                            activity = activity,
                            onSelected = { picked ->
                                applyNewSetupSelection(
                                    helper, picked, remember = false, replaced = helper.isChangePasswordMode
                                )
                            },
                            rejectSameMaterialAs = helper.activeSelection
                        )
                    }
                    VaultKeyfileModalDialog.CreationManageAction.Remove -> clearSelectionForRemove(helper)
                    VaultKeyfileModalDialog.CreationManageAction.Dismiss -> Unit
                }
            }
        }
    }

    fun openChangePasswordModal(
        activity: BaseSimpleActivity,
        binding: DialogVaultSecurityBinding,
        helper: VaultKeyfileAuthHelper
    ) {
        VaultKeyfileModalDialog.showChangePasswordModal(activity) { action ->
            when (action) {
                VaultKeyfileModalDialog.ChangePasswordAction.KeepCurrent -> {
                    val initSel = helper.initialSelection
                    if (initSel != null && helper.removedInChangeMode) {
                        helper.activeSelection?.wipe()
                        helper.activeSelection = initSel.copy()
                        helper.removedInChangeMode = false
                        helper.replacedInChangeMode = false
                        refreshKeyfileCardLabel(activity, binding, helper.activeSelection)
                    }
                }
                VaultKeyfileModalDialog.ChangePasswordAction.ReplaceCreate -> {
                    VaultKeyfileModalDialog.showDataLossWarningConfirm(activity, onContinue = {
                        VaultKeyfilePickerHelper.launchCreateKeyxFlow(activity, { picked ->
                            applyNewSetupSelection(helper, picked, remember = false, replaced = true)
                        })
                    })
                }
                VaultKeyfileModalDialog.ChangePasswordAction.ReplacePick -> {
                    VaultKeyfileModalDialog.showDataLossWarningConfirm(activity, onContinue = {
                        VaultKeyfilePickerHelper.launchPickExistingFlow(
                            activity = activity,
                            onSelected = { picked ->
                                applyNewSetupSelection(helper, picked, remember = false, replaced = true)
                            },
                            rejectSameMaterialAs = helper.initialSelection
                        )
                    })
                }
                VaultKeyfileModalDialog.ChangePasswordAction.Remove -> clearSelectionForRemove(helper)
                VaultKeyfileModalDialog.ChangePasswordAction.Cancel -> Unit
            }
        }
    }

    fun launchUnlockKeyfilePicker(
        activity: BaseSimpleActivity,
        binding: DialogVaultSecurityBinding,
        helper: VaultKeyfileAuthHelper,
        revertSwitchOnCancel: Boolean = false
    ) {
        // No remember-location opt-in on the unlock screen: tapping the pill (or
        // turning the switch on with nothing selected) goes straight to the SAF
        // picker. Remembering is chosen at setup / in Settings only, and a manual
        // pick here neither persists the new URI nor forgets a remembered one.
        val cancelAction = {
            if (revertSwitchOnCancel) {
                setSwitchCheckedSilently(helper, false)
            }
            helper.refreshUnlockKeyfilePillState()
        }
        VaultKeyfilePickerHelper.launchPickExistingFlow(
            activity = activity,
            onSelected = { picked ->
                if (helper.destroyed) {
                    picked.wipe()
                    return@launchPickExistingFlow
                }
                helper.manualSelectionTouched = true
                helper.activeSelection?.wipe()
                helper.activeSelection = picked
                binding.vaultKeyfileUnreachableLabel.beGone()
                setSwitchCheckedSilently(helper, true)
                helper.refreshUnlockKeyfilePillState()
            },
            onCancelled = cancelAction,
            // Unlock/verification only presents an already-configured
            // keyfile; the small-file warning belongs to setup time.
            warnOnSmallFile = false
        )
    }
}

private fun styleSetupKeyfileCard(
    activity: BaseSimpleActivity,
    binding: DialogVaultSecurityBinding
) {
    val palette = AppearanceManager.resolve(activity, activity.config)
    val density = activity.resources.displayMetrics.density
    binding.vaultKeyfileCard.background = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = CARD_CORNER_DP * density
        setColor(palette.surface)
        setStroke((1f * density).toInt().coerceAtLeast(1), palette.border)
    }
    binding.vaultKeyfileCard.setTextColor(palette.text)
}

private fun refreshKeyfileCardLabel(
    activity: BaseSimpleActivity,
    binding: DialogVaultSecurityBinding,
    selection: KeyfileSelection?
) {
    val palette = AppearanceManager.resolve(activity, activity.config)
    binding.vaultKeyfileCard.text = SpannableStringBuilder().apply {
        append(
            activity.getString(R.string.vault_keyfile_title),
            StyleSpan(Typeface.BOLD),
            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        )
        if (selection != null) {
            append('\n')
            val start = length
            append(selection.displayName)
            setSpan(ForegroundColorSpan(palette.text), start, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
    }
}

private fun setBiometricButtonHeight(button: View, heightPx: Int) {
    val params = button.layoutParams ?: return
    if (params.height != heightPx) {
        params.height = heightPx
        button.layoutParams = params
    }
}

private fun styleUnlockKeyfilePill(
    activity: BaseSimpleActivity,
    binding: DialogVaultSecurityBinding,
    translucentSurfaces: Boolean
) {
    val palette = AppearanceManager.resolve(activity, activity.config)
    val isLightBg = ColorUtils.calculateLuminance(palette.background) > LIGHT_LUMINANCE_THRESHOLD
    val surfaceColor = if (translucentSurfaces) {
        ColorUtils.setAlphaComponent(
            palette.surface,
            if (isLightBg) TRANSLUCENT_ALPHA_LIGHT else TRANSLUCENT_ALPHA_DARK
        )
    } else {
        palette.surface
    }
    val borderColor = if (translucentSurfaces) {
        ColorUtils.blendARGB(palette.border, palette.text, TRANSLUCENT_BORDER_BLEND)
    } else {
        palette.border
    }
    val density = activity.resources.displayMetrics.density
    val strokePx = (1f * density).toInt().coerceAtLeast(1)
    val radius = PILL_CORNER_DP * density
    val content = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = radius
        setColor(surfaceColor)
        setStroke(strokePx, borderColor)
    }
    val mask = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = radius
        setColor(Color.WHITE)
    }
    val ripple = ColorStateList.valueOf(ColorUtils.setAlphaComponent(palette.text, RIPPLE_ALPHA))
    binding.vaultKeyfileFactorPill.background = RippleDrawable(ripple, content, mask)
    binding.vaultKeyfileFactorIcon.imageTintList = ColorStateList.valueOf(palette.primary)
    // The dialog theme's default switch tints don't follow the active palette (dark/blue
    // defaults clash in light themes), so drive track/thumb from the palette like the
    // settings switches: primary track + onPrimary thumb when on, light blended track
    // + text thumb when off.
    val uncheckedTrack = ColorUtils.blendARGB(palette.surface, palette.secondary, SWITCH_OFF_TRACK_BLEND)
    val checkedStates = arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf(-android.R.attr.state_checked))
    binding.vaultKeyfileFactorSwitch.trackTintList = ColorStateList(
        checkedStates,
        intArrayOf(palette.primary, uncheckedTrack)
    )
    binding.vaultKeyfileFactorSwitch.thumbTintList = ColorStateList(
        checkedStates,
        intArrayOf(palette.onPrimary, palette.text)
    )
    binding.vaultKeyfileFactorTitle.setTextColor(palette.text)
    binding.vaultKeyfileUnreachableLabel.setTextColor(SettingsCardUi.dangerTextColor(palette))
}
