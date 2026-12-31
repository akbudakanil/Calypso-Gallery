package org.fossify.gallery.dialogs

import android.text.TextUtils
import android.view.View
import androidx.appcompat.app.AlertDialog
import org.fossify.commons.activities.BaseSimpleActivity
import org.fossify.commons.databinding.DialogCreateNewFolderBinding
import org.fossify.commons.databinding.DialogRenameItemBinding
import org.fossify.commons.databinding.DialogRenameItemsBinding
import org.fossify.commons.extensions.copyToClipboard
import org.fossify.commons.extensions.createDirectorySync
import org.fossify.commons.extensions.formatDate
import org.fossify.commons.extensions.formatSize
import org.fossify.commons.extensions.getAlertDialogBuilder
import org.fossify.commons.extensions.getDoesFilePathExist
import org.fossify.commons.extensions.getFilenameExtension
import org.fossify.commons.extensions.getFilenameFromPath
import org.fossify.commons.extensions.getParentPath
import org.fossify.commons.extensions.humanizePath
import org.fossify.commons.extensions.isAValidFilename
import org.fossify.commons.extensions.renameFile
import org.fossify.commons.extensions.showKeyboard
import org.fossify.commons.extensions.toast
import org.fossify.commons.extensions.updateTextColors
import org.fossify.commons.extensions.value
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.gallery.databinding.DialogMediaPropertiesBinding
import org.fossify.gallery.databinding.ItemMediaPropertyBinding
import org.fossify.gallery.extensions.applyPaletteCursors
import org.fossify.gallery.extensions.setupTrackedDialogStuff
import java.io.File

/**
 * Tracked drop-in replacements for Commons' folder/file creation, rename, and
 * folder-properties dialogs reachable from vault surfaces.
 */
class TrackedCreateNewFolderDialog(
    val activity: BaseSimpleActivity,
    val path: String,
    val callback: (path: String) -> Unit,
) {
    init {
        val binding = DialogCreateNewFolderBinding.inflate(activity.layoutInflater)
        binding.folderPath.setText("${activity.humanizePath(path).trimEnd('/')}/")
        binding.root.applyPaletteCursors(activity)

        val builder = activity.getAlertDialogBuilder()
            .setPositiveButton(org.fossify.commons.R.string.ok, null)
            .setNegativeButton(org.fossify.commons.R.string.cancel, null)

        activity.setupTrackedDialogStuff(
            binding.root,
            builder,
            org.fossify.commons.R.string.create_new_folder,
        ) { alertDialog ->
            alertDialog.showKeyboard(binding.folderName)
            alertDialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                handleConfirm(binding, alertDialog)
            }
        }
    }

    private fun handleConfirm(binding: DialogCreateNewFolderBinding, alertDialog: AlertDialog) {
        val name = binding.folderName.value
        when {
            name.isEmpty() -> activity.toast(org.fossify.commons.R.string.empty_name)
            !name.isAValidFilename() -> activity.toast(org.fossify.commons.R.string.invalid_name)
            else -> {
                val targetPath = "${path.trimEnd('/')}/$name"
                if (activity.getDoesFilePathExist(targetPath)) {
                    activity.toast(org.fossify.commons.R.string.name_taken)
                    return
                }
                createFolder(targetPath, alertDialog)
            }
        }
    }

    private fun createFolder(targetPath: String, alertDialog: AlertDialog) {
        activity.handleSAFDialog(targetPath) { granted ->
            if (!granted) return@handleSAFDialog
            if (activity.createDirectorySync(targetPath)) {
                callback(targetPath)
                alertDialog.dismiss()
            } else {
                activity.toast(org.fossify.commons.R.string.unknown_error_occurred)
            }
        }
    }
}

class TrackedRenameItemDialog(
    val activity: BaseSimpleActivity,
    val path: String,
    val callback: (newPath: String) -> Unit,
) {
    init {
        var ignoreClicks = false
        val fullName = path.getFilenameFromPath()
        val dotAt = fullName.lastIndexOf(".")
        var name = fullName
        val binding = DialogRenameItemBinding.inflate(activity.layoutInflater).apply {
            if (dotAt > 0 && !File(path).isDirectory) {
                name = fullName.substring(0, dotAt)
                renameItemExtension.setText(fullName.substring(dotAt + 1))
            } else {
                renameItemExtensionHint.visibility = View.GONE
            }
            renameItemName.setText(name)
        }
        binding.root.applyPaletteCursors(activity)

        val builder = activity.getAlertDialogBuilder()
            .setPositiveButton(org.fossify.commons.R.string.ok, null)
            .setNegativeButton(org.fossify.commons.R.string.cancel, null)

        activity.setupTrackedDialogStuff(
            binding.root,
            builder,
            org.fossify.commons.R.string.rename,
        ) { alertDialog ->
            alertDialog.showKeyboard(binding.renameItemName)
            alertDialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                if (ignoreClicks) return@setOnClickListener
                val newName = binding.renameItemName.value
                val newExt = binding.renameItemExtension.value
                val finalName = if (newExt.isNotEmpty()) "$newName.$newExt" else newName
                if (newName.isEmpty() || !finalName.isAValidFilename()) {
                    activity.toast(org.fossify.commons.R.string.invalid_name)
                    return@setOnClickListener
                }
                val newPath = "${path.getParentPath().trimEnd('/')}/$finalName"
                if (path == newPath) {
                    alertDialog.dismiss()
                    return@setOnClickListener
                }
                if (activity.getDoesFilePathExist(newPath)) {
                    activity.toast(org.fossify.commons.R.string.name_taken)
                    return@setOnClickListener
                }
                ignoreClicks = true
                activity.renameFile(path, newPath, isRenamingMultipleFiles = false) { success, _ ->
                    ignoreClicks = false
                    if (success) {
                        callback(newPath)
                        alertDialog.dismiss()
                    }
                }
            }
        }
    }
}

