package org.fossify.gallery.dialogs

import org.fossify.gallery.extensions.applyPaletteCursors
import org.fossify.gallery.extensions.normalizeCustomFontLineHeight
import org.fossify.gallery.helpers.applyScreenCapturePolicy

import android.text.InputType
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.FrameLayout
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.AppCompatEditText
import org.fossify.commons.activities.BaseSimpleActivity
import org.fossify.commons.extensions.getAlertDialogBuilder
import org.fossify.commons.extensions.isAValidFilename
import org.fossify.gallery.extensions.setupTrackedDialogStuff
import org.fossify.commons.extensions.showKeyboard
import org.fossify.commons.extensions.toast
import org.fossify.commons.extensions.value
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.gallery.R
import org.fossify.gallery.databinding.DialogRenameEncryptedFolderBinding
import org.fossify.gallery.databinding.DialogRenameEncryptedItemBinding
import org.fossify.gallery.helpers.CryptoManager
import java.io.File
import org.fossify.gallery.helpers.getDisplayName
import org.fossify.gallery.helpers.hasEncryptedAlbumNameCollision
import org.fossify.gallery.helpers.hasEncryptedNameCollision
import org.fossify.gallery.helpers.renameEncryptedFile
import org.fossify.gallery.helpers.renameEncryptedFolder

class RenameEncryptedItemDialog(
    val activity: BaseSimpleActivity,
    val path: String,
    val callback: (newOriginalName: String) -> Unit
) {
    private val binding = DialogRenameEncryptedItemBinding.inflate(activity.layoutInflater)

    init {
        val currentName = CryptoManager.getDisplayName(path)
        val dotAt = currentName.lastIndexOf('.')
        val initialBase = if (dotAt > 0) currentName.substring(0, dotAt) else currentName
        val initialExt = if (dotAt > 0) currentName.substring(dotAt + 1) else ""

        binding.apply {
            renameEncryptedFilenameValue.setText(initialBase)
            renameEncryptedExtensionValue.setText(initialExt)
        }
        binding.root.applyPaletteCursors(activity)
        binding.renameEncryptedFilenameValue.normalizeCustomFontLineHeight()
        binding.renameEncryptedExtensionValue.normalizeCustomFontLineHeight()

        activity.getAlertDialogBuilder()
            .setPositiveButton(org.fossify.commons.R.string.ok, null)
            .setNegativeButton(org.fossify.commons.R.string.cancel, null)
            .apply {
                activity.setupTrackedDialogStuff(binding.root, this, org.fossify.commons.R.string.rename) { alertDialog -> alertDialog.applyScreenCapturePolicy()
                    alertDialog.showKeyboard(binding.renameEncryptedFilenameValue)
                    alertDialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                        val newBase = binding.renameEncryptedFilenameValue.value.trim()
                        val newExt = binding.renameEncryptedExtensionValue.value.trim()

                        if (newBase.isEmpty()) {
                            activity.toast(org.fossify.commons.R.string.filename_cannot_be_empty)
                            return@setOnClickListener
                        }

                        val updatedName = if (newExt.isEmpty()) newBase else "$newBase.$newExt"
                        if (!updatedName.isAValidFilename()) {
                            activity.toast(org.fossify.commons.R.string.filename_invalid_characters)
                            return@setOnClickListener
                        }

                        if (updatedName == currentName) {
                            alertDialog.dismiss()
                            return@setOnClickListener
                        }

                        ensureBackgroundThread {
                            val sourceFile = File(path)
                            val nameCollision = CryptoManager.hasEncryptedNameCollision(sourceFile, updatedName)
                            val renamed = !nameCollision && CryptoManager.renameEncryptedFile(sourceFile, updatedName)
                            activity.runOnUiThread {
                                if (renamed) {
                                    alertDialog.dismiss()
                                    callback(updatedName)
                                } else if (nameCollision) {
                                    activity.toast(
                                        activity.getString(
                                            org.fossify.commons.R.string.file_already_exists,
                                            updatedName
                                        )
                                    )
                                } else {
                                    activity.toast(org.fossify.commons.R.string.unknown_error_occurred)
                                }
                            }
                        }
                    }
                }
            }
    }
}

