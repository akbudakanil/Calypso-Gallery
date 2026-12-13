package org.fossify.gallery.dialogs

import android.widget.TextView
import org.fossify.commons.activities.BaseSimpleActivity
import org.fossify.gallery.R
import org.fossify.gallery.helpers.VaultKeyfileModalFooters
import org.fossify.gallery.helpers.VaultKeyfileModalViewBuilder
import org.fossify.gallery.helpers.vault.VaultKeyfileStorage

/**
 * Renders the ADR 0012 Phase 3 keyfile modals (`1b`, `1c`, `2b`, `3b`, `4b`, `4c`)
 * using the locked palette, D1 danger box, and deferred remember-location semantics.
 */
object VaultKeyfileModalDialog {

    sealed class CreationSelectAction {
        // No remember-location payload: this modal is only shown while no keyfile
        // exists yet, so there is no location to remember. Remembering can be set
        // afterwards in the manage modal (creation-manage / settings-manage).
        object CreateKeyx : CreationSelectAction()
        object PickExisting : CreationSelectAction()
        object Dismiss : CreationSelectAction()
    }

    sealed class CreationManageAction {
        data class ReplaceCreate(val rememberLocation: Boolean) : CreationManageAction()
        data class ReplacePick(val rememberLocation: Boolean) : CreationManageAction()
        data class RememberChanged(val rememberLocation: Boolean) : CreationManageAction()
        object Remove : CreationManageAction()
        object Dismiss : CreationManageAction()
    }

    sealed class UnlockSelectAction {
        data class PickExisting(val rememberLocation: Boolean) : UnlockSelectAction()
        object Cancel : UnlockSelectAction()
    }

    sealed class ChangePasswordAction {
        object KeepCurrent : ChangePasswordAction()
        object ReplaceCreate : ChangePasswordAction()
        object ReplacePick : ChangePasswordAction()
        object Remove : ChangePasswordAction()
        object Cancel : ChangePasswordAction()
    }

    sealed class SettingsManageAction {
        data class CommitRemember(val rememberLocation: Boolean) : SettingsManageAction()
        data class ReplaceCreate(val rememberLocation: Boolean) : SettingsManageAction()
        data class ReplacePick(val rememberLocation: Boolean) : SettingsManageAction()
        data class Remove(val rememberLocation: Boolean) : SettingsManageAction()
        object Cancel : SettingsManageAction()
    }

    fun showCreationSelectModal(
        activity: BaseSimpleActivity,
        titleRes: Int = R.string.vault_keyfile_setup_title,
        cancelTextRes: Int = org.fossify.commons.R.string.cancel,
        onAction: (CreationSelectAction) -> Unit
    ) {
        val ctx = VaultKeyfileModalViewBuilder(activity)
        val initialHideField = VaultKeyfileStorage.isFactorHiddenWhenNotSelected(activity)
        var hideField = initialHideField
        val root = ctx.buildRoot(activity.getString(titleRes))
        root.addView(ctx.buildDangerBox())
        root.addView(
            ctx.buildActionButton(
                title = activity.getString(R.string.vault_keyfile_create_title),
                sub = activity.getString(R.string.vault_keyfile_create_sub)
            ) {
                ctx.dismiss()
                onAction(CreationSelectAction.CreateKeyx)
            }
        )
        root.addView(
            ctx.buildActionButton(
                title = activity.getString(R.string.vault_keyfile_pick_title),
                sub = activity.getString(R.string.vault_keyfile_pick_sub)
            ) {
                ctx.dismiss()
                onAction(CreationSelectAction.PickExisting)
            }
        )
        // The only checkbox in this modal: "remember location" is intentionally NOT
        // offered here (no keyfile exists yet, so there is nothing to remember);
        // it appears only in the manage modals once a keyfile exists. Deferred like
        // the settings-manage modal: leaving via Cancel/back discards it, only
        // Apply writes it.
        val doneBtn = TextView(activity)
        val (hideFieldView, _) = ctx.buildRememberRow(
            label = activity.getString(R.string.vault_keyfile_hide_on_unlock),
            initialChecked = initialHideField,
            noteRes = R.string.vault_keyfile_hide_note
        ) { checked ->
            hideField = checked
            val changed = hideField != initialHideField
            doneBtn.isEnabled = changed
            doneBtn.alpha = if (changed) 1f else VaultKeyfileModalViewBuilder.DISABLED_ALPHA
        }
        root.addView(hideFieldView)
        root.addView(
            VaultKeyfileModalFooters.buildManageFooter(
                ctx = ctx,
                cancelText = activity.getString(cancelTextRes),
                doneBtn = doneBtn,
                doneText = activity.getString(R.string.vault_keyfile_apply),
                onCancel = {
                    ctx.dismiss()
                    onAction(CreationSelectAction.Dismiss)
                },
                onDone = {
                    VaultKeyfileStorage.setFactorHiddenWhenNotSelected(activity, hideField)
                    ctx.dismiss()
                    onAction(CreationSelectAction.Dismiss)
                }
            )
        )
        ctx.show(root) { onAction(CreationSelectAction.Dismiss) }
    }