class TrackedRenameItemsDialog(
    val activity: BaseSimpleActivity,
    val paths: ArrayList<String>,
    val callback: () -> Unit,
) {
    init {
        var ignoreClicks = false
        val binding = DialogRenameItemsBinding.inflate(activity.layoutInflater)
        binding.root.applyPaletteCursors(activity)

        val builder = activity.getAlertDialogBuilder()
            .setPositiveButton(org.fossify.commons.R.string.ok, null)
            .setNegativeButton(org.fossify.commons.R.string.cancel, null)

        activity.setupTrackedDialogStuff(
            binding.root,
            builder,
            org.fossify.commons.R.string.rename,
        ) { alertDialog ->
            alertDialog.showKeyboard(binding.renameItemsValue)
            alertDialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                if (ignoreClicks) return@setOnClickListener
                val valueToAdd = binding.renameItemsValue.value
                if (valueToAdd.isEmpty()) {
                    alertDialog.dismiss()
                    return@setOnClickListener
                }
                val append = binding.renameItemsRadioGroup.checkedRadioButtonId ==
                    binding.renameItemsRadioAppend.id
                ignoreClicks = true
                renameAll(valueToAdd, append) {
                    ignoreClicks = false
                    callback()
                    alertDialog.dismiss()
                }
            }
        }
    }

    private fun renameAll(valueToAdd: String, append: Boolean, onDone: () -> Unit) {
        val validPaths = paths.filter { it.isNotEmpty() }
        if (validPaths.isEmpty()) {
            onDone()
            return
        }
        var remaining = validPaths.size
        validPaths.forEach { path ->
            val name = path.getFilenameFromPath()
            val dotAt = name.lastIndexOf(".")
            val newName = when {
                append && dotAt > 0 && !File(path).isDirectory -> {
                    "${name.substring(0, dotAt)}$valueToAdd.${name.getFilenameExtension()}"
                }
                append -> "$name$valueToAdd"
                else -> "$valueToAdd$name"
            }
            val newPath = "${path.getParentPath().trimEnd('/')}/$newName"
            if (!newName.isAValidFilename() || activity.getDoesFilePathExist(newPath)) {
                remaining--
                if (remaining == 0) onDone()
                return@forEach
            }
            activity.renameFile(path, newPath, isRenamingMultipleFiles = true) { _, _ ->
                remaining--
                if (remaining == 0) onDone()
            }
        }
    }
}

class TrackedFolderPropertiesDialog(
    private val activity: BaseSimpleActivity,
    private val paths: List<String>,
) {
    constructor(activity: BaseSimpleActivity, path: String) : this(activity, listOf(path))

    private val binding = DialogMediaPropertiesBinding.inflate(activity.layoutInflater)

    init {
        if (paths.isNotEmpty()) {
            loadAndShow()
        }
    }

    private fun loadAndShow() {
        ensureBackgroundThread {
            val rows = buildRows()
            activity.runOnUiThread {
                if (activity.isFinishing || activity.isDestroyed) return@runOnUiThread
                renderRows(rows)
                val builder = activity.getAlertDialogBuilder()
                    .setPositiveButton(org.fossify.commons.R.string.ok, null)
                activity.setupTrackedDialogStuff(
                    binding.root,
                    builder,
                    org.fossify.commons.R.string.properties,
                )
            }
        }
    }

    private fun buildRows(): List<Pair<Int, String>> {
        val files = paths.map { File(it) }
        var totalSize = 0L
        var itemCount = 0
        files.forEach { target ->
            val (size, count) = measureFolder(target)
            totalSize += size
            itemCount += count
        }
        val rows = ArrayList<Pair<Int, String>>()
        if (files.size == 1) {
            val single = files.first()
            rows.add(org.fossify.commons.R.string.filename to single.name)
            single.parent?.let { rows.add(org.fossify.commons.R.string.path to it) }
            rows.add(org.fossify.commons.R.string.size to totalSize.formatSize())
            rows.add(org.fossify.commons.R.string.files_count to itemCount.toString())
            if (single.lastModified() > 0L) {
                rows.add(
                    org.fossify.commons.R.string.last_modified to single.lastModified().formatDate(activity),
                )
            }
        } else {
            rows.add(org.fossify.commons.R.string.items_selected to files.size.toString())
            rows.add(org.fossify.commons.R.string.size to totalSize.formatSize())
            rows.add(org.fossify.commons.R.string.files_count to itemCount.toString())
        }
        return rows
    }

    private fun measureFolder(file: File): Pair<Long, Int> {
        if (!file.exists()) return 0L to 0
        if (file.isFile) return file.length() to 1
        var size = 0L
        var count = 0
        file.walkTopDown().forEach { entry ->
            if (entry.isFile) {
                size += entry.length()
                count++
            }
        }
        return size to count
    }

    private fun renderRows(rows: List<Pair<Int, String>>) {
        binding.propertiesHolder.removeAllViews()
        rows.forEach { (labelRes, value) ->
            val itemBinding = ItemMediaPropertyBinding.inflate(
                activity.layoutInflater,
                binding.propertiesHolder,
                false,
            )
            itemBinding.propertyLabel.setText(labelRes)
            itemBinding.propertyValue.text = value
            itemBinding.propertyValue.ellipsize = TextUtils.TruncateAt.MIDDLE
            itemBinding.propertyHolder.setOnLongClickListener {
                activity.copyToClipboard(value)
                true
            }
            binding.propertiesHolder.addView(itemBinding.root)
        }
        activity.updateTextColors(binding.propertiesHolder)
    }
}
