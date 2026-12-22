package org.fossify.gallery.dialogs

import android.os.Environment
import android.view.KeyEvent
import androidx.appcompat.app.AlertDialog
import androidx.recyclerview.widget.LinearLayoutManager
import org.fossify.commons.activities.BaseSimpleActivity
import org.fossify.commons.adapters.FilepickerItemsAdapter
import org.fossify.commons.databinding.DialogFilepickerBinding
import org.fossify.commons.extensions.beGone
import org.fossify.commons.extensions.beVisible
import org.fossify.commons.extensions.beVisibleIf
import org.fossify.commons.extensions.getAlertDialogBuilder
import org.fossify.commons.extensions.getContrastColor
import org.fossify.commons.extensions.getDirectChildrenCount
import org.fossify.commons.extensions.getProperPrimaryColor
import org.fossify.commons.extensions.internalStoragePath
import org.fossify.commons.extensions.isVisible
import org.fossify.commons.extensions.toast
import org.fossify.commons.extensions.updateTextColors
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.commons.models.FileDirItem
import org.fossify.commons.views.Breadcrumbs
import org.fossify.gallery.extensions.normalizeCustomFontLineHeightRecursively
import org.fossify.gallery.extensions.setupTrackedDialogStuff
import java.io.File

/**
 * Tracked file/folder picker dialog reusing Commons' [DialogFilepickerBinding],
 * [FilepickerItemsAdapter], and [Breadcrumbs], routed through [setupTrackedDialogStuff]
 * so Back/cancel dismissal always untracks the window cleanly on Android 17 (API 37+).
 */