    fun showCreationManageModal(
        activity: BaseSimpleActivity,
        currentPath: String,
        currentRemembered: Boolean,
        onAction: (CreationManageAction) -> Unit
    ) {
        val ctx = VaultKeyfileModalViewBuilder(activity)
        var remembered = currentRemembered
        val root = ctx.buildRoot(activity.getString(R.string.vault_keyfile_setup_title))
        root.addView(
            ctx.buildCurrentInfoBox(
                title = activity.getString(R.string.vault_keyfile_selected_title),
                path = currentPath,
                note = activity.getString(R.string.vault_keyfile_selected_note_create)
            )
        )
        root.addView(
            ctx.buildActionButton(
                title = activity.getString(R.string.vault_keyfile_replace_create_title),
                sub = activity.getString(R.string.vault_keyfile_replace_sub)
            ) {
                ctx.dismiss()
                onAction(CreationManageAction.ReplaceCreate(remembered))
            }
        )
        root.addView(
            ctx.buildActionButton(
                title = activity.getString(R.string.vault_keyfile_replace_pick_title),
                sub = activity.getString(R.string.vault_keyfile_replace_sub)
            ) {
                ctx.dismiss()
                onAction(CreationManageAction.ReplacePick(remembered))
            }
        )
        val (rememberView, _) = ctx.buildRememberRow(
            label = activity.getString(R.string.vault_keyfile_remember_all),
            initialChecked = currentRemembered
        ) { checked ->
            remembered = checked
            onAction(CreationManageAction.RememberChanged(checked))
        }
        root.addView(rememberView)
        root.addView(VaultKeyfileModalFooters.buildDivider(ctx))
        root.addView(
            ctx.buildRemoveButton(
                title = activity.getString(R.string.vault_keyfile_remove_title),
                sub = activity.getString(R.string.vault_keyfile_remove_sub_create)
            ) {
                ctx.dismiss()
                onAction(CreationManageAction.Remove)
            }
        )
        root.addView(
            VaultKeyfileModalFooters.buildSinglePlainFooter(
                ctx,
                activity.getString(org.fossify.commons.R.string.close)
            ) {
                ctx.dismiss()
                onAction(CreationManageAction.Dismiss)
            }
        )
        ctx.show(root) { onAction(CreationManageAction.Dismiss) }
    }

    fun showUnlockSelectModal(
        activity: BaseSimpleActivity,
        onAction: (UnlockSelectAction) -> Unit
    ) {
        val ctx = VaultKeyfileModalViewBuilder(activity)
        var remembered = false
        val root = ctx.buildRoot(activity.getString(R.string.vault_keyfile_title))
        root.addView(
            VaultKeyfileModalFooters.buildHintText(
                ctx,
                activity.getString(R.string.vault_keyfile_unlock_hint)
            )
        )
        root.addView(
            ctx.buildActionButton(
                title = activity.getString(R.string.vault_keyfile_pick_title),
                sub = activity.getString(R.string.vault_keyfile_pick_sub)
            ) {
                ctx.dismiss()
                onAction(UnlockSelectAction.PickExisting(remembered))
            }
        )
        val (rememberView, _) = ctx.buildRememberRow(
            label = activity.getString(R.string.vault_keyfile_remember_all),
            initialChecked = false
        ) { checked -> remembered = checked }
        root.addView(rememberView)
        root.addView(
            VaultKeyfileModalFooters.buildSinglePlainFooter(
                ctx,
                activity.getString(org.fossify.commons.R.string.cancel)
            ) {
                ctx.dismiss()
                onAction(UnlockSelectAction.Cancel)
            }
        )
        ctx.show(root) { onAction(UnlockSelectAction.Cancel) }
    }

