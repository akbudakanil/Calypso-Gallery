package org.fossify.gallery.dialogs

import android.app.Activity
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.AppCompatImageView
import androidx.core.graphics.ColorUtils
import org.fossify.commons.extensions.getAlertDialogBuilder
import org.fossify.gallery.extensions.setupTrackedDialogStuff
import org.fossify.gallery.R
import org.fossify.gallery.extensions.config
import org.fossify.gallery.extensions.normalizeCustomFontLineHeightRecursively
import org.fossify.gallery.helpers.AppearanceManager
import org.fossify.gallery.helpers.AppearancePalette
import org.fossify.gallery.helpers.CompactDialogSizing
import org.fossify.gallery.helpers.MetadataRemovalScope
import org.fossify.gallery.helpers.ThemedDialogUi

private const val CARD_STROKE_DP = 1f
private const val OPTION_CORNER_RADIUS_DP = 14f
private const val OPTION_PADDING_H_DP = 14f
private const val OPTION_PADDING_V_DP = 13f
private const val OPTION_DESC_TOP_MARGIN_DP = 4f
private const val OPTION_GAP_DP = 10f
private const val ACTION_GAP_DP = 8f
private const val CHEVRON_SIZE_DP = 18f
private const val CHEVRON_MARGIN_START_DP = 10f
private const val PROGRESS_SIZE_DP = 24f
private const val PROGRESS_MARGIN_END_DP = 14f
private const val DESC_LINE_SPACING = 1.22f
private const val MESSAGE_LINE_SPACING = 1.25f

private const val OPTION_FILL_BLEND_LIGHT = 0.05f
private const val OPTION_FILL_BLEND_DARK = 0.08f
private const val OPTION_BORDER_BLEND = 0.20f
private const val RIPPLE_BLEND_LIGHT = 0.14f
private const val RIPPLE_BLEND_DARK = 0.22f

internal class MetadataProgressDialogHandle(
    private val messageView: TextView,
) {
    internal var dialog: AlertDialog? = null

    fun updateMessage(text: String) {
        messageView.text = text
    }

    fun dismiss() {
        runCatching { dialog?.dismiss() }
    }
}

internal fun showMetadataScopeChoiceDialog(
    activity: Activity,
    gpsSubtitle: String,
    onScopeSelected: (MetadataRemovalScope) -> Unit,
) {
    val palette = AppearanceManager.resolve(activity, activity.config)
    val density = activity.resources.displayMetrics.density
    var dialog: AlertDialog? = null
    var wasSelected = false

    val root = ThemedDialogUi.createDialogCard(activity, palette, density)
    root.addView(
        ThemedDialogUi.createTitle(activity, activity.getString(R.string.remove_metadata), palette, density),
    )

    val optionsHolder = LinearLayout(activity).apply {
        orientation = LinearLayout.VERTICAL
    }

    val gpsCard = createOptionCard(
        activity = activity,
        palette = palette,
        density = density,
        title = activity.getString(R.string.remove_gps_metadata),
        description = gpsSubtitle,
    ) {
        if (wasSelected) return@createOptionCard
        wasSelected = true
        dialog?.dismiss()
        onScopeSelected(MetadataRemovalScope.LOCATION_ONLY)
    }
    optionsHolder.addView(gpsCard)

    val allCard = createOptionCard(
        activity = activity,
        palette = palette,
        density = density,
        title = activity.getString(R.string.remove_all_metadata),
        description = activity.getString(R.string.remove_all_metadata_desc),
    ) {
        if (wasSelected) return@createOptionCard
        wasSelected = true
        dialog?.dismiss()
        onScopeSelected(MetadataRemovalScope.ALL_METADATA)
    }.apply {
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
        ).apply {
            topMargin = ThemedDialogUi.dp(OPTION_GAP_DP, density)
        }
    }
    optionsHolder.addView(allCard)

    val scrollView = ThemedDialogUi.createScrollWrapper(activity, optionsHolder)
    root.addView(scrollView)

    val actionsRow = ThemedDialogUi.createActionsRow(activity, density)
    actionsRow.addView(
        ThemedDialogUi.createTextActionButton(
            activity = activity,
            palette = palette,
            density = density,
            label = activity.getString(org.fossify.commons.R.string.cancel),
        ) {
            dialog?.dismiss()
        },
    )
    root.addView(actionsRow)

    val clampScroll = {
        ThemedDialogUi.clampScrollViewHeight(activity, scrollView, R.dimen.compact_dialog_choice_scroll_max_height)
    }
    clampScroll()

    val builder = activity.getAlertDialogBuilder()
        .setView(root)
        .setCancelable(true)

    activity.setupTrackedDialogStuff(root, builder) { alertDialog ->
        // After setupDialogStuff applied the user font: bounds action/option boxes.
        root.normalizeCustomFontLineHeightRecursively()
        dialog = alertDialog
        alertDialog.setCanceledOnTouchOutside(true)
        CompactDialogSizing.applyResponsiveWidth(
            activity = activity,
            dialog = alertDialog,
            onConfigurationChangedExtra = clampScroll,
        )
    }
}

