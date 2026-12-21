package org.fossify.gallery.helpers

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.graphics.ColorUtils
import androidx.core.view.isVisible
import org.fossify.commons.activities.BaseSimpleActivity
import org.fossify.commons.extensions.beGone
import org.fossify.commons.extensions.beVisible
import org.fossify.commons.extensions.getAlertDialogBuilder
import org.fossify.gallery.extensions.setupTrackedDialogStuff
import org.fossify.gallery.R
import org.fossify.gallery.extensions.config
import org.fossify.gallery.extensions.normalizeCustomFontLineHeightRecursively
import org.fossify.gallery.helpers.applyScreenCapturePolicy

private const val CARD_CORNER_DP = 18f
private const val BOX_CORNER_DP = 11f
private const val PILL_CORNER_DP = 999f
private const val DANGER_BG_BLEND = 0.12f
private const val DANGER_BORDER_BLEND = 0.30f
private const val INFO_BG_BLEND = 0.14f
private const val RIPPLE_ALPHA = 0x1F
private const val DISABLED_ALPHA = 0.45f
private const val DASH_WIDTH_DP = 5f
private const val DASH_GAP_DP = 4f
private const val INFO_BTN_DP = 36f
private const val ICON_SIZE_DP = 17f
private const val NOTE_INDENT_DP = 28f
private const val STROKE_DP = 1f
private const val SELECTED_STROKE_DP = 1.5f
private const val PAD_XL_DP = 18f
private const val PAD_LG_DP = 16f
private const val PAD_MD_DP = 14f
private const val PAD_BOX_H_DP = 12f
private const val PAD_BOX_V_DP = 11f
private const val PAD_SM_DP = 10f
private const val PAD_XS_DP = 8f
private const val PAD_6_DP = 6f
private const val PAD_4_DP = 4f
private const val PAD_3_DP = 3f
private const val PAD_2_DP = 2f
private const val TEXT_TITLE_SP = 16.5f
private const val TEXT_BODY_SP = 12.5f
private const val TEXT_ACTION_TITLE_SP = 13f
private const val TEXT_ACTION_SUB_SP = 11.5f

/**
 * View-building helpers for [org.fossify.gallery.dialogs.VaultKeyfileModalDialog], keeping the
 * dialog file focused on modal orchestration and well within `AGENTS.md` line limits.
 */
internal class VaultKeyfileModalViewBuilder(val activity: BaseSimpleActivity) {
    val palette: AppearancePalette = AppearanceManager.resolve(activity, activity.config)
    private val density = activity.resources.displayMetrics.density
    var dialog: AlertDialog? = null
    private var actionDispatched = false

    companion object {
        const val DISABLED_ALPHA = 0.45f
    }

    fun dp(value: Float): Int = (value * density).toInt()

    fun dismiss() {
        actionDispatched = true
        dialog?.dismiss()
    }

    fun show(content: LinearLayout, onCancel: () -> Unit) {
        val scroll = ScrollView(activity).apply {
            isFillViewport = true
            addView(content)
        }
        val builder = activity.getAlertDialogBuilder()
            .setView(scroll)
            .setCancelable(true)
        activity.setupTrackedDialogStuff(scroll, builder) { alertDialog ->
            // After setupDialogStuff applied the user font: bounds modal boxes/buttons.
            scroll.normalizeCustomFontLineHeightRecursively()
            alertDialog.applyScreenCapturePolicy()
            dialog = alertDialog
            // Keyfile modals must not close on a tap outside the card; the user
            // exits via the back button or an explicit footer/action button.
            alertDialog.setCanceledOnTouchOutside(false)
            var cancelDispatched = false
            fun dispatchCancelOnce() {
                if (!actionDispatched && !cancelDispatched) {
                    cancelDispatched = true
                    onCancel()
                }
            }
            alertDialog.setOnCancelListener { dispatchCancelOnce() }
            alertDialog.setOnDismissListener { dispatchCancelOnce() }
            CompactDialogSizing.applyResponsiveWidth(activity, alertDialog)
        }
    }