class RenameEncryptedItemsDialog(
    val activity: BaseSimpleActivity,
    val paths: ArrayList<String>,
    val callback: () -> Unit
) {
    init {
        val padding = (20 * activity.resources.displayMetrics.density).toInt()
        val editText = AppCompatEditText(activity).apply {
            hint = activity.getString(org.fossify.commons.R.string.filename)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            imeOptions = EditorInfo.IME_ACTION_DONE
            setSingleLine(true)
            layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        }

        val container = FrameLayout(activity).apply {
            setPadding(padding, padding, padding, 0)
            addView(editText)
        }
        container.applyPaletteCursors(activity)

        activity.getAlertDialogBuilder()
            .setPositiveButton(org.fossify.commons.R.string.ok, null)
            .setNegativeButton(org.fossify.commons.R.string.cancel, null)
            .apply {
                activity.setupTrackedDialogStuff(container, this, org.fossify.commons.R.string.rename) { alertDialog -> alertDialog.applyScreenCapturePolicy()
                    alertDialog.showKeyboard(editText)
                    alertDialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                        val baseName = editText.text.toString().trim()
                        if (baseName.isEmpty()) {
                            activity.toast(org.fossify.commons.R.string.filename_cannot_be_empty)
                            return@setOnClickListener
                        }

                        if (!baseName.isAValidFilename()) {
                            activity.toast(org.fossify.commons.R.string.filename_invalid_characters)
                            return@setOnClickListener
                        }

                        ensureBackgroundThread {
                            var allSuccess = true
                            var nameCollision = false
                            var collidingName: String? = null
                            paths.forEachIndexed { index, itemPath ->
                                val currentName = CryptoManager.getDisplayName(itemPath)
                                val dotAt = currentName.lastIndexOf('.')
                                val ext = if (dotAt > 0) currentName.substring(dotAt + 1) else ""
                                val indexedName = if (ext.isNotEmpty()) {
                                    "${baseName}_${index + 1}.$ext"
                                } else {
                                    "${baseName}_${index + 1}"
                                }
                                val sourceFile = File(itemPath)
                                if (CryptoManager.hasEncryptedNameCollision(sourceFile, indexedName)) {
                                    nameCollision = true
                                    collidingName = indexedName
                                    allSuccess = false
                                } else if (!CryptoManager.renameEncryptedFile(sourceFile, indexedName)) {
                                    allSuccess = false
                                }
                            }
                            activity.runOnUiThread {
                                if (nameCollision) {
                                    activity.toast(
                                        activity.getString(
                                            org.fossify.commons.R.string.file_already_exists,
                                            collidingName ?: baseName
                                        )
                                    )
                                } else if (!allSuccess) {
                                    activity.toast(org.fossify.commons.R.string.unknown_error_occurred)
                                }
                                alertDialog.dismiss()
                                callback()
                            }
                        }
                    }
                }
            }
        editText.normalizeCustomFontLineHeight()
    }
}

class RenameEncryptedFolderDialog(
    val activity: BaseSimpleActivity,
    val folder: File,
    val currentName: String,
    val callback: (newName: String) -> Unit
) {
    private val binding = DialogRenameEncryptedFolderBinding.inflate(activity.layoutInflater)

    init {
        val editText = binding.renameEncryptedFolderValue
        editText.setText(currentName)
        editText.setSelection(currentName.length)
        binding.root.applyPaletteCursors(activity)
        editText.normalizeCustomFontLineHeight()

        activity.getAlertDialogBuilder()
            .setPositiveButton(org.fossify.commons.R.string.ok, null)
            .setNegativeButton(org.fossify.commons.R.string.cancel, null)
            .apply {
                activity.setupTrackedDialogStuff(binding.root, this, org.fossify.commons.R.string.rename) { alertDialog -> alertDialog.applyScreenCapturePolicy()
                    alertDialog.showKeyboard(editText)
                    alertDialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                        val newName = editText.text.toString().trim()
                        if (newName.isEmpty()) {
                            activity.toast(R.string.hidden_album_name_empty)
                            return@setOnClickListener
                        }

                        if (!newName.isAValidFilename()) {
                            activity.toast(org.fossify.commons.R.string.filename_invalid_characters)
                            return@setOnClickListener
                        }

                        if (newName == currentName) {
                            alertDialog.dismiss()
                            return@setOnClickListener
                        }

                        ensureBackgroundThread {
                            val nameCollision = CryptoManager.hasEncryptedAlbumNameCollision(folder, newName)
                            val renamed = !nameCollision &&
                                CryptoManager.renameEncryptedFolder(activity, folder, newName)
                            activity.runOnUiThread {
                                if (renamed) {
                                    alertDialog.dismiss()
                                    callback(newName)
                                } else if (nameCollision) {
                                    activity.toast(
                                        activity.getString(
                                            org.fossify.commons.R.string.file_already_exists,
                                            newName
                                        )
                                    )
                                } else {
                                    activity.toast(org.fossify.commons.R.string.unknown_error_occurred)
                                }
                            }
                        }
                    }
                }
            }
    }
}