internal fun showMetadataRemovalConfirmDialog(
    activity: Activity,
    message: String,
    onConfirm: () -> Unit,
) {
    val palette = AppearanceManager.resolve(activity, activity.config)
    val density = activity.resources.displayMetrics.density
    var dialog: AlertDialog? = null

    val root = ThemedDialogUi.createDialogCard(activity, palette, density)
    root.addView(
        ThemedDialogUi.createTitle(
            activity = activity,
            text = activity.getString(R.string.remove_metadata_confirm_title),
            palette = palette,
            density = density,
        ),
    )

    val messageView = TextView(activity).apply {
        text = message
        includeFontPadding = false
        setTextColor(palette.secondary)
        setTextSize(
            TypedValue.COMPLEX_UNIT_PX,
            activity.resources.getDimension(R.dimen.compact_dialog_body_medium_text_size),
        )
        setLineSpacing(0f, MESSAGE_LINE_SPACING)
    }
    val scrollView = ThemedDialogUi.createScrollWrapper(activity, messageView)
    root.addView(scrollView)

    val actionsRow = ThemedDialogUi.createActionsRow(activity, density)
    actionsRow.addView(
        ThemedDialogUi.createTextActionButton(
            activity = activity,
            palette = palette,
            density = density,
            label = activity.getString(org.fossify.commons.R.string.cancel),
        ) {
            dialog?.dismiss()
        }.apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply {
                marginEnd = ThemedDialogUi.dp(ACTION_GAP_DP, density)
            }
        },
    )
    actionsRow.addView(
        ThemedDialogUi.createFilledActionButton(
            activity = activity,
            palette = palette,
            density = density,
            label = activity.getString(R.string.remove_metadata),
        ) {
            dialog?.dismiss()
            onConfirm()
        },
    )
    root.addView(actionsRow)

    val clampScroll = {
        ThemedDialogUi.clampScrollViewHeight(activity, scrollView, R.dimen.compact_dialog_scroll_max_height)
    }
    clampScroll()

    val builder = activity.getAlertDialogBuilder()
        .setView(root)
        .setCancelable(true)

    activity.setupTrackedDialogStuff(root, builder) { alertDialog ->
        // After setupDialogStuff applied the user font: bounds action/option boxes.
        root.normalizeCustomFontLineHeightRecursively()
        dialog = alertDialog
        alertDialog.setCanceledOnTouchOutside(true)
        CompactDialogSizing.applyResponsiveWidth(
            activity = activity,
            dialog = alertDialog,
            onConfigurationChangedExtra = clampScroll,
        )
    }
}

internal fun showMetadataRemovalProgressDialog(
    activity: Activity,
    initialMessage: String,
): MetadataProgressDialogHandle {
    val palette = AppearanceManager.resolve(activity, activity.config)
    val density = activity.resources.displayMetrics.density

    val root = ThemedDialogUi.createDialogCard(activity, palette, density)
    root.addView(
        ThemedDialogUi.createTitle(activity, activity.getString(R.string.remove_metadata), palette, density),
    )

    val progressRow = LinearLayout(activity).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }
    val spinnerSize = ThemedDialogUi.dp(PROGRESS_SIZE_DP, density)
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
            activity.resources.getDimension(R.dimen.compact_dialog_body_medium_text_size),
        )
        layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
    }
    progressRow.addView(spinner)
    progressRow.addView(messageView)
    root.addView(progressRow)

    val handle = MetadataProgressDialogHandle(messageView)
    val builder = activity.getAlertDialogBuilder()
        .setView(root)
        .setCancelable(false)

    activity.setupTrackedDialogStuff(root, builder, cancelOnTouchOutside = false) { alertDialog ->
        root.normalizeCustomFontLineHeightRecursively()
        handle.dialog = alertDialog
        alertDialog.setCancelable(false)
        alertDialog.setCanceledOnTouchOutside(false)
        CompactDialogSizing.applyResponsiveWidth(activity = activity, dialog = alertDialog)
    }
    return handle
}

