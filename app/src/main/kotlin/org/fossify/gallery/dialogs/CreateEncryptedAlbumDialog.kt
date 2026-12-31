package org.fossify.gallery.dialogs

import android.app.Activity
import android.text.InputType
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.FrameLayout
import androidx.appcompat.app.AlertDialog
import org.fossify.commons.extensions.getAlertDialogBuilder
import org.fossify.gallery.extensions.setupTrackedDialogStuff
import org.fossify.commons.extensions.showKeyboard
import org.fossify.commons.extensions.toast
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.commons.views.MyEditText
import org.fossify.gallery.R
import org.fossify.gallery.extensions.VaultLockDialogRegistration
import org.fossify.gallery.extensions.applyPaletteCursors
import org.fossify.gallery.extensions.normalizeCustomFontLineHeight
import org.fossify.gallery.extensions.registerVaultLockAutoDismiss
import org.fossify.gallery.helpers.applyScreenCapturePolicy
import org.fossify.gallery.helpers.CryptoManager
import java.io.File
import org.fossify.gallery.helpers.createHiddenPhysicalAlbum
import org.fossify.gallery.helpers.findVaultRoot
import org.fossify.gallery.helpers.hasEncryptedAlbumNameCollision

/**
 * Prompts the user for a name and creates a new encrypted physical album in the vault.
 */
class CreateEncryptedAlbumDialog(
    val activity: Activity,
    val onCancel: (() -> Unit)? = null,
    val callback: (targetFolder: File, albumName: String) -> Unit
) {
    private var handled = false
    private var vaultLockReg: VaultLockDialogRegistration? = null

    init {
        val padding = (20 * activity.resources.displayMetrics.density).toInt()
        val editText = MyEditText(activity).apply {
            hint = activity.getString(R.string.new_hidden_album)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            imeOptions = EditorInfo.IME_ACTION_DONE
            setSingleLine(true)
            normalizeCustomFontLineHeight()
            layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        }

        val container = FrameLayout(activity).apply {
            setPadding(padding, padding, padding, 0)
            addView(editText)
        }
        container.applyPaletteCursors(activity)

        activity.getAlertDialogBuilder()
            .setPositiveButton(org.fossify.commons.R.string.ok, null)
            .setNegativeButton(org.fossify.commons.R.string.cancel) { _, _ ->
                if (!handled) {
                    handled = true
                    onCancel?.invoke()
                }
            }
            .setOnCancelListener {
                if (!handled) {
                    handled = true
                    onCancel?.invoke()
                }
            }
            .apply {
                activity.setupTrackedDialogStuff(
                    container,
                    this,
                    titleId = R.string.create_new_hidden_album,
                ) { alertDialog ->
                    alertDialog.applyScreenCapturePolicy()
                    vaultLockReg = alertDialog.registerVaultLockAutoDismiss(
                        onBeforeDismiss = { editText.text?.clear() }
                    )
                    alertDialog.setOnDismissListener {
                        vaultLockReg?.unregister()
                        vaultLockReg = null
                        editText.text?.clear()
                        if (!handled) {
                            handled = true
                            onCancel?.invoke()
                        }
                    }
                    alertDialog.showKeyboard(editText)
                    alertDialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                        if (!CryptoManager.isVaultUnlocked) {
                            alertDialog.dismiss()
                            return@setOnClickListener
                        }
                        val name = editText.text.toString().trim()
                        if (name.isEmpty()) {
                            activity.toast(R.string.hidden_album_name_empty)
                            return@setOnClickListener
                        }

                        ensureBackgroundThread {
                            val vaultRoot = CryptoManager.findVaultRoot(activity)
                            val nameCollision = vaultRoot != null &&
                                CryptoManager.hasEncryptedAlbumNameCollision(File(vaultRoot, name), name)
                            val newFolder = if (nameCollision) {
                                null
                            } else {
                                CryptoManager.createHiddenPhysicalAlbum(activity, name)
                            }
                            activity.runOnUiThread {
                                if (newFolder == null) {
                                    if (nameCollision) {
                                        activity.toast(
                                            activity.getString(
                                                org.fossify.commons.R.string.file_already_exists,
                                                name
                                            )
                                        )
                                    } else {
                                        activity.toast(org.fossify.commons.R.string.unknown_error_occurred)
                                    }
                                } else {
                                    handled = true
                                    vaultLockReg?.unregister()
                                    vaultLockReg = null
                                    alertDialog.dismiss()
                                    callback(newFolder, name)
                                }
                            }
                        }
                    }
                }
            }
    }
}
