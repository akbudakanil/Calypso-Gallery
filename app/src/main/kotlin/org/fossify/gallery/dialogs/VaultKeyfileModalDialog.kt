package org.fossify.gallery.dialogs

import android.widget.CheckBox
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
        data class CreateKeyx(val rememberLocation: Boolean) : CreationSelectAction()
        data class PickExisting(val rememberLocation: Boolean) : CreationSelectAction()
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
        data class CommitRemember(val rememberLocation: Boolean, val hideField: Boolean) : SettingsManageAction()
        data class ReplaceCreate(val rememberLocation: Boolean) : SettingsManageAction()
        data class ReplacePick(val rememberLocation: Boolean) : SettingsManageAction()
        object Remove : SettingsManageAction()
        object Cancel : SettingsManageAction()
    }

    fun showCreationSelectModal(
        activity: BaseSimpleActivity,
        titleRes: Int = R.string.vault_keyfile_setup_title,
        closeTextRes: Int = org.fossify.commons.R.string.close,
        onAction: (CreationSelectAction) -> Unit
    ) {
        val ctx = VaultKeyfileModalViewBuilder(activity)
        var remembered = false
        val root = ctx.buildRoot(activity.getString(titleRes))
        root.addView(ctx.buildDangerBox())
        root.addView(
            ctx.buildActionButton(
                title = activity.getString(R.string.vault_keyfile_create_title),
                sub = activity.getString(R.string.vault_keyfile_create_sub)
            ) {
                ctx.dismiss()
                onAction(CreationSelectAction.CreateKeyx(remembered))
            }
        )
        root.addView(
            ctx.buildActionButton(
                title = activity.getString(R.string.vault_keyfile_pick_title),
                sub = activity.getString(R.string.vault_keyfile_pick_sub)
            ) {
                ctx.dismiss()
                onAction(CreationSelectAction.PickExisting(remembered))
            }
        )
        val (rememberView, _) = ctx.buildRememberRow(
            label = activity.getString(R.string.vault_keyfile_remember_all),
            initialChecked = false
        ) { checked -> remembered = checked }
        root.addView(rememberView)
        root.addView(
            VaultKeyfileModalFooters.buildSinglePlainFooter(ctx, activity.getString(closeTextRes)) {
                ctx.dismiss()
                onAction(CreationSelectAction.Dismiss)
            }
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
        var hideFieldBox: CheckBox? = null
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
        val (rememberView, rememberBox) = ctx.buildRememberRow(
            label = activity.getString(R.string.vault_keyfile_remember_all),
            initialChecked = currentRemembered
        ) { checked ->
            remembered = checked
            onAction(CreationManageAction.RememberChanged(checked))
            // Without a remembered location the invisible field could never be filled.
            if (!checked && hideFieldBox?.isChecked == true) {
                hideFieldBox?.apply { isChecked = false }
            }
        }
        root.addView(rememberView)
        val (hideFieldView, hideBox) = ctx.buildRememberRow(
            label = activity.getString(R.string.vault_keyfile_hide_on_unlock),
            initialChecked = VaultKeyfileStorage.isFactorHiddenWhenNotSelected(activity),
            noteRes = R.string.vault_keyfile_hide_note
        ) { checked ->
            VaultKeyfileStorage.setFactorHiddenWhenNotSelected(activity, checked)
            if (checked && !rememberBox.isChecked) {
                rememberBox.isChecked = true
            }
        }
        hideFieldBox = hideBox
        root.addView(hideFieldView)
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
        val initialHideField = VaultKeyfileStorage.isFactorHiddenWhenNotSelected(activity)
        var pendingHideField = initialHideField
        var hideFieldBox: CheckBox? = null
        val root = ctx.buildRoot(activity.getString(R.string.vault_keyfile_manage_title))
        root.addView(
            ctx.buildCurrentInfoBox(
                title = activity.getString(R.string.vault_keyfile_verified_with_current),
                path = currentPath,
                note = null
            )
        )
        val doneBtn = TextView(activity)
        fun refreshDoneState() {
            val changed = pendingRemember != isCurrentlyRemembered || pendingHideField != initialHideField
            doneBtn.isEnabled = changed
            doneBtn.alpha = if (changed) 1f else VaultKeyfileModalViewBuilder.DISABLED_ALPHA
        }
        val (rememberView, rememberBox) = ctx.buildRememberRow(
            label = activity.getString(R.string.vault_keyfile_remember_short),
            initialChecked = isCurrentlyRemembered
        ) { checked ->
            pendingRemember = checked
            if (!checked && hideFieldBox?.isChecked == true) {
                hideFieldBox?.apply { isChecked = false }
            }
            refreshDoneState()
        }
        root.addView(rememberView)
        val (hideFieldView, hideBox) = ctx.buildRememberRow(
            label = activity.getString(R.string.vault_keyfile_hide_on_unlock),
            initialChecked = initialHideField,
            noteRes = R.string.vault_keyfile_hide_note
        ) { checked ->
            pendingHideField = checked
            if (checked && !rememberBox.isChecked) {
                rememberBox.isChecked = true
            }
            refreshDoneState()
        }
        hideFieldBox = hideBox
        root.addView(hideFieldView)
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
        root.addView(VaultKeyfileModalFooters.buildDivider(ctx))
        root.addView(
            ctx.buildRemoveButton(
                title = activity.getString(R.string.vault_keyfile_remove_title),
                sub = activity.getString(R.string.vault_keyfile_remove_sub_settings)
            ) {
                ctx.dismiss()
                onAction(SettingsManageAction.Remove)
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
                    onAction(SettingsManageAction.CommitRemember(pendingRemember, pendingHideField))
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
