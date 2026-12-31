package org.fossify.gallery.dialogs

import android.app.Activity
import android.content.res.ColorStateList
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import org.fossify.commons.extensions.getAlertDialogBuilder
import org.fossify.gallery.extensions.setupTrackedDialogStuff
import org.fossify.gallery.R
import org.fossify.gallery.extensions.config
import org.fossify.gallery.extensions.normalizeCustomFontLineHeightRecursively
import org.fossify.gallery.helpers.AppearanceManager
import org.fossify.gallery.helpers.CompactDialogSizing
import org.fossify.gallery.helpers.ThemedDialogUi

private const val PROGRESS_SPINNER_SIZE_DP = 24f
private const val PROGRESS_MARGIN_END_DP = 14f
private const val PROGRESS_BAR_TOP_MARGIN_DP = 12f
private const val PROGRESS_MAX = 100

internal class ShareProgressDialogHandle(
    private val spinner: ProgressBar,
    private val horizontalBar: ProgressBar,
    private val messageView: TextView
) {
    internal var dialog: AlertDialog? = null
    internal var isDismissed: Boolean = false

    fun update(message: String, percent: Int?) {
        messageView.text = message
        if (percent != null) {
            val clamped = percent.coerceIn(0, PROGRESS_MAX)
            spinner.visibility = View.GONE
            horizontalBar.visibility = View.VISIBLE
            horizontalBar.progress = clamped
        } else {
            horizontalBar.visibility = View.GONE
            spinner.visibility = View.VISIBLE
        }
    }

    fun dismiss() {
        isDismissed = true
        runCatching { dialog?.dismiss() }
    }
}

internal fun showShareProgressDialog(
    activity: Activity,
    initialMessage: String,
    initialPercent: Int? = null,
    onCancel: () -> Unit
): ShareProgressDialogHandle {
    val palette = AppearanceManager.resolve(activity, activity.config)
    val density = activity.resources.displayMetrics.density
    var cancelFired = false
    val dispatchCancel = {
        if (!cancelFired) {
            cancelFired = true
            onCancel()
        }
    }

    val root = ThemedDialogUi.createDialogCard(activity, palette, density)
    root.addView(
        ThemedDialogUi.createTitle(
            activity = activity,
            text = activity.getString(R.string.share_preparing_title),
            palette = palette,
            density = density
        )
    )

    val progressRow = LinearLayout(activity).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }
    val spinnerSize = ThemedDialogUi.dp(PROGRESS_SPINNER_SIZE_DP, density)
    val spinner = ProgressBar(activity).apply {
        isIndeterminate = true
        indeterminateTintList = ColorStateList.valueOf(palette.primary)
        layoutParams = LinearLayout.LayoutParams(spinnerSize, spinnerSize).apply {
            marginEnd = ThemedDialogUi.dp(PROGRESS_MARGIN_END_DP, density)
        }
    }
    val messageView = TextView(activity).apply {
        text = initialMessage
        setTextColor(palette.secondary)
        setTextSize(
            TypedValue.COMPLEX_UNIT_PX,
            activity.resources.getDimension(R.dimen.compact_dialog_body_medium_text_size)
        )
        layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
    }
    progressRow.addView(spinner)
    progressRow.addView(messageView)
    root.addView(progressRow)

    val horizontalBar = ProgressBar(activity, null, android.R.attr.progressBarStyleHorizontal).apply {
        max = PROGRESS_MAX
        isIndeterminate = false
        progressTintList = ColorStateList.valueOf(palette.primary)
        visibility = View.GONE
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            topMargin = ThemedDialogUi.dp(PROGRESS_BAR_TOP_MARGIN_DP, density)
        }
    }
    root.addView(horizontalBar)

    val handle = ShareProgressDialogHandle(spinner, horizontalBar, messageView)
    handle.update(initialMessage, initialPercent)

    val actionsRow = ThemedDialogUi.createActionsRow(activity, density)
    actionsRow.addView(
        ThemedDialogUi.createTextActionButton(
            activity = activity,
            palette = palette,
            density = density,
            label = activity.getString(org.fossify.commons.R.string.cancel)
        ) {
            handle.dismiss()
            dispatchCancel()
        }
    )
    root.addView(actionsRow)

    val builder = activity.getAlertDialogBuilder()
        .setView(root)
        .setCancelable(true)
        .setOnCancelListener { dispatchCancel() }

    activity.setupTrackedDialogStuff(root, builder, cancelOnTouchOutside = false) { alertDialog ->
        root.normalizeCustomFontLineHeightRecursively()
        handle.dialog = alertDialog
        if (handle.isDismissed) {
            runCatching { alertDialog.dismiss() }
            return@setupTrackedDialogStuff
        }
        alertDialog.setCancelable(true)
        alertDialog.setCanceledOnTouchOutside(false)
        alertDialog.setOnCancelListener { dispatchCancel() }
        CompactDialogSizing.applyResponsiveWidth(activity = activity, dialog = alertDialog)
    }
    return handle
}
