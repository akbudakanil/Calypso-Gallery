package org.fossify.gallery.dialogs

import org.fossify.commons.activities.BaseSimpleActivity
import org.fossify.commons.extensions.getAlertDialogBuilder
import org.fossify.gallery.extensions.setupTrackedDialogStuff
import org.fossify.gallery.R
import org.fossify.gallery.databinding.DialogNoMediaBlockedBinding

class NoMediaBlockedDialog(
    val activity: BaseSimpleActivity,
    blockedCount: Int,
    val onExcludeSelected: () -> Unit
) {
    init {
        if (!activity.isDestroyed && !activity.isFinishing && blockedCount > 0) {
            val title = activity.resources.getQuantityString(R.plurals.nomedia_blocked_title, blockedCount)
            val message = activity.resources.getQuantityString(R.plurals.nomedia_blocked_description, blockedCount)

            val binding = DialogNoMediaBlockedBinding.inflate(activity.layoutInflater).apply {
                noMediaBlockedMessage.text = message
            }

            activity.getAlertDialogBuilder()
                .setPositiveButton(org.fossify.commons.R.string.ok, null)
                .setNegativeButton(R.string.exclude_instead) { _, _ ->
                    onExcludeSelected()
                }
                .apply {
                    activity.setupTrackedDialogStuff(binding.root, this, titleText = title)
                }
        }
    }
}
