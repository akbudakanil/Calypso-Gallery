package org.fossify.gallery.extensions

import android.graphics.Typeface
import android.os.SystemClock
import android.util.TypedValue
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.widget.TextViewCompat
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.textfield.TextInputLayout
import org.fossify.commons.dialogs.FilePickerDialog
import org.fossify.commons.extensions.toast
import org.fossify.commons.helpers.FONT_TYPE_CUSTOM
import org.fossify.commons.helpers.FONT_TYPE_SYSTEM_DEFAULT
import org.fossify.commons.helpers.FontHelper
import org.fossify.commons.views.Breadcrumbs
import kotlin.math.roundToInt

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
 * become much taller than their minHeight. Every custom font therefore gets a bounded line height
 * below; system and monospace fonts keep their natural metrics.
 */
fun View.refreshFontRecursively() {
    val config = context.config
    val isCustomFont = config.fontType == FONT_TYPE_CUSTOM && config.fontName.isNotEmpty()
    val typeface = if (config.fontType == FONT_TYPE_SYSTEM_DEFAULT && config.fontName.isEmpty()) {
        Typeface.DEFAULT
    } else {
        FontHelper.getTypeface(context, config.fontType, config.fontName) ?: Typeface.DEFAULT
    }
    applyTypefaceRecursively(typeface)
    if (isCustomFont) {
        normalizeLineHeightRecursively()
    }
}

/**
 * Bounds line height for a user-loaded custom font without touching any typeface.
 *
 * Vault credential screens take their typefaces from Fossify Commons at inflation time, so
 * re-applying the font here (as [refreshFontRecursively] does on long-lived screens) would
 * stomp the layout's deliberate `sans-serif-medium` on the biometric/keyfile controls. This
 * helper only normalizes metrics, covering the two cases the layout's
 * `includeFontPadding="false"` + `android:lineHeight` cannot: API 26-27 (where the XML
 * attribute is ignored) and labels created in code such as tab texts. `TextInputLayout`
 * subtrees are skipped because Material measures the hint and cursor from its child fields.
 */
fun View.normalizeCustomFontLineHeightRecursively() {
    val config = context.config
    if (config.fontType == FONT_TYPE_CUSTOM && config.fontName.isNotEmpty()) {
        normalizeLineHeightRecursively(skipTextInputLayout = true)
    }
}

/**
 * Normalizes custom-font vertical metrics inside Fossify Commons' [FilePickerDialog], including
 * dynamically added breadcrumb pills (e.g. "Internal") and RecyclerView folder rows.
 */
fun FilePickerDialog.normalizeCustomFontMetrics(): FilePickerDialog {
    val alertDialog = runCatching {
        val dialogField = FilePickerDialog::class.java.getDeclaredField("mDialog")
        dialogField.isAccessible = true
        dialogField.get(this) as? AlertDialog
    }.getOrNull() ?: return this

    val config = alertDialog.context.config
    if (config.fontType != FONT_TYPE_CUSTOM || config.fontName.isEmpty()) {
        return this
    }
    val decorView = alertDialog.window?.decorView ?: return this
    decorView.installDynamicCustomFontNormalizer()
    return this
}

private fun View.installDynamicCustomFontNormalizer() {
    normalizeCustomFontLineHeightRecursively()
    fun attachListeners(view: View) {
        if (view is RecyclerView) {
            view.addOnChildAttachStateChangeListener(object : RecyclerView.OnChildAttachStateChangeListener {
                override fun onChildViewAttachedToWindow(child: View) {
                    child.normalizeCustomFontLineHeightRecursively()
                }

                override fun onChildViewDetachedFromWindow(child: View) = Unit
            })
        } else if (view is Breadcrumbs) {
            for (i in 0 until view.childCount) {
                val inner = view.getChildAt(i) as? ViewGroup ?: continue
                inner.setOnHierarchyChangeListener(object : ViewGroup.OnHierarchyChangeListener {
                    override fun onChildViewAdded(parent: View?, child: View?) {
                        child?.normalizeCustomFontLineHeightRecursively()
                        child?.post { child.normalizeCustomFontLineHeightRecursively() }
                    }

                    override fun onChildViewRemoved(parent: View?, child: View?) = Unit
                })
            }
        }
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                attachListeners(view.getChildAt(i))
            }
        }
    }
    attachListeners(this)
    post { normalizeCustomFontLineHeightRecursively() }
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

/**
 * Bounds a single [TextView]'s line height for a user-loaded custom font, re-deriving it from the
 * typeface the view currently renders with.
 *
 * RecyclerView rows are inflated and recycled after the activity-level
 * [refreshFontRecursively] pass has already run (which only reaches holders attached at that
 * moment), so a one-shot hierarchy walk misses them: their inflated line height — derived from
 * the inflation-time font, or the XML default on API 26-27 where `android:lineHeight` is ignored
 * — lets oversized custom-font metrics push glyphs out of fixed-height badges such as the video
 * duration pill. Adapters call this on every bind; re-setting the same line height is a no-op in
 * [TextView], so repeated binds stay cheap.
 */
fun TextView.normalizeCustomFontLineHeight() {
    val config = context.config
    if (config.fontType != FONT_TYPE_CUSTOM || config.fontName.isEmpty()) {
        return
    }
    includeFontPadding = false
    setBoundedCustomFontLineHeight()
}

private fun TextView.setBoundedCustomFontLineHeight() {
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
    val lineHeightPx = (textSize * COMPACT_LINE_HEIGHT_FACTOR)
        .roundToInt()
        .coerceIn(minLineHeightPx, maxLineHeightPx)
    TextViewCompat.setLineHeight(this, lineHeightPx)
}

private fun View.normalizeLineHeightRecursively(skipTextInputLayout: Boolean = false) {
    fun apply(view: View) {
        if (skipTextInputLayout && (view is TextInputLayout || view is EditText)) {
            return
        }
        if (view is TextView) {
            // Always disable font padding for custom fonts: with lineSpacingMultiplier > 1,
            // Android's StaticLayout includes fm.top on line 0 only, multiplying (ascent - top)
            // into extra space between line 1 and line 2; on CheckBox/RadioButton it also shifts
            // the label vertically off-center from the control icon.
            view.includeFontPadding = false
            if (view.lineSpacingExtra == 0f && view.lineSpacingMultiplier == 1f) {
                view.setBoundedCustomFontLineHeight()
            }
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