class TrackedFilePickerDialog(
    val activity: BaseSimpleActivity,
    private var currPath: String = Environment.getExternalStorageDirectory().toString(),
    private val pickFile: Boolean = true,
    private var showHidden: Boolean = false,
    private val showFAB: Boolean = false,
    private val canAddShowHiddenButton: Boolean = false,
    private val callback: (pickedPath: String) -> Unit,
) : Breadcrumbs.BreadcrumbsListener {

    private var dialog: AlertDialog? = null
    private val binding = DialogFilepickerBinding.inflate(activity.layoutInflater)
    private var firstUpdate = true
    private var prevPath = ""

    init {
        if (!File(currPath).exists() || !File(currPath).isDirectory) {
            currPath = activity.internalStoragePath
        }
        if (pickFile && File(currPath).isFile) {
            currPath = File(currPath).parent ?: activity.internalStoragePath
        }

        setupViews()
        tryUpdateItems()

        val builder = activity.getAlertDialogBuilder()
            .setNegativeButton(org.fossify.commons.R.string.cancel, null)
            .setOnKeyListener { _, keyCode, event ->
                handleKeyEvent(keyCode, event)
            }
        if (!pickFile) {
            builder.setPositiveButton(org.fossify.commons.R.string.ok, null)
        }

        activity.setupTrackedDialogStuff(binding.root, builder) { alertDialog ->
            dialog = alertDialog
            dialog?.getButton(AlertDialog.BUTTON_POSITIVE)?.setOnClickListener {
                verifyPathAndConfirm()
            }
            alertDialog.window?.decorView?.normalizeCustomFontLineHeightRecursively()
        }
    }

    private fun setupViews() {
        val primaryColor = activity.getProperPrimaryColor()
        binding.filepickerBreadcrumbs.apply {
            listener = this@TrackedFilePickerDialog
            updateFontSize(BREADCRUMB_FONT_SIZE_SP, false)
            isShownInDialog = true
        }
        binding.filepickerFavoritesHolder.beGone()
        binding.filepickerFilesHolder.beVisible()
        binding.filepickerFabShowFavorites.beGone()
        binding.filepickerList.layoutManager = LinearLayoutManager(activity)
        binding.filepickerFastscroller.updateColors(primaryColor)

        binding.filepickerFab.apply {
            beVisibleIf(showFAB)
            setOnClickListener {
                TrackedCreateNewFolderDialog(activity, currPath) {
                    currPath = it
                    tryUpdateItems()
                }
            }
        }
        binding.filepickerFabShowHidden.apply {
            beVisibleIf(canAddShowHiddenButton && !showHidden)
            setOnClickListener {
                showHidden = true
                beGone()
                tryUpdateItems()
            }
        }
        activity.updateTextColors(binding.filepickerHolder)
        binding.filepickerFab.setColorFilter(primaryColor.getContrastColor())
    }

    private fun handleKeyEvent(keyCode: Int, event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_UP && keyCode == KeyEvent.KEYCODE_BACK) {
            val top = binding.filepickerBreadcrumbs.getItem(binding.filepickerBreadcrumbs.childCount - 1)
            if (binding.filepickerBreadcrumbs.childCount > 1 && top != null) {
                binding.filepickerBreadcrumbs.removeBreadcrumb()
                currPath = binding.filepickerBreadcrumbs.getLastItem().path.trimEnd('/')
                tryUpdateItems()
                return true
            }
            dialog?.dismiss()
            return true
        }
        return false
    }

    private fun tryUpdateItems() {
        ensureBackgroundThread {
            val items = listItems(currPath)
            activity.runOnUiThread {
                if (activity.isFinishing || activity.isDestroyed) return@runOnUiThread
                updateItems(items)
            }
        }
    }

    private fun listItems(path: String): List<FileDirItem> {
        val dir = File(path)
        val children = dir.listFiles() ?: return emptyList()
        return children.asSequence()
            .filter { showHidden || !it.name.startsWith(".") }
            .filter { !pickFile || it.isDirectory || it.isFile }
            .filter { pickFile || it.isDirectory }
            .map { file ->
                val isDir = file.isDirectory
                val childCount = if (isDir) {
                    file.getDirectChildrenCount(activity, showHidden)
                } else {
                    0
                }
                FileDirItem(
                    path = file.absolutePath,
                    name = file.name,
                    isDirectory = isDir,
                    children = childCount,
                    size = if (isDir) 0L else file.length(),
                    modified = file.lastModified(),
                )
            }
            .sortedWith(compareByDescending<FileDirItem> { it.isDirectory }.thenBy { it.name.lowercase() })
            .toList()
    }

    private fun updateItems(items: List<FileDirItem>) {
        if (currPath == prevPath && !firstUpdate) return
        prevPath = currPath
        firstUpdate = false
        binding.filepickerBreadcrumbs.setBreadcrumb(currPath)
        binding.filepickerPlaceholder.beVisibleIf(items.isEmpty())
        binding.filepickerList.adapter = FilepickerItemsAdapter(
            activity = activity,
            fileDirItems = items,
            recyclerView = binding.filepickerList,
        ) { clicked ->
            val item = clicked as FileDirItem
            if (item.isDirectory) {
                currPath = item.path
                tryUpdateItems()
            } else if (pickFile) {
                confirm(item.path)
            }
        }
    }

    private fun verifyPathAndConfirm() {
        val target = File(currPath)
        if (!target.exists() || !target.isDirectory) {
            activity.toast(org.fossify.commons.R.string.unknown_error_occurred)
            return
        }
        confirm(currPath)
    }

    private fun confirm(path: String) {
        callback(path)
        dialog?.dismiss()
    }

    override fun breadcrumbClicked(id: Int) {
        val item = binding.filepickerBreadcrumbs.getItem(id) ?: return
        if (item.path.isNotEmpty() && binding.filepickerFilesHolder.isVisible()) {
            currPath = item.path
            tryUpdateItems()
        }
    }

    fun normalizeCustomFontMetrics(): TrackedFilePickerDialog {
        dialog?.window?.decorView?.normalizeCustomFontLineHeightRecursively()
        return this
    }

    companion object {
        private const val BREADCRUMB_FONT_SIZE_SP = 16f
    }
}