    fun buildRoot(title: String): LinearLayout {
        return LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(PAD_XL_DP), dp(PAD_XL_DP), dp(PAD_XL_DP), dp(PAD_MD_DP))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(CARD_CORNER_DP).toFloat()
                setColor(palette.background)
                setStroke(dp(STROKE_DP).coerceAtLeast(1), palette.border)
            }
            addView(
                TextView(activity).apply {
                    text = title
                    textSize = TEXT_TITLE_SP
                    setTypeface(typeface, Typeface.BOLD)
                    setTextColor(palette.text)
                    setPadding(0, 0, 0, dp(PAD_SM_DP))
                }
            )
        }
    }

    fun buildDangerBox(): LinearLayout {
        val danger = SettingsCardUi.dangerColor(palette)
        return LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(PAD_BOX_H_DP), dp(PAD_BOX_V_DP), dp(PAD_BOX_H_DP), dp(PAD_BOX_V_DP))
            layoutParams = modalMarginBottomParams(dp(PAD_BOX_H_DP))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(BOX_CORNER_DP).toFloat()
                setColor(ColorUtils.blendARGB(palette.surface, danger, DANGER_BG_BLEND))
                setStroke(
                    dp(STROKE_DP).coerceAtLeast(1),
                    ColorUtils.blendARGB(palette.surface, danger, DANGER_BORDER_BLEND)
                )
            }
            addView(
                TextView(activity).apply {
                    text = activity.getString(R.string.vault_keyfile_loss_warning_title)
                    textSize = TEXT_BODY_SP
                    setTypeface(typeface, Typeface.BOLD)
                    setTextColor(danger)
                    setPadding(0, 0, 0, dp(PAD_4_DP))
                }
            )
            addView(
                TextView(activity).apply {
                    text = activity.getString(R.string.vault_keyfile_loss_warning_body)
                    textSize = TEXT_ACTION_SUB_SP
                    setTextColor(palette.text)
                }
            )
        }
    }

    fun buildCurrentInfoBox(title: String, path: String, note: String?): LinearLayout {
        return LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.TOP
            setPadding(dp(PAD_BOX_H_DP), dp(PAD_BOX_V_DP), dp(PAD_BOX_H_DP), dp(PAD_BOX_V_DP))
            layoutParams = modalMarginBottomParams(dp(PAD_BOX_H_DP))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(BOX_CORNER_DP).toFloat()
                setColor(ColorUtils.blendARGB(palette.surface, palette.primary, INFO_BG_BLEND))
                setStroke(dp(STROKE_DP).coerceAtLeast(1), palette.border)
            }
            addView(
                ImageView(activity).apply {
                    setImageResource(R.drawable.ic_vault_key_vector)
                    imageTintList = ColorStateList.valueOf(palette.primary)
                    layoutParams = LinearLayout.LayoutParams(dp(ICON_SIZE_DP), dp(ICON_SIZE_DP)).apply {
                        marginEnd = dp(PAD_SM_DP)
                        topMargin = dp(PAD_2_DP)
                    }
                }
            )
            addView(buildCurrentInfoColumn(this@VaultKeyfileModalViewBuilder, title, path, note))
        }
    }

    fun buildKeepOptionButton(title: String, sub: String, onClick: () -> Unit): LinearLayout {
        val content = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(BOX_CORNER_DP).toFloat()
            setColor(ColorUtils.blendARGB(palette.surface, palette.primary, INFO_BG_BLEND))
            setStroke(dp(SELECTED_STROKE_DP).coerceAtLeast(1), palette.primary)
        }
        return modalBuildCardContainer(this, content, onClick).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(
                ImageView(activity).apply {
                    setImageResource(R.drawable.ic_check_slim)
                    imageTintList = ColorStateList.valueOf(palette.primary)
                    layoutParams = LinearLayout.LayoutParams(dp(ICON_SIZE_DP), dp(ICON_SIZE_DP)).apply {
                        marginEnd = dp(PAD_SM_DP)
                    }
                }
            )
            addView(modalTitleSubColumn(this@VaultKeyfileModalViewBuilder, title, sub, inHorizontalParent = true))
        }
    }

    fun buildActionButton(title: String, sub: String, onClick: () -> Unit): LinearLayout {
        val content = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(BOX_CORNER_DP).toFloat()
            setColor(palette.surface)
            setStroke(dp(STROKE_DP).coerceAtLeast(1), palette.border)
        }
        return modalBuildCardContainer(this, content, onClick).apply {
            addView(modalTitleSubColumn(this@VaultKeyfileModalViewBuilder, title, sub))
        }
    }

    fun buildRemoveButton(title: String, sub: String, onClick: () -> Unit): LinearLayout {
        val content = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(BOX_CORNER_DP).toFloat()
            setColor(palette.surface)
            setStroke(
                dp(STROKE_DP).coerceAtLeast(1),
                palette.border,
                dp(DASH_WIDTH_DP).toFloat(),
                dp(DASH_GAP_DP).toFloat()
            )
        }
        return modalBuildCardContainer(this, content, onClick).apply {
            gravity = Gravity.CENTER_HORIZONTAL
            addView(
                TextView(activity).apply {
                    text = title
                    textSize = TEXT_ACTION_TITLE_SP
                    setTypeface(typeface, Typeface.BOLD)
                    setTextColor(palette.secondary)
                    gravity = Gravity.CENTER
                }
            )
            addView(
                TextView(activity).apply {
                    text = sub
                    textSize = TEXT_ACTION_SUB_SP
                    setTextColor(palette.secondary)
                    gravity = Gravity.CENTER
                    setPadding(0, dp(PAD_2_DP), 0, 0)
                }
            )
        }
    }

    fun buildRememberRow(
        label: String,
        initialChecked: Boolean,
        noteRes: Int = R.string.vault_keyfile_remember_security_note,
        onToggle: (Boolean) -> Unit
    ): Pair<LinearLayout, CheckBox> {
        val wrapper = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = modalMarginBottomParams(dp(PAD_6_DP))
        }
        val noteView = TextView(activity).apply {
            text = activity.getString(noteRes)
            textSize = TEXT_ACTION_SUB_SP
            setTextColor(palette.secondary)
            setPadding(dp(NOTE_INDENT_DP), 0, dp(PAD_4_DP), dp(PAD_6_DP))
            beGone()
        }
        val checkBox = CheckBox(activity).apply {
            text = label
            isChecked = initialChecked
            textSize = TEXT_BODY_SP
            setTextColor(palette.text)
            buttonTintList = ColorStateList.valueOf(palette.primary)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            setOnCheckedChangeListener { _, isChecked -> onToggle(isChecked) }
        }
        val infoBtn = ImageButton(activity).apply {
            setImageResource(org.fossify.commons.R.drawable.ic_info_vector)
            imageTintList = ColorStateList.valueOf(palette.secondary)
            background = null
            contentDescription = activity.getString(R.string.vault_keyfile_remember_note_toggle_desc)
            val size = dp(INFO_BTN_DP)
            layoutParams = LinearLayout.LayoutParams(size, size)
            setOnClickListener {
                if (noteView.isVisible) noteView.beGone() else noteView.beVisible()
            }
        }
        val row = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(checkBox)
            addView(infoBtn)
        }
        wrapper.addView(row)
        wrapper.addView(noteView)
        return wrapper to checkBox
    }
}

