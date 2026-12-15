package org.fossify.gallery.views

import android.content.Context
import android.os.Bundle
import android.util.AttributeSet
import android.view.ActionMode
import android.view.ContextMenu
import android.view.DragEvent
import android.view.KeyEvent
import android.view.Menu
import android.view.MenuItem
import android.view.accessibility.AccessibilityNodeInfo
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.view.textclassifier.TextClassifier
import androidx.core.view.ViewCompat
import com.google.android.material.textfield.TextInputEditText
import org.fossify.gallery.extensions.applyThemedSelectionHandles
import org.fossify.gallery.extensions.themeTextColor

/**
 * Hardened password field for vault credentials.
 *
 * Allows pasting from password managers (long-press Paste, keyboard clipboard strip, Ctrl+V,
 * hardware Paste key) while disabling selection ranges, copy/cut/share, drag-and-drop,
 * non-text content insertion, autofill/text-assist menus, and IME extract UI / personalized
 * learning.
 */
class VaultPasswordEditText : TextInputEditText {

    constructor(context: Context) : super(context) {
        hardenClipboardAndSelection()
    }

    constructor(context: Context, attrs: AttributeSet?) : super(context, attrs) {
        hardenClipboardAndSelection()
    }

    constructor(context: Context, attrs: AttributeSet?, defStyleAttr: Int) : super(
        context,
        attrs,
        defStyleAttr,
    ) {
        hardenClipboardAndSelection()
    }

    private fun hardenClipboardAndSelection() {
        isLongClickable = true
        // No text selection UI (handles, magnifier) in a credential field. The theme's
        // textSelectHandle drawables otherwise show up as a green handle when a character
        // is selected, even though the caret itself is tinted correctly.
        setTextIsSelectable(false)
        applyThemedSelectionHandles(themeTextColor())
        customSelectionActionModeCallback = NO_OP_ACTION_MODE_CALLBACK
        customInsertionActionModeCallback = PASTE_ONLY_ACTION_MODE_CALLBACK
        setTextClassifier(TextClassifier.NO_OP)
        ViewCompat.setOnReceiveContentListener(this, BLOCKED_RECEIVE_MIME_TYPES) { _, _ -> null }
    }

    override fun isSuggestionsEnabled(): Boolean = false

    override fun onCreateContextMenu(menu: ContextMenu?) = Unit

    override fun onDragEvent(event: DragEvent?): Boolean = false

    override fun onTextContextMenuItem(id: Int): Boolean {
        return if (id in BLOCKED_CONTEXT_MENU_IDS) true else super.onTextContextMenuItem(id)
    }

    override fun onKeyShortcut(keyCode: Int, event: KeyEvent): Boolean {
        val isCtrlShortcut = event.isCtrlPressed && keyCode in BLOCKED_CTRL_KEYCODES
        if (isCtrlShortcut || keyCode in DEDICATED_CLIPBOARD_KEYCODES) {
            return true
        }
        return super.onKeyShortcut(keyCode, event)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode in DEDICATED_CLIPBOARD_KEYCODES) {
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onSelectionChanged(selStart: Int, selEnd: Int) {
        val currentText = text
        if (currentText != null && selStart != selEnd) {
            setSelection(selEnd.coerceIn(0, currentText.length))
            return
        }
        super.onSelectionChanged(selStart, selEnd)
    }

    override fun onCreateInputConnection(outAttrs: EditorInfo): InputConnection? {
        val connection = super.onCreateInputConnection(outAttrs)
        outAttrs.imeOptions = outAttrs.imeOptions or
            EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING or
            EditorInfo.IME_FLAG_NO_EXTRACT_UI
        return connection
    }

    override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        info.removeAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_COPY)
        info.removeAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_CUT)
        info.removeAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_SELECTION)
    }

    override fun performAccessibilityAction(action: Int, arguments: Bundle?): Boolean {
        if (action in BLOCKED_ACCESSIBILITY_ACTIONS) {
            return false
        }
        return super.performAccessibilityAction(action, arguments)
    }

    internal companion object {
        // Keep plain-text paste (e.g. keyboard clipboard suggestions) working while dropping
        // non-text payloads.
        val BLOCKED_RECEIVE_MIME_TYPES = arrayOf(
            "image/*",
            "video/*",
            "audio/*",
            "application/*",
        )

        val ALLOWED_INSERTION_MENU_IDS = setOf(
            android.R.id.paste,
            android.R.id.pasteAsPlainText,
        )

        private fun filterPasteOnlyMenu(menu: Menu?): Boolean {
            if (menu == null) return false
            for (index in menu.size() - 1 downTo 0) {
                val itemId = menu.getItem(index).itemId
                if (itemId !in ALLOWED_INSERTION_MENU_IDS) {
                    menu.removeItem(itemId)
                }
            }
            return menu.size() > 0
        }

        val NO_OP_ACTION_MODE_CALLBACK = object : ActionMode.Callback2() {
            override fun onCreateActionMode(mode: ActionMode?, menu: Menu?): Boolean = false
            override fun onPrepareActionMode(mode: ActionMode?, menu: Menu?): Boolean = false
            override fun onActionItemClicked(mode: ActionMode?, item: MenuItem?): Boolean = false
            override fun onDestroyActionMode(mode: ActionMode?) = Unit
        }

        val PASTE_ONLY_ACTION_MODE_CALLBACK = object : ActionMode.Callback2() {
            override fun onCreateActionMode(mode: ActionMode?, menu: Menu?): Boolean =
                filterPasteOnlyMenu(menu)

            override fun onPrepareActionMode(mode: ActionMode?, menu: Menu?): Boolean =
                filterPasteOnlyMenu(menu)

            override fun onActionItemClicked(mode: ActionMode?, item: MenuItem?): Boolean = false
            override fun onDestroyActionMode(mode: ActionMode?) = Unit
        }

        val BLOCKED_CONTEXT_MENU_IDS = setOf(
            android.R.id.cut,
            android.R.id.copy,
            android.R.id.copyUrl,
            android.R.id.shareText,
            android.R.id.selectAll,
            android.R.id.startSelectingText,
            android.R.id.stopSelectingText,
            android.R.id.textAssist,
            android.R.id.autofill,
        )

        val BLOCKED_CTRL_KEYCODES = setOf(
            KeyEvent.KEYCODE_C,
            KeyEvent.KEYCODE_X,
            KeyEvent.KEYCODE_A,
        )

        val DEDICATED_CLIPBOARD_KEYCODES = setOf(
            KeyEvent.KEYCODE_COPY,
            KeyEvent.KEYCODE_CUT,
        )

        val BLOCKED_ACCESSIBILITY_ACTIONS = setOf(
            AccessibilityNodeInfo.ACTION_COPY,
            AccessibilityNodeInfo.ACTION_CUT,
            AccessibilityNodeInfo.ACTION_SET_SELECTION,
        )
    }
}
