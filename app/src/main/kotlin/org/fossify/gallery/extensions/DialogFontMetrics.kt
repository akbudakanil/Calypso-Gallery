package org.fossify.gallery.extensions

import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import org.fossify.commons.dialogs.RenameDialog

/**
 * Bounds the edit fields inside Commons' multi-file [RenameDialog] for a user-loaded custom
 * font. Unlike the fork's own rename dialogs, its fields live in Commons layouts that cannot
 * carry the XML bounds, and the dialog exposes its window only via [RenameDialog.getDialog];
 * normalize the fields present at show time and once more after attach so pager pages created
 * during the first layout pass are covered too. The single-file Commons rename dialog exposes
 * no window handle, so its fields are bounded by the app's `dialog_rename_item.xml` override
 * instead.
 */
fun RenameDialog.normalizeCustomFontMetrics() {
    val decorView = dialog?.window?.decorView ?: return
    fun normalizeEditFields(view: View) {
        if (view is EditText) {
            view.normalizeCustomFontLineHeight()
        }
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                normalizeEditFields(view.getChildAt(i))
            }
        }
    }
    normalizeEditFields(decorView)
    decorView.post { normalizeEditFields(decorView) }
}