internal object VaultKeyfileModalFooters {
    fun buildDivider(ctx: VaultKeyfileModalViewBuilder): View {
        return View(ctx.activity).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ctx.dp(STROKE_DP).coerceAtLeast(1)
            ).apply {
                topMargin = ctx.dp(PAD_6_DP)
                bottomMargin = ctx.dp(PAD_SM_DP)
            }
            setBackgroundColor(ctx.palette.border)
        }
    }

    fun buildHintText(ctx: VaultKeyfileModalViewBuilder, hint: String): TextView {
        return TextView(ctx.activity).apply {
            text = hint
            textSize = TEXT_BODY_SP
            setTextColor(ctx.palette.secondary)
            setPadding(ctx.dp(PAD_2_DP), 0, ctx.dp(PAD_2_DP), ctx.dp(PAD_BOX_H_DP))
        }
    }

    fun buildSinglePlainFooter(
        ctx: VaultKeyfileModalViewBuilder,
        label: String,
        onClick: () -> Unit
    ): LinearLayout {
        return modalFooterContainer(ctx, Gravity.END).apply {
            addView(modalPlainFooterButton(ctx, label, onClick))
        }
    }

    fun buildChangeFooter(
        ctx: VaultKeyfileModalViewBuilder,
        statusText: String,
        cancelText: String,
        onCancel: () -> Unit
    ): LinearLayout {
        return modalFooterContainer(ctx, Gravity.CENTER_VERTICAL).apply {
            addView(
                TextView(ctx.activity).apply {
                    text = statusText
                    textSize = TEXT_ACTION_SUB_SP
                    setTextColor(ctx.palette.secondary)
                    maxLines = 2
                    ellipsize = TextUtils.TruncateAt.END
                    layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                        marginEnd = ctx.dp(PAD_XS_DP)
                    }
                }
            )
            addView(modalPlainFooterButton(ctx, cancelText, onCancel))
        }
    }

    fun buildManageFooter(
        ctx: VaultKeyfileModalViewBuilder,
        cancelText: String,
        doneBtn: TextView,
        doneText: String,
        onCancel: () -> Unit,
        onDone: () -> Unit
    ): LinearLayout {
        doneBtn.apply {
            text = doneText
            gravity = Gravity.CENTER
            includeFontPadding = false
            textSize = TEXT_BODY_SP
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(ctx.palette.onPrimary)
            setPadding(ctx.dp(PAD_LG_DP), ctx.dp(PAD_XS_DP), ctx.dp(PAD_LG_DP), ctx.dp(PAD_XS_DP))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = ctx.dp(PILL_CORNER_DP).toFloat()
                setColor(ctx.palette.primary)
            }
            isEnabled = false
            alpha = VaultKeyfileModalViewBuilder.DISABLED_ALPHA
            setOnClickListener { onDone() }
        }
        return modalFooterContainer(ctx, Gravity.END or Gravity.CENTER_VERTICAL).apply {
            addView(
                modalPlainFooterButton(ctx, cancelText, onCancel).apply {
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply { marginEnd = ctx.dp(PAD_XS_DP) }
                }
            )
            addView(doneBtn)
        }
    }
}

