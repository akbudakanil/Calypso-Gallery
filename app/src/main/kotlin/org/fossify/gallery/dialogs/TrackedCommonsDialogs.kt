package org.fossify.gallery.dialogs

import android.app.Activity
import android.view.ViewGroup
import android.widget.RadioButton
import android.widget.RadioGroup
import androidx.appcompat.app.AlertDialog
import org.fossify.commons.databinding.DialogMessageBinding
import org.fossify.commons.databinding.DialogRadioGroupBinding
import org.fossify.commons.extensions.getAlertDialogBuilder
import org.fossify.commons.extensions.onGlobalLayout
import org.fossify.commons.models.RadioItem
import org.fossify.gallery.extensions.config
import org.fossify.gallery.extensions.setupTrackedDialogStuff

/**
 * Tracked drop-in replacements for small Commons dialogs reachable from encrypted
 * vault surfaces, routed through [setupTrackedDialogStuff] so Android 17 (API 37+)
 * window-focus loss never triggers a false live-Recents lock while the dialog is open.
 */
class TrackedConfirmationDialog(
    activity: Activity,
    message: String = "",
    messageId: Int = org.fossify.commons.R.string.proceed_with_deletion,
    positive: Int = org.fossify.commons.R.string.yes,
    negative: Int = org.fossify.commons.R.string.no,
    private val cancelOnTouchOutside: Boolean = true,
    private val callback: () -> Unit,
) {
    private var dialog: AlertDialog? = null

    init {
        val binding = DialogMessageBinding.inflate(activity.layoutInflater)
        binding.message.text = message.ifEmpty { activity.resources.getString(messageId) }

        val builder = activity.getAlertDialogBuilder()
            .setPositiveButton(positive) { _, _ -> dialogConfirmed() }
        if (negative != 0) {
            builder.setNegativeButton(negative, null)
        }
        activity.setupTrackedDialogStuff(
            view = binding.root,
            dialog = builder,
            cancelOnTouchOutside = cancelOnTouchOutside,
        ) { alertDialog ->
            dialog = alertDialog
        }
    }

    private fun dialogConfirmed() {
        dialog?.dismiss()
        callback()
    }
}

class TrackedRadioGroupDialog(
    val activity: Activity,
    val items: ArrayList<RadioItem>,
    val checkedItemId: Int = -1,
    val titleId: Int = 0,
    val cancelCallback: (() -> Unit)? = null,
    val callback: (newValue: Any) -> Unit,
) {
    private var dialog: AlertDialog? = null
    private var wasInit = false
    private var selectedItemId = -1

    init {
        val binding = DialogRadioGroupBinding.inflate(activity.layoutInflater)
        binding.dialogRadioGroup.apply {
            for (i in items.indices) {
                val radioButton = activity.layoutInflater.inflate(
                    org.fossify.commons.R.layout.radio_button,
                    null,
                ) as RadioButton
                radioButton.text = items[i].title
                radioButton.isChecked = items[i].id == checkedItemId
                radioButton.id = i
                radioButton.setOnClickListener { itemSelected(i) }
                if (items[i].id == checkedItemId) {
                    selectedItemId = i
                }
                addView(
                    radioButton,
                    RadioGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                    ),
                )
            }
        }

        val builder = activity.getAlertDialogBuilder()
            .setOnCancelListener { cancelCallback?.invoke() }
        if (selectedItemId != -1) {
            builder.setPositiveButton(org.fossify.commons.R.string.ok) { _, _ ->
                callback(items[selectedItemId].value)
            }
            builder.setNegativeButton(org.fossify.commons.R.string.cancel) { _, _ ->
                cancelCallback?.invoke()
            }
        }

        activity.setupTrackedDialogStuff(binding.root, builder, titleId) { alertDialog ->
            dialog = alertDialog
        }

        if (selectedItemId != -1) {
            binding.dialogRadioHolder.onGlobalLayout {
                val targetBottom = binding.dialogRadioGroup.findViewById<RadioButton>(selectedItemId)?.bottom ?: 0
                binding.dialogRadioHolder.scrollY = (targetBottom - binding.dialogRadioHolder.height).coerceAtLeast(0)
            }
        }
        wasInit = true
    }

    private fun itemSelected(checkedId: Int) {
        if (wasInit) {
            callback(items[checkedId].value)
            dialog?.dismiss()
        }
    }
}

class TrackedFolderLockingNoticeDialog(
    val activity: Activity,
    val callback: () -> Unit,
) {
    init {
        val binding = DialogMessageBinding.inflate(activity.layoutInflater)
        binding.message.text = activity.getString(org.fossify.commons.R.string.lock_folder_notice)

        val builder = activity.getAlertDialogBuilder()
            .setPositiveButton(org.fossify.commons.R.string.ok) { _, _ ->
                activity.config.wasFolderLockingNoticeShown = true
                callback()
            }
            .setNegativeButton(org.fossify.commons.R.string.cancel, null)

        activity.setupTrackedDialogStuff(binding.root, builder)
    }
}
