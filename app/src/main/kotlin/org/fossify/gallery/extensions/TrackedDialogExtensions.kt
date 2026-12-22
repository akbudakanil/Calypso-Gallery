package org.fossify.gallery.extensions

import android.app.Activity
import android.view.View
import androidx.appcompat.app.AlertDialog
import org.fossify.commons.extensions.setupDialogStuff
import org.fossify.gallery.helpers.trackAsInAppWindow

/**
 * Drop-in tracked wrapper around Commons' `Activity.setupDialogStuff(...)`.
 * Registers the resulting [AlertDialog]'s decor view with
 * [org.fossify.gallery.helpers.InAppDialogTracker] without overwriting any
 * caller-supplied `OnDismissListener`.
 */
fun Activity.setupTrackedDialogStuff(
    view: View,
    dialog: AlertDialog.Builder,
    titleId: Int = 0,
    titleText: String = "",
    cancelOnTouchOutside: Boolean = true,
    callback: ((alertDialog: AlertDialog) -> Unit)? = null,
) {
    setupDialogStuff(
        view = view,
        dialog = dialog,
        titleId = titleId,
        titleText = titleText,
        cancelOnTouchOutside = cancelOnTouchOutside,
    ) { alertDialog ->
        alertDialog.trackAsInAppWindow()
        callback?.invoke(alertDialog)
    }
}
