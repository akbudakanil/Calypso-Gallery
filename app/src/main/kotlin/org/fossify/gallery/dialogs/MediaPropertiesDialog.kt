package org.fossify.gallery.dialogs

import android.view.View
import androidx.appcompat.app.AlertDialog
import org.fossify.commons.activities.BaseSimpleActivity
import org.fossify.commons.extensions.canManageMedia
import org.fossify.commons.extensions.copyToClipboard
import org.fossify.commons.extensions.getAlertDialogBuilder
import org.fossify.commons.extensions.getFileUrisFromFileDirItems
import org.fossify.commons.extensions.isExternalStorageManager
import org.fossify.commons.extensions.setupDialogStuff
import org.fossify.commons.extensions.showLocationOnMap
import org.fossify.commons.extensions.toFileDirItem
import org.fossify.commons.extensions.toast
import org.fossify.commons.extensions.updateTextColors
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.commons.helpers.isRPlus
import org.fossify.gallery.R
import org.fossify.gallery.databinding.DialogMediaPropertiesBinding
import org.fossify.gallery.databinding.ItemMediaPropertyBinding
import org.fossify.gallery.extensions.handleMediaManagementPrompt
import org.fossify.gallery.helpers.BatchSanitizeResult
import org.fossify.gallery.helpers.InPlaceMetadataSanitizer
import org.fossify.gallery.helpers.MediaPropertiesLoader
import org.fossify.gallery.helpers.MediaPropertiesSnapshot
import org.fossify.gallery.helpers.MetadataRemovalScope
import java.io.File

/**
 * Displays plaintext media properties and provides in-place metadata removal backed by
 * [InPlaceMetadataSanitizer] and [org.fossify.gallery.helpers.MediaMetadataSanitizer].
 */
