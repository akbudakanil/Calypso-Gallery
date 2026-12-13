package org.fossify.gallery.helpers

import android.app.Activity
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import org.fossify.gallery.R

/**
 * Shared view primitives for compact [AppearancePalette]-themed dialogs so card surfaces,
 * titles, scrollable bodies, and action buttons render consistently without Commons' green tint.
 */
internal object ThemedDialogUi {
    private const val CARD_STROKE_DP = 1f
    private const val TITLE_BOTTOM_MARGIN_DP = 14f
    private const val ACTIONS_TOP_MARGIN_DP = 16f
    private const val ACTION_PADDING_H_DP = 14f
    private const val ACTION_PADDING_V_DP = 8f
    private const val ACTION_FILLED_PADDING_H_DP = 16f
    private const val PILL_RADIUS_DP = 999f
    private const val RIPPLE_BLEND_LIGHT = 0.14f
    private const val RIPPLE_BLEND_DARK = 0.22f
    private const val FILLED_RIPPLE_ALPHA = 48

    fun dp(value: Float, density: Float): Int = (value * density).toInt()

    fun createDialogCard(
        activity: Activity,
        palette: AppearancePalette,
        density: Float,
    ): LinearLayout {
        val res = activity.resources
        return LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(
                res.getDimensionPixelSize(R.dimen.compact_dialog_padding),
                res.getDimensionPixelSize(R.dimen.compact_dialog_padding_top),
                res.getDimensionPixelSize(R.dimen.compact_dialog_padding),
                res.getDimensionPixelSize(R.dimen.compact_dialog_padding_bottom),
            )
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = res.getDimension(R.dimen.compact_dialog_corner_radius)
                setColor(palette.surface)
                setStroke(dp(CARD_STROKE_DP, density).coerceAtLeast(1), palette.border)
            }
        }
    }

    fun createTitle(
        activity: Activity,
        text: String,
        palette: AppearancePalette,
        density: Float,
    ): TextView = TextView(activity).apply {
        this.text = text
        includeFontPadding = false
        setTextColor(palette.text)
        setTextSize(
            TypedValue.COMPLEX_UNIT_PX,
            activity.resources.getDimension(R.dimen.compact_dialog_title_text_size),
        )
        setTypeface(typeface, Typeface.BOLD)
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
        ).apply {
            bottomMargin = dp(TITLE_BOTTOM_MARGIN_DP, density)
        }
    }

    fun createActionsRow(activity: Activity, density: Float): LinearLayout =
        LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply {
                topMargin = dp(ACTIONS_TOP_MARGIN_DP, density)
            }
        }

    fun createTextActionButton(
        activity: Activity,
        palette: AppearancePalette,
        density: Float,
        label: String,
        onClick: () -> Unit,
    ): TextView {
        val isLight = AppearancePalette.isLightBackground(palette.background)
        val rippleBlend = if (isLight) RIPPLE_BLEND_LIGHT else RIPPLE_BLEND_DARK
        val rippleColor = ColorUtils.blendARGB(palette.surface, palette.primary, rippleBlend)
        val mask = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = PILL_RADIUS_DP * density
            setColor(Color.WHITE)
        }
        return TextView(activity).apply {
            text = label
            gravity = Gravity.CENTER
            includeFontPadding = false
            setTextColor(palette.primary)
            setTextSize(
                TypedValue.COMPLEX_UNIT_PX,
                activity.resources.getDimension(R.dimen.compact_dialog_action_medium_text_size),
            )
            setTypeface(typeface, Typeface.BOLD)
            setPadding(
                dp(ACTION_PADDING_H_DP, density),
                dp(ACTION_PADDING_V_DP, density),
                dp(ACTION_PADDING_H_DP, density),
                dp(ACTION_PADDING_V_DP, density),
            )
            background = RippleDrawable(ColorStateList.valueOf(rippleColor), null, mask)
            isClickable = true
            isFocusable = true
            setOnClickListener { onClick() }
        }
    }

    fun createFilledActionButton(
        activity: Activity,
        palette: AppearancePalette,
        density: Float,
        label: String,
        onClick: () -> Unit,
    ): TextView {
        val fill = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = PILL_RADIUS_DP * density
            setColor(palette.primary)
        }
        val mask = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = PILL_RADIUS_DP * density
            setColor(Color.WHITE)
        }
        val rippleColor = ColorUtils.setAlphaComponent(palette.onPrimary, FILLED_RIPPLE_ALPHA)
        return TextView(activity).apply {
            text = label
            gravity = Gravity.CENTER
            includeFontPadding = false
            setTextColor(palette.onPrimary)
            setTextSize(
                TypedValue.COMPLEX_UNIT_PX,
                activity.resources.getDimension(R.dimen.compact_dialog_action_medium_text_size),
            )
            setTypeface(typeface, Typeface.BOLD)
            setPadding(
                dp(ACTION_FILLED_PADDING_H_DP, density),
                dp(ACTION_PADDING_V_DP, density),
                dp(ACTION_FILLED_PADDING_H_DP, density),
                dp(ACTION_PADDING_V_DP, density),
            )
            background = RippleDrawable(ColorStateList.valueOf(rippleColor), fill, mask)
            isClickable = true
            isFocusable = true
            setOnClickListener { onClick() }
        }
    }

    fun createScrollWrapper(activity: Activity, child: View): ScrollView =
        ScrollView(activity).apply {
            isVerticalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
            addView(
                child,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                ),
            )
        }

    fun clampScrollViewHeight(activity: Activity, scrollView: ScrollView, dimenRes: Int) {
        scrollView.layoutParams.height = ViewGroup.LayoutParams.WRAP_CONTENT
        scrollView.requestLayout()
        scrollView.post {
            val maxHeight = CompactDialogSizing.resolveScrollMaxHeightPx(activity, dimenRes)
            if (scrollView.height > maxHeight) {
                scrollView.layoutParams.height = maxHeight
                scrollView.requestLayout()
            }
        }
    }
}