private fun createOptionCard(
    activity: Activity,
    palette: AppearancePalette,
    density: Float,
    title: String,
    description: String,
    onClick: () -> Unit,
): LinearLayout {
    val res = activity.resources
    val card = LinearLayout(activity).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(
            ThemedDialogUi.dp(OPTION_PADDING_H_DP, density),
            ThemedDialogUi.dp(OPTION_PADDING_V_DP, density),
            ThemedDialogUi.dp(OPTION_PADDING_H_DP, density),
            ThemedDialogUi.dp(OPTION_PADDING_V_DP, density),
        )
        background = createOptionCardBackground(palette, density)
        isClickable = true
        isFocusable = true
        contentDescription = "$title. $description"
        setOnClickListener { onClick() }
    }

    val textColumn = LinearLayout(activity).apply {
        orientation = LinearLayout.VERTICAL
        layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
    }
    val titleView = TextView(activity).apply {
        text = title
        setTextColor(palette.text)
        setTextSize(
            TypedValue.COMPLEX_UNIT_PX,
            res.getDimension(R.dimen.compact_dialog_choice_text_size),
        )
        setTypeface(typeface, Typeface.BOLD)
    }
    val descView = TextView(activity).apply {
        text = description
        includeFontPadding = false
        setTextColor(palette.secondary)
        setTextSize(
            TypedValue.COMPLEX_UNIT_PX,
            res.getDimension(R.dimen.compact_dialog_body_text_size),
        )
        setLineSpacing(0f, DESC_LINE_SPACING)
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
        ).apply {
            topMargin = ThemedDialogUi.dp(OPTION_DESC_TOP_MARGIN_DP, density)
        }
    }
    textColumn.addView(titleView)
    textColumn.addView(descView)

    val chevronSize = ThemedDialogUi.dp(CHEVRON_SIZE_DP, density)
    val chevron = AppCompatImageView(activity).apply {
        setImageResource(R.drawable.ic_settings_chevron)
        imageTintList = ColorStateList.valueOf(palette.primary)
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        layoutParams = LinearLayout.LayoutParams(chevronSize, chevronSize).apply {
            marginStart = ThemedDialogUi.dp(CHEVRON_MARGIN_START_DP, density)
        }
    }

    card.addView(textColumn)
    card.addView(chevron)
    return card
}

private fun createOptionCardBackground(palette: AppearancePalette, density: Float): Drawable {
    val isLight = AppearancePalette.isLightBackground(palette.background)
    val cornerRadiusPx = OPTION_CORNER_RADIUS_DP * density
    val fillBlend = if (isLight) OPTION_FILL_BLEND_LIGHT else OPTION_FILL_BLEND_DARK
    val fillColor = ColorUtils.blendARGB(palette.surface, palette.primary, fillBlend)
    val strokeColor = ColorUtils.blendARGB(palette.border, palette.primary, OPTION_BORDER_BLEND)
    val content = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = cornerRadiusPx
        setColor(fillColor)
        setStroke(ThemedDialogUi.dp(CARD_STROKE_DP, density).coerceAtLeast(1), strokeColor)
    }
    val rippleBlend = if (isLight) RIPPLE_BLEND_LIGHT else RIPPLE_BLEND_DARK
    val rippleColor = ColorUtils.blendARGB(palette.surface, palette.primary, rippleBlend)
    val mask = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = cornerRadiusPx
        setColor(Color.WHITE)
    }
    return RippleDrawable(ColorStateList.valueOf(rippleColor), content, mask)
}