class MediaPropertiesDialog(
    private val activity: BaseSimpleActivity,
    private val paths: List<String>
) {
    constructor(activity: BaseSimpleActivity, path: String) : this(activity, listOf(path))

    private val binding = DialogMediaPropertiesBinding.inflate(activity.layoutInflater)
    private var dialog: AlertDialog? = null
    private var latestSnapshot: MediaPropertiesSnapshot? = null

    init {
        if (paths.isNotEmpty()) {
            loadAndShow()
        }
    }

    private fun loadAndShow() {
        ensureBackgroundThread {
            val snapshot = MediaPropertiesLoader.load(activity, paths)
            latestSnapshot = snapshot
            activity.runOnUiThread {
                if (activity.isFinishing || activity.isDestroyed) return@runOnUiThread
                renderRows(snapshot)
                showPropertiesDialog(snapshot)
            }
        }
    }

    private fun reloadRows() {
        ensureBackgroundThread {
            val snapshot = MediaPropertiesLoader.load(activity, paths)
            latestSnapshot = snapshot
            activity.runOnUiThread {
                if (activity.isFinishing || activity.isDestroyed) return@runOnUiThread
                renderRows(snapshot)
                val neutralButton = dialog?.getButton(AlertDialog.BUTTON_NEUTRAL)
                neutralButton?.visibility = if (snapshot.hasSupportedMedia) View.VISIBLE else View.GONE
            }
        }
    }

    private fun renderRows(snapshot: MediaPropertiesSnapshot) {
        binding.propertiesHolder.removeAllViews()
        snapshot.rows.forEach { row ->
            val itemBinding = ItemMediaPropertyBinding.inflate(
                activity.layoutInflater,
                binding.propertiesHolder,
                false
            )
            itemBinding.propertyLabel.setText(row.labelRes)
            itemBinding.propertyValue.text = row.value
            val gps = row.gpsCoordinates
            if (gps != null) {
                itemBinding.propertyHolder.setOnClickListener {
                    activity.showLocationOnMap(gps)
                }
            }
            itemBinding.propertyHolder.setOnLongClickListener {
                activity.copyToClipboard(row.value)
                true
            }
            binding.propertiesHolder.addView(itemBinding.root)
        }
        activity.updateTextColors(binding.propertiesHolder)
    }

    private fun showPropertiesDialog(snapshot: MediaPropertiesSnapshot) {
        val builder = activity.getAlertDialogBuilder()
            .setPositiveButton(org.fossify.commons.R.string.ok, null)

        if (snapshot.hasSupportedMedia) {
            builder.setNeutralButton(R.string.remove_metadata, null)
        }

        activity.setupDialogStuff(
            view = binding.root,
            dialog = builder,
            titleId = org.fossify.commons.R.string.properties
        ) { alertDialog ->
            dialog = alertDialog
            if (snapshot.hasSupportedMedia) {
                alertDialog.getButton(AlertDialog.BUTTON_NEUTRAL)?.setOnClickListener {
                    onRemoveMetadataClicked()
                }
            }
        }
    }

    private fun onRemoveMetadataClicked() {
        val snapshot = latestSnapshot ?: return
        if (!snapshot.hasSupportedMedia) return

        activity.handleMediaManagementPrompt {
            if (snapshot.isVideoOnly) {
                val note = activity.getString(R.string.remove_metadata_video_all_note)
                val warning = activity.getString(R.string.remove_metadata_confirm_message)
                confirmRemoval(
                    scope = MetadataRemovalScope.ALL_METADATA,
                    message = "$note\n\n$warning"
                )
            } else {
                showScopeChoiceDialog(snapshot)
            }
        }
    }

    private fun showScopeChoiceDialog(snapshot: MediaPropertiesSnapshot) {
        val gpsSubtitle = if (snapshot.isMixedWithSkippedForGps) {
            activity.getString(R.string.remove_metadata_mixed_gps_note)
        } else {
            activity.getString(R.string.remove_gps_metadata_desc)
        }
        val items = arrayOf<CharSequence>(
            "${activity.getString(R.string.remove_gps_metadata)}\n$gpsSubtitle",
            "${activity.getString(R.string.remove_all_metadata)}\n" +
                activity.getString(R.string.remove_all_metadata_desc)
        )
        activity.getAlertDialogBuilder()
            .setTitle(R.string.remove_metadata)
            .setItems(items) { _, which ->
                val scope = if (which == 0) {
                    MetadataRemovalScope.LOCATION_ONLY
                } else {
                    MetadataRemovalScope.ALL_METADATA
                }
                confirmRemoval(
                    scope = scope,
                    message = activity.getString(R.string.remove_metadata_confirm_message)
                )
            }
            .setNegativeButton(org.fossify.commons.R.string.cancel, null)
            .show()
    }

    private fun confirmRemoval(scope: MetadataRemovalScope, message: String) {
        activity.getAlertDialogBuilder()
            .setTitle(R.string.remove_metadata_confirm_title)
            .setMessage(message)
            .setPositiveButton(R.string.remove_metadata) { _, _ ->
                runSanitization(scope)
            }
            .setNegativeButton(org.fossify.commons.R.string.cancel, null)
            .show()
    }

    private fun runSanitization(scope: MetadataRemovalScope) {
        if (isRPlus() && !activity.canManageMedia() && !isExternalStorageManager()) {
            val eligibleItems = paths
                .filter { InPlaceMetadataSanitizer.isEligibleForScope(it, scope) }
                .map { File(it).toFileDirItem(activity) }
                .toCollection(ArrayList())
            val uris = if (eligibleItems.isNotEmpty()) {
                activity.getFileUrisFromFileDirItems(eligibleItems)
            } else {
                emptyList()
            }
            if (uris.isNotEmpty()) {
                activity.updateSDK30Uris(uris) { granted ->
                    if (granted) {
                        executeSanitization(scope)
                    }
                }
                return
            }
        }
        executeSanitization(scope)
    }

    private fun executeSanitization(scope: MetadataRemovalScope) {
        val snapshot = latestSnapshot
        val eligibleCount = if (snapshot != null) {
            when (scope) {
                MetadataRemovalScope.LOCATION_ONLY -> snapshot.supportedImageCount
                MetadataRemovalScope.ALL_METADATA ->
                    snapshot.supportedImageCount + snapshot.supportedVideoCount
            }
        } else {
            paths.size
        }
        val showProgress = eligibleCount > 1 ||
            (scope == MetadataRemovalScope.ALL_METADATA && (snapshot?.supportedVideoCount ?: 0) > 0)
        val progressDialog = if (showProgress) {
            activity.getAlertDialogBuilder()
                .setTitle(R.string.remove_metadata)
                .setMessage(activity.getString(R.string.remove_metadata_progress, 0, eligibleCount))
                .setCancelable(false)
                .show()
        } else {
            null
        }

        ensureBackgroundThread {
            val result = InPlaceMetadataSanitizer.sanitizeInPlace(
                activity = activity,
                paths = paths,
                scope = scope,
                onProgress = { completed, total ->
                    if (progressDialog != null) {
                        activity.runOnUiThread {
                            if (!activity.isFinishing && !activity.isDestroyed) {
                                progressDialog.setMessage(
                                    activity.getString(R.string.remove_metadata_progress, completed, total)
                                )
                            }
                        }
                    }
                }
            )
            activity.runOnUiThread {
                runCatching { progressDialog?.dismiss() }
                if (activity.isFinishing || activity.isDestroyed) return@runOnUiThread
                reportResult(result)
                reloadRows()
            }
        }
    }

    private fun reportResult(result: BatchSanitizeResult) {
        when {
            result.succeeded > 0 && result.skipped == 0 && result.failed == 0 -> {
                activity.toast(R.string.remove_metadata_success)
            }
            result.succeeded > 0 -> {
                activity.toast(
                    activity.getString(
                        R.string.remove_metadata_partial,
                        result.succeeded,
                        result.skipped,
                        result.failed
                    )
                )
            }
            else -> {
                activity.toast(R.string.remove_metadata_failed)
            }
        }
    }
}