private fun buildCurrentInfoColumn(
    ctx: VaultKeyfileModalViewBuilder,
    title: String,
    path: String,
    note: String?
): LinearLayout {
    val activity = ctx.activity
    val palette = ctx.palette
    return LinearLayout(activity).apply {
        orientation = LinearLayout.VERTICAL
        layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        addView(
            TextView(activity).apply {
                text = title
                textSize = TEXT_BODY_SP
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(palette.text)
            }
        )
        addView(
            TextView(activity).apply {
                text = path
                textSize = TEXT_ACTION_SUB_SP
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(palette.text)
                setPadding(0, ctx.dp(PAD_2_DP), 0, 0)
            }
        )
        if (!note.isNullOrBlank()) {
            addView(
                TextView(activity).apply {
                    text = note
                    textSize = TEXT_ACTION_SUB_SP
                    setTextColor(palette.secondary)
                    setPadding(0, ctx.dp(PAD_3_DP), 0, 0)
                }
            )
        }
    }
}

private fun modalBuildCardContainer(
    ctx: VaultKeyfileModalViewBuilder,
    content: GradientDrawable,
    onClick: () -> Unit
): LinearLayout {
    val ripple = ColorStateList.valueOf(ColorUtils.setAlphaComponent(ctx.palette.text, RIPPLE_ALPHA))
    val mask = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = ctx.dp(BOX_CORNER_DP).toFloat()
        setColor(Color.WHITE)
    }
    return LinearLayout(ctx.activity).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(ctx.dp(PAD_BOX_H_DP), ctx.dp(PAD_BOX_V_DP), ctx.dp(PAD_BOX_H_DP), ctx.dp(PAD_BOX_V_DP))
        layoutParams = modalMarginBottomParams(ctx.dp(PAD_XS_DP))
        background = RippleDrawable(ripple, content, mask)
        isClickable = true
        isFocusable = true
        setOnClickListener { onClick() }
    }
}

private fun modalTitleSubColumn(
    ctx: VaultKeyfileModalViewBuilder,
    title: String,
    sub: String,
    inHorizontalParent: Boolean = false
): LinearLayout {
    val activity = ctx.activity
    val palette = ctx.palette
    return LinearLayout(activity).apply {
        orientation = LinearLayout.VERTICAL
        layoutParams = if (inHorizontalParent) {
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        } else {
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
        addView(
            TextView(activity).apply {
                text = title
                textSize = TEXT_ACTION_TITLE_SP
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(palette.text)
            }
        )
        addView(
            TextView(activity).apply {
                text = sub
                textSize = TEXT_ACTION_SUB_SP
                setTextColor(palette.secondary)
                setPadding(0, ctx.dp(PAD_2_DP), 0, 0)
            }
        )
    }
}

private fun modalFooterContainer(ctx: VaultKeyfileModalViewBuilder, gravityFlags: Int): LinearLayout {
    return LinearLayout(ctx.activity).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = gravityFlags
        setPadding(0, ctx.dp(PAD_SM_DP), 0, 0)
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = ctx.dp(PAD_4_DP) }
    }
}

private fun modalPlainFooterButton(
    ctx: VaultKeyfileModalViewBuilder,
    label: String,
    onClick: () -> Unit
): TextView {
    return TextView(ctx.activity).apply {
        text = label
        gravity = Gravity.CENTER
        includeFontPadding = false
        textSize = TEXT_BODY_SP
        setTypeface(typeface, Typeface.BOLD)
        setTextColor(ctx.palette.primary)
        setPadding(ctx.dp(PAD_BOX_H_DP), ctx.dp(PAD_XS_DP), ctx.dp(PAD_BOX_H_DP), ctx.dp(PAD_XS_DP))
        setOnClickListener { onClick() }
    }
}

private fun modalMarginBottomParams(bottomPx: Int): LinearLayout.LayoutParams {
    return LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.WRAP_CONTENT
    ).apply { bottomMargin = bottomPx }
}