    fun showChangePasswordModal(
        activity: BaseSimpleActivity,
        onAction: (ChangePasswordAction) -> Unit
    ) {
        val ctx = VaultKeyfileModalViewBuilder(activity)
        val root = ctx.buildRoot(activity.getString(R.string.vault_keyfile_title))
        root.addView(
            ctx.buildKeepOptionButton(
                title = activity.getString(R.string.vault_keyfile_change_keep_title),
                sub = activity.getString(R.string.vault_keyfile_change_keep_sub)
            ) {
                ctx.dismiss()
                onAction(ChangePasswordAction.KeepCurrent)
            }
        )
        root.addView(VaultKeyfileModalFooters.buildDivider(ctx))
        root.addView(
            ctx.buildActionButton(
                title = activity.getString(R.string.vault_keyfile_replace_create_title),
                sub = activity.getString(R.string.vault_keyfile_replace_sub)
            ) {
                ctx.dismiss()
                onAction(ChangePasswordAction.ReplaceCreate)
            }
        )
        root.addView(
            ctx.buildActionButton(
                title = activity.getString(R.string.vault_keyfile_replace_pick_title),
                sub = activity.getString(R.string.vault_keyfile_replace_sub)
            ) {
                ctx.dismiss()
                onAction(ChangePasswordAction.ReplacePick)
            }
        )
        root.addView(VaultKeyfileModalFooters.buildDivider(ctx))
        root.addView(
            ctx.buildRemoveButton(
                title = activity.getString(R.string.vault_keyfile_remove_title),
                sub = activity.getString(R.string.vault_keyfile_remove_sub_change)
            ) {
                ctx.dismiss()
                onAction(ChangePasswordAction.Remove)
            }
        )
        root.addView(
            VaultKeyfileModalFooters.buildChangeFooter(
                ctx = ctx,
                statusText = activity.getString(R.string.vault_keyfile_change_footer_note),
                cancelText = activity.getString(org.fossify.commons.R.string.cancel)
            ) {
                ctx.dismiss()
                onAction(ChangePasswordAction.Cancel)
            }
        )
        ctx.show(root) { onAction(ChangePasswordAction.Cancel) }
    }

    fun showSettingsManageModal(
        activity: BaseSimpleActivity,
        currentPath: String,
        isCurrentlyRemembered: Boolean,
        onAction: (SettingsManageAction) -> Unit
    ) {
        val ctx = VaultKeyfileModalViewBuilder(activity)
        var pendingRemember = isCurrentlyRemembered
        val root = ctx.buildRoot(activity.getString(R.string.vault_keyfile_manage_title))
        root.addView(
            ctx.buildCurrentInfoBox(
                title = activity.getString(R.string.vault_keyfile_verified_with_current),
                path = currentPath,
                note = null
            )
        )
        val doneBtn = TextView(activity)
        root.addView(
            ctx.buildActionButton(
                title = activity.getString(R.string.vault_keyfile_replace_create_title),
                sub = activity.getString(R.string.vault_keyfile_replace_sub)
            ) {
                ctx.dismiss()
                onAction(SettingsManageAction.ReplaceCreate(pendingRemember))
            }
        )
        root.addView(
            ctx.buildActionButton(
                title = activity.getString(R.string.vault_keyfile_replace_pick_title),
                sub = activity.getString(R.string.vault_keyfile_replace_sub)
            ) {
                ctx.dismiss()
                onAction(SettingsManageAction.ReplacePick(pendingRemember))
            }
        )
        // Same position as the creation-manage modal: below the replace actions it
        // applies to, above the divider/remove group.
        val (rememberView, _) = ctx.buildRememberRow(
            label = activity.getString(R.string.vault_keyfile_remember_short),
            initialChecked = isCurrentlyRemembered
        ) { checked ->
            pendingRemember = checked
            val changed = pendingRemember != isCurrentlyRemembered
            doneBtn.isEnabled = changed
            doneBtn.alpha = if (changed) 1f else VaultKeyfileModalViewBuilder.DISABLED_ALPHA
        }
        root.addView(rememberView)
        root.addView(VaultKeyfileModalFooters.buildDivider(ctx))
        root.addView(
            ctx.buildRemoveButton(
                title = activity.getString(R.string.vault_keyfile_remove_title),
                sub = activity.getString(R.string.vault_keyfile_remove_sub_settings)
            ) {
                ctx.dismiss()
                onAction(SettingsManageAction.Remove(pendingRemember))
            }
        )
        root.addView(
            VaultKeyfileModalFooters.buildManageFooter(
                ctx = ctx,
                cancelText = activity.getString(org.fossify.commons.R.string.cancel),
                doneBtn = doneBtn,
                doneText = activity.getString(R.string.vault_keyfile_done),
                onCancel = {
                    ctx.dismiss()
                    onAction(SettingsManageAction.Cancel)
                },
                onDone = {
                    ctx.dismiss()
                    onAction(SettingsManageAction.CommitRemember(pendingRemember))
                }
            )
        )
        ctx.show(root) { onAction(SettingsManageAction.Cancel) }
    }

    fun showDataLossWarningConfirm(
        activity: BaseSimpleActivity,
        onContinue: () -> Unit,
        onCancel: () -> Unit = {}
    ) {
        VaultNoticeDialog(
            activity = activity,
            title = activity.getString(R.string.vault_keyfile_loss_warning_title),
            message = activity.getString(R.string.vault_keyfile_loss_warning_body),
            positiveText = activity.getString(R.string.onboarding_continue),
            negativeText = activity.getString(org.fossify.commons.R.string.cancel),
            cancelable = true,
            canceledOnTouchOutside = false,
            filledPositiveButton = true,
            onPositive = onContinue,
            onNegative = onCancel,
            onCancel = onCancel
        )
    }
}
