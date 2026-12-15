package org.fossify.gallery.extensions

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.graphics.ColorUtils
import com.google.android.material.textfield.TextInputLayout
import org.fossify.gallery.R
import org.fossify.gallery.helpers.AppearanceManager
import org.fossify.gallery.helpers.CryptoManager
import org.fossify.gallery.views.VaultPasswordEditText

/** Themes the caret with the active palette's accent colour. */
fun TextView.applyThemedCursor() = applyThemedCursor(
    AppearanceManager.resolve(context, context.config).primary
)

/**
 * Replaces the library's green text cursor with one drawn in the active palette color.
 *
 * Android's Editor caches the cursor Drawable on first use (`loadCursorDrawable()` only assigns
 * when its field is null) and ignores later `setTextCursorDrawable()` calls. Recolouring the
 * Drawable TextView handed out is therefore the only reliable way to change an already-focused
 * field; replacing it only works before the first draw.
 */
// BlockedPrivateApi: the reflective fallback below runs only on API 26-28,
// where TextView has no public cursor drawable setter.
@SuppressLint("BlockedPrivateApi")
fun TextView.applyThemedCursor(color: Int) {
    val density = resources.displayMetrics.density
    fun newCursor() = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        setColor(color)
        setSize((2f * density).toInt().coerceAtLeast(1), 0)
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val current = textCursorDrawable
        if (current == null) {
            // No cached cursor yet: assign ours before Editor loads its default.
            textCursorDrawable = newCursor()
        } else {
            // Editor already holds this instance; mutate it so the cached draw follows the theme.
            current.mutate().setTint(color)
        }
    } else {
        // API 26-28 have no public setter; retain the legacy fallback.
        val cursor = newCursor()
        runCatching {
            val resField = TextView::class.java.getDeclaredField("mCursorDrawableRes")
            resField.isAccessible = true
            resField.setInt(this, 0)
        }
        val applied = runCatching {
            val editorField = TextView::class.java.getDeclaredField("mEditor")
            editorField.isAccessible = true
            val editor = editorField.get(this) ?: return@runCatching
            val cursorField = editor.javaClass.getDeclaredField("mCursorDrawable")
            cursorField.isAccessible = true
            cursorField.set(editor, arrayOf(cursor, cursor))
        }.isSuccess
        if (!applied) {
            runCatching {
                val field = TextView::class.java.getDeclaredField("mCursorDrawable")
                field.isAccessible = true
                field.set(this, arrayOf(cursor, cursor))
            }
        }
    }

    highlightColor = ColorUtils.setAlphaComponent(color, 60)
    applyThemedSelectionHandles(color)
    invalidate()
}

/**
 * Recolours the platform's native text-selection handles with [color] so they stay sleek while
 * matching the active palette instead of falling back to the library's green accent.
 */
fun TextView.applyThemedSelectionHandles(color: Int) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
    val tint = ColorStateList.valueOf(color)
    fun recolorOrFallback(
        existing: Drawable?,
        fallbackRes: Int,
        setter: (Drawable) -> Unit,
    ) {
        val drawable = existing?.mutate()
            ?: AppCompatResources.getDrawable(context, fallbackRes)?.mutate()
            ?: return
        drawable.setTintList(tint)
        setter(drawable)
    }
    recolorOrFallback(textSelectHandle, R.drawable.calypso_text_select_handle_middle) { setTextSelectHandle(it) }
    recolorOrFallback(textSelectHandleLeft, R.drawable.calypso_text_select_handle_left) { setTextSelectHandleLeft(it) }
    recolorOrFallback(textSelectHandleRight, R.drawable.calypso_text_select_handle_right) {
        setTextSelectHandleRight(it)
    }
}

/** Resolves the theme's text colour, matching [applyThemedCursor] in light and dark modes. */
fun TextView.themeTextColor(): Int = runCatching {
    val attrs = context.obtainStyledAttributes(intArrayOf(android.R.attr.textColorPrimary))
    val resolved = attrs.getColor(0, Color.WHITE)
    attrs.recycle()
    resolved
}.getOrDefault(Color.WHITE)

/**
 * Computes [imeOptions] with [EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING] set while the vault
 * session keys are unlocked in RAM, or cleared once the vault is locked.
 */
internal fun resolveVaultIncognitoImeOptions(currentImeOptions: Int, vaultUnlocked: Boolean): Int {
    return if (vaultUnlocked) {
        currentImeOptions or EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING
    } else {
        currentImeOptions and EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING.inv()
    }
}

/**
 * Enables incognito keyboard learning suppression (`IME_FLAG_NO_PERSONALIZED_LEARNING`) and
 * suppresses autofill on this [EditText] while the encrypted vault is unlocked, restoring default
 * IME/autofill behavior when locked.
 */
fun EditText.applyVaultIncognitoIme(vaultUnlocked: Boolean = CryptoManager.isVaultUnlocked) {
    val updatedOptions = resolveVaultIncognitoImeOptions(imeOptions, vaultUnlocked)
    if (imeOptions != updatedOptions) {
        imeOptions = updatedOptions
        if (hasFocus()) {
            val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            imm?.restartInput(this)
        }
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        importantForAutofill = if (vaultUnlocked) {
            View.IMPORTANT_FOR_AUTOFILL_NO
        } else {
            View.IMPORTANT_FOR_AUTOFILL_AUTO
        }
    }
}

/**
 * Applies the palette-aware caret to every EditText in a hierarchy, including Material
 * TextInputEditText fields whose TextInputLayout repaints the caret with colorControlActivated
 * on focus. Dialogs inflate their own window, so each one has to call this on its root view.
 */
fun View.applyPaletteCursors(context: Context) {
    val color = AppearanceManager.resolve(context, context.config).primary
    val vaultUnlocked = CryptoManager.isVaultUnlocked
    fun walk(view: View) {
        if (view is EditText) {
            view.applyThemedCursor(color)
            if (view !is VaultPasswordEditText) {
                view.applyVaultIncognitoIme(vaultUnlocked)
            }
            var ancestor = view.parent
            while (ancestor is View) {
                if (ancestor is TextInputLayout && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    ancestor.setCursorColor(ColorStateList.valueOf(color))
                }
                ancestor = ancestor.parent
            }
        }
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) {
                walk(view.getChildAt(index))
            }
        }
    }
    walk(this)
}
