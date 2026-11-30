package org.fossify.gallery.extensions

import android.content.Context
import android.graphics.Paint
import android.graphics.Typeface
import android.os.SystemClock
import android.util.TypedValue
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.widget.TextViewCompat
import org.fossify.commons.extensions.toast
import org.fossify.commons.helpers.FONT_TYPE_SYSTEM_DEFAULT
import org.fossify.commons.helpers.FontHelper
import kotlin.math.roundToInt

private const val FONT_METRIC_SAMPLE_SIZE_SP = 16f
private const val MAX_NORMAL_LINE_HEIGHT_RATIO = 1.8f
private const val COMPACT_LINE_HEIGHT_FACTOR = 1.25f
private const val MIN_COMPACT_LINE_HEIGHT_SP = 14f
private const val MAX_COMPACT_LINE_HEIGHT_SP = 24f

/**
 * Re-applies the current app font to an already inflated view hierarchy.
 *
 * Commons applies fonts only while inflating views, so a screen that stays alive while the font
 * changes in Appearance keeps rendering the old typeface until it is recreated. The system font
 * is set explicitly because Commons' helper skips Typeface.DEFAULT.
 *
 * Fonts loaded from a user file are used verbatim (Typeface.createFromFile). Some files, notably
 * the Google Fonts build of Google Sans, carry vertical metrics far larger than their em size.
 * With default includeFontPadding this inflates every wrap_content TextView, so settings rows
 * become much taller than their minHeight. Such fonts get a bounded line height below.
 */
fun View.refreshFontRecursively() {
    val config = context.config
    val typeface = if (config.fontType == FONT_TYPE_SYSTEM_DEFAULT && config.fontName.isEmpty()) {
        Typeface.DEFAULT
    } else {
        FontHelper.getTypeface(context, config.fontType, config.fontName) ?: Typeface.DEFAULT
    }
    applyTypefaceRecursively(typeface)
    if (context.hasExcessiveFontLineHeight(typeface)) {
        normalizeLineHeightRecursively()
    }
}

private fun View.applyTypefaceRecursively(typeface: Typeface) {
    fun apply(view: View) {
        if (view is TextView) {
            val style = view.typeface?.style ?: Typeface.NORMAL
            view.setTypeface(typeface, style)
        }
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                apply(view.getChildAt(i))
            }
        }
    }
    apply(this)
}

private fun Context.hasExcessiveFontLineHeight(typeface: Typeface): Boolean {
    if (typeface == Typeface.DEFAULT || typeface == Typeface.MONOSPACE) return false
    val paint = Paint().apply {
        this.typeface = typeface
        textSize = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_SP,
            FONT_METRIC_SAMPLE_SIZE_SP,
            resources.displayMetrics,
        )
    }
    val metrics = paint.fontMetrics
    return (metrics.bottom - metrics.top) / paint.textSize > MAX_NORMAL_LINE_HEIGHT_RATIO
}

private fun View.normalizeLineHeightRecursively() {
    fun apply(view: View) {
        if (view is TextView && view.lineSpacingExtra == 0f && view.lineSpacingMultiplier == 1f) {
            view.includeFontPadding = false
            val minLineHeightPx = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP,
                MIN_COMPACT_LINE_HEIGHT_SP,
                resources.displayMetrics,
            ).roundToInt()
            val maxLineHeightPx = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP,
                MAX_COMPACT_LINE_HEIGHT_SP,
                resources.displayMetrics,
            ).roundToInt()
            val lineHeightPx = (view.textSize * COMPACT_LINE_HEIGHT_FACTOR)
                .roundToInt()
                .coerceIn(minLineHeightPx, maxLineHeightPx)
            TextViewCompat.setLineHeight(view, lineHeightPx)
        }
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                apply(view.getChildAt(i))
            }
        }
    }
    apply(this)
}

fun View.sendFakeClick(x: Float, y: Float) {
    val uptime = SystemClock.uptimeMillis()
    val event = MotionEvent.obtain(uptime, uptime, MotionEvent.ACTION_DOWN, x, y, 0)
    dispatchTouchEvent(event)
    event.action = MotionEvent.ACTION_UP
    dispatchTouchEvent(event)
}

fun View.showContentDescriptionOnLongClick() {
    setOnLongClickListener {
        val contentDescription = contentDescription
        if (contentDescription != null) {
            context.toast(contentDescription.toString())
        }
        true
    }
}
