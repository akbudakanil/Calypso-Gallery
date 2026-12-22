package org.fossify.gallery.dialogs

import org.fossify.gallery.helpers.applyScreenCapturePolicy

import android.app.Activity
import android.content.Context
import android.widget.RadioButton
import androidx.appcompat.app.AlertDialog
import org.fossify.commons.activities.BaseSimpleActivity
import org.fossify.commons.extensions.getAlertDialogBuilder
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.commons.extensions.setupDialogStuff
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.commons.views.MyTextView
import org.fossify.gallery.R
import org.fossify.gallery.databinding.DialogSkippedCryptoFilesBinding
import org.fossify.gallery.databinding.DialogSkippedCryptoFilesModeBinding
import org.fossify.gallery.extensions.bindSettingInfoIcon
import org.fossify.gallery.extensions.cleanupEmptyPlaintextAlbumIfNeeded
import org.fossify.gallery.extensions.config
import org.fossify.gallery.extensions.deleteDBPaths
import org.fossify.gallery.extensions.normalizeCustomFontLineHeightRecursively
import org.fossify.gallery.helpers.CONFLICT_HANDLING_AUTO
import org.fossify.gallery.helpers.CONFLICT_HANDLING_STANDARD_DIALOG
import org.fossify.gallery.helpers.CRYPTO_SKIPPED_FILES_ASK
import org.fossify.gallery.helpers.CRYPTO_SKIPPED_FILES_DELETE
import org.fossify.gallery.helpers.CRYPTO_SKIPPED_FILES_KEEP
import org.fossify.gallery.helpers.AppearanceManager
import org.fossify.gallery.helpers.CryptoManager
import org.fossify.gallery.helpers.SettingsCardUi
import org.fossify.gallery.helpers.SkippedCryptoCleanupHelper
import java.io.File
import org.fossify.gallery.helpers.cleanupEmptyEncryptedAlbumIfNeeded
import org.fossify.gallery.helpers.clearAppImageCaches
import org.fossify.gallery.helpers.isEncryptedFolder
import org.fossify.gallery.helpers.operations.ForegroundOperationRegistry
import org.fossify.gallery.helpers.operations.OperationJournal

fun resolveSkippedCryptoMessageRes(
    isEncrypt: Boolean,
    conflictHandlingMode: Int,
    hasUserSkipped: Boolean,
    hasIdenticalSkipped: Boolean
): Int {
    val messageKind = when (conflictHandlingMode) {
        CONFLICT_HANDLING_STANDARD_DIALOG -> 0
        CONFLICT_HANDLING_AUTO -> 1
        else -> when {
            hasUserSkipped && hasIdenticalSkipped -> 2
            hasIdenticalSkipped -> 1
            else -> 0
        }
    }
    return when (messageKind) {
        1 -> if (isEncrypt) R.string.skipped_crypto_files_identical_encrypt_message else R.string.skipped_crypto_files_identical_decrypt_message
        2 -> if (isEncrypt) R.string.skipped_crypto_files_both_encrypt_message else R.string.skipped_crypto_files_both_decrypt_message
        else -> if (isEncrypt) R.string.skipped_crypto_files_encrypt_message else R.string.skipped_crypto_files_decrypt_message
    }
}

fun showDeleteSkippedFilesConfirmation(
    activity: Activity,
    onConfirm: () -> Unit,
    onCancel: () -> Unit = {}
) {
    if (activity.isFinishing || activity.isDestroyed) {
        onCancel()
        return
    }

    val padding = activity.resources.getDimensionPixelSize(org.fossify.commons.R.dimen.activity_margin)
    val mediumPadding = activity.resources.getDimensionPixelSize(org.fossify.commons.R.dimen.medium_margin)
    val messageView = MyTextView(activity).apply {
        setPadding(padding, mediumPadding, padding, mediumPadding)
        text = activity.getString(R.string.delete_skipped_files_confirm_message)
        setTextColor(activity.getProperTextColor())
    }

    var handled = false
    activity.getAlertDialogBuilder()
        .setNegativeButton(org.fossify.commons.R.string.yes) { _, _ ->
            handled = true
            onConfirm()
        }
        .setPositiveButton(org.fossify.commons.R.string.no) { _, _ ->
            handled = true
            onCancel()
        }
        .setOnCancelListener {
            if (!handled) {
                handled = true
                onCancel()
            }
        }
        .apply {
            activity.setupDialogStuff(
                view = messageView,
                dialog = this,
                titleId = R.string.delete_skipped_files_confirm_title
            ) { alertDialog -> alertDialog.applyScreenCapturePolicy()
                val dangerText = SettingsCardUi.dangerTextColor(
                    AppearanceManager.resolve(activity, activity.config)
                )
                alertDialog.getButton(AlertDialog.BUTTON_NEGATIVE)?.setTextColor(dangerText)
            }
        }
}

internal fun Context.getSkippedEncryptFilesMode(): Int = config.skippedEncryptFilesMode

internal fun deleteSkippedCryptoSourcesBlocking(
    context: Context,
    skippedFiles: List<File>,
    identicalTargetMap: Map<String, File> = emptyMap(),
    forceCleanupEmptyAlbum: Boolean = false,
    deleteEmptyAlbumOverride: Boolean? = null,
    allowUnverifiedNonIdentical: Boolean = false
): Int {
    val existingSkipped = skippedFiles.filter { it.exists() && it.isFile }
    if (existingSkipped.isEmpty()) return 0

    var deletedCount = 0
    val deletedPaths = ArrayList<String>(existingSkipped.size)
    val sourceDirs = LinkedHashSet<File>()

    for (file in existingSkipped) {
        file.parentFile?.let { sourceDirs.add(it) }
        val sourcePath = file.absolutePath
        val isEnc = CryptoManager.isEncryptedFile(file.name)
        val canDelete = SkippedCryptoCleanupHelper.canDeleteSource(
            context = context,
            file = file,
            isEnc = isEnc,
            identicalTarget = identicalTargetMap[sourcePath],
            allowUnverifiedNonIdentical = allowUnverifiedNonIdentical
        )
        if (canDelete && SkippedCryptoCleanupHelper.deleteSourceFile(context, file, isEnc)) {
            deletedCount++
            deletedPaths.add(sourcePath)
        }
    }

    deletedPaths.takeIf { it.isNotEmpty() }?.let { runCatching { context.deleteDBPaths(it) } }
    sourceDirs.forEach { dir ->
        if (CryptoManager.isEncryptedFolder(dir)) {
            CryptoManager.cleanupEmptyEncryptedAlbumIfNeeded(context, dir, deleteEmptyAlbumOverride)
        } else {
            (context as? BaseSimpleActivity)?.cleanupEmptyPlaintextAlbumIfNeeded(
                folder = dir,
                forceIfEmpty = forceCleanupEmptyAlbum,
                deleteEmptyOverride = deleteEmptyAlbumOverride
            )
        }
    }
    runCatching { CryptoManager.clearAppImageCaches(context) }
    return deletedCount
}

fun showSkippedCryptoFilesSettingsDialog(
    activity: Activity,
    onUpdated: (Int) -> Unit
) {
    val binding = DialogSkippedCryptoFilesModeBinding.inflate(activity.layoutInflater)
    val checkCurrentSelection = {
        when (activity.getSkippedEncryptFilesMode()) {
            CRYPTO_SKIPPED_FILES_KEEP -> binding.skippedCryptoFilesModeKeep.isChecked = true
            CRYPTO_SKIPPED_FILES_DELETE -> binding.skippedCryptoFilesModeDelete.isChecked = true
            else -> binding.skippedCryptoFilesModeAsk.isChecked = true
        }
    }
    checkCurrentSelection()

    val titleResId = R.string.skipped_encrypt_files_mode_label
    val infoMessageResId = R.string.skipped_encrypt_files_info_message

    // Keep the title and info icon inside the dialog content: setupDialogStuff() replaces the
    // AlertDialog custom title (with null when titleId is 0), which would hide a header set via
    // setCustomTitle(). Rendering it in the content view works in both themed and plain dialogs.
    binding.dialogSkippedFilesModeTitle.apply {
        text = activity.getString(titleResId)
        setTextColor(activity.getProperTextColor())
    }
    activity.bindSettingInfoIcon(
        iconView = binding.dialogSkippedFilesModeInfo,
        titleResId = titleResId,
        messageResId = infoMessageResId
    )

    activity.getAlertDialogBuilder()
        .setNegativeButton(org.fossify.commons.R.string.cancel, null)
        .apply {
            activity.setupDialogStuff(
                view = binding.root,
                dialog = this,
                titleId = 0
            ) { alertDialog ->
                binding.root.normalizeCustomFontLineHeightRecursively()
                alertDialog.applyScreenCapturePolicy()
                val dangerText = SettingsCardUi.dangerTextColor(
                    AppearanceManager.resolve(activity, activity.config)
                )
                val deleteRadio: RadioButton = binding.skippedCryptoFilesModeDelete
                deleteRadio.setTextColor(dangerText)

                binding.skippedCryptoFilesModeAsk.setOnClickListener {
                    activity.config.skippedEncryptFilesMode = CRYPTO_SKIPPED_FILES_ASK
                    onUpdated(CRYPTO_SKIPPED_FILES_ASK)
                    alertDialog.dismiss()
                }
                binding.skippedCryptoFilesModeKeep.setOnClickListener {
                    activity.config.skippedEncryptFilesMode = CRYPTO_SKIPPED_FILES_KEEP
                    onUpdated(CRYPTO_SKIPPED_FILES_KEEP)
                    alertDialog.dismiss()
                }
                binding.skippedCryptoFilesModeDelete.setOnClickListener {
                    showDeleteSkippedFilesConfirmation(
                        activity = activity,
                        onConfirm = {
                            activity.config.skippedEncryptFilesMode = CRYPTO_SKIPPED_FILES_DELETE
                            onUpdated(CRYPTO_SKIPPED_FILES_DELETE)
                            alertDialog.dismiss()
                        },
                        onCancel = {
                            checkCurrentSelection()
                        }
                    )
                }
            }
        }
}

fun BaseSimpleActivity.resolveSkippedCryptoFiles(
    isEncrypt: Boolean,
    skippedFiles: List<File>,
    identicalTargetMap: Map<String, File> = emptyMap(),
    identicalSkippedPaths: Set<String> = identicalTargetMap.keys,
    forceCleanupEmptyAlbum: Boolean = false,
    deleteEmptyAlbumOverride: Boolean? = null,
    existingSkipOpId: String? = null,
    onComplete: (deletedCount: Int) -> Unit
) {
    val existingSkipped = skippedFiles.filter { it.exists() && it.isFile }
    val mode = getSkippedEncryptFilesMode()
    val clearOpId = {
        existingSkipOpId?.takeIf { it.isNotEmpty() }?.let { OperationJournal.clear(it) }
    }

    // Decryption never wipes or asks about skipped files - they are simply left in place.
    if (!isEncrypt || existingSkipped.isEmpty() || mode == CRYPTO_SKIPPED_FILES_KEEP) {
        clearOpId()
        onComplete(0)
        return
    }

    val (identicalSkippedFiles, userSkippedFiles) = SkippedCryptoCleanupHelper.partitionSkippedFiles(
        existingSkipped,
        identicalTargetMap
    )
    val skipOpId = existingSkipOpId?.takeIf { it.isNotEmpty() }
        ?: OperationJournal.registerSkippedCryptoDecisionBatch(
            isEncrypt = true,
            skippedFiles = existingSkipped,
            identicalTargetMap = identicalTargetMap,
            approvedDelete = mode == CRYPTO_SKIPPED_FILES_DELETE && userSkippedFiles.isEmpty(),
            forceCleanupEmptyAlbum = forceCleanupEmptyAlbum,
            deleteEmptySourceFolder = deleteEmptyAlbumOverride
        )

    if (mode == CRYPTO_SKIPPED_FILES_DELETE) {
        handleAutoDeleteSkippedCryptoFiles(
            skipOpId = skipOpId,
            identicalSkippedFiles = identicalSkippedFiles,
            userSkippedFiles = userSkippedFiles,
            identicalTargetMap = identicalTargetMap,
            forceCleanupEmptyAlbum = forceCleanupEmptyAlbum,
            deleteEmptyAlbumOverride = deleteEmptyAlbumOverride,
            onComplete = onComplete
        )
        return
    }

    if (isFinishing || isDestroyed) {
        onComplete(0)
        return
    }

    showSkippedCryptoFilesConfirmDialog(
        hasIdenticalSkipped = existingSkipped.any { it.absolutePath in identicalSkippedPaths },
        hasUserSkipped = existingSkipped.any { it.absolutePath !in identicalSkippedPaths },
        skipOpId = skipOpId,
        onPerformDelete = {
            runSkippedCryptoDeleteBatch(
                skipOpId = skipOpId,
                skippedFiles = existingSkipped,
                identicalTargetMap = identicalTargetMap,
                forceCleanupEmptyAlbum = forceCleanupEmptyAlbum,
                deleteEmptyAlbumOverride = deleteEmptyAlbumOverride,
                allowUnverifiedNonIdentical = true,
                onComplete = onComplete
            )
        },
        onKeepComplete = { onComplete(0) }
    )
}

private fun BaseSimpleActivity.handleAutoDeleteSkippedCryptoFiles(
    skipOpId: String,
    identicalSkippedFiles: List<File>,
    userSkippedFiles: List<File>,
    identicalTargetMap: Map<String, File>,
    forceCleanupEmptyAlbum: Boolean,
    deleteEmptyAlbumOverride: Boolean?,
    onComplete: (deletedCount: Int) -> Unit
) {
    val promptUnverified: (Int) -> Unit = { autoDeleted ->
        if (userSkippedFiles.isEmpty() || isFinishing || isDestroyed) {
            onComplete(autoDeleted)
        } else {
            showSkippedCryptoFilesConfirmDialog(
                hasIdenticalSkipped = false,
                hasUserSkipped = true,
                skipOpId = skipOpId,
                onPerformDelete = {
                    runSkippedCryptoDeleteBatch(
                        skipOpId = skipOpId,
                        skippedFiles = userSkippedFiles,
                        identicalTargetMap = emptyMap(),
                        forceCleanupEmptyAlbum = forceCleanupEmptyAlbum,
                        deleteEmptyAlbumOverride = deleteEmptyAlbumOverride,
                        allowUnverifiedNonIdentical = true,
                        onComplete = { confirmedDeleted -> onComplete(autoDeleted + confirmedDeleted) }
                    )
                },
                onKeepComplete = { onComplete(autoDeleted) }
            )
        }
    }
    if (identicalSkippedFiles.isEmpty()) {
        promptUnverified(0)
    } else {
        runSkippedCryptoDeleteBatch(
            skipOpId = if (userSkippedFiles.isEmpty()) skipOpId else "",
            skippedFiles = identicalSkippedFiles,
            identicalTargetMap = identicalTargetMap,
            forceCleanupEmptyAlbum = forceCleanupEmptyAlbum,
            deleteEmptyAlbumOverride = deleteEmptyAlbumOverride,
            allowUnverifiedNonIdentical = false,
            onComplete = promptUnverified
        )
    }
}

private fun BaseSimpleActivity.runSkippedCryptoDeleteBatch(
    skipOpId: String,
    skippedFiles: List<File>,
    identicalTargetMap: Map<String, File>,
    forceCleanupEmptyAlbum: Boolean,
    deleteEmptyAlbumOverride: Boolean?,
    allowUnverifiedNonIdentical: Boolean,
    onComplete: (deletedCount: Int) -> Unit
) {
    ensureBackgroundThread {
        if (skipOpId.isNotEmpty()) {
            OperationJournal.markSkippedCryptoApproved(skipOpId)
        }
        val deletedCount = ForegroundOperationRegistry.withOperation(this, "skipped-crypto-wipe") {
            deleteSkippedCryptoSourcesBlocking(
                context = this,
                skippedFiles = skippedFiles,
                identicalTargetMap = identicalTargetMap,
                forceCleanupEmptyAlbum = forceCleanupEmptyAlbum,
                deleteEmptyAlbumOverride = deleteEmptyAlbumOverride,
                allowUnverifiedNonIdentical = allowUnverifiedNonIdentical
            )
        }
        if (deletedCount == null) {
            // Another operation owns the registry. Never run the wipe without the lock.
            runOnUiThread {
                ForegroundOperationRegistry.showOperationInProgressWarning(this)
                onComplete(0)
            }
            return@ensureBackgroundThread
        }
        if (skipOpId.isNotEmpty()) {
            OperationJournal.clear(skipOpId)
        }
        runOnUiThread { onComplete(deletedCount) }
    }
}

private fun BaseSimpleActivity.showSkippedCryptoFilesConfirmDialog(
    hasIdenticalSkipped: Boolean,
    hasUserSkipped: Boolean,
    skipOpId: String,
    onPerformDelete: () -> Unit,
    onKeepComplete: () -> Unit
) {
    val binding = DialogSkippedCryptoFilesBinding.inflate(layoutInflater)
    binding.skippedCryptoFilesMessage.text = getString(
        resolveSkippedCryptoMessageRes(
            isEncrypt = true,
            conflictHandlingMode = config.conflictHandlingMode,
            hasUserSkipped = hasUserSkipped,
            hasIdenticalSkipped = hasIdenticalSkipped
        )
    )

    var handled = false
    val clearPendingDecision = {
        if (skipOpId.isNotEmpty()) {
            ensureBackgroundThread { OperationJournal.clear(skipOpId) }
        }
    }
    getAlertDialogBuilder()
        .setNegativeButton(org.fossify.commons.R.string.delete, null)
        .setPositiveButton(R.string.skipped_crypto_files_keep) { _, _ ->
            handled = true
            if (!binding.skippedCryptoFilesAlwaysAsk.isChecked) {
                config.skippedEncryptFilesMode = CRYPTO_SKIPPED_FILES_KEEP
            }
            clearPendingDecision()
            onKeepComplete()
        }
        .setOnCancelListener {
            if (!handled) {
                handled = true
                clearPendingDecision()
                onKeepComplete()
            }
        }
        .apply {
            setupDialogStuff(binding.root, this) { alertDialog ->
                binding.root.normalizeCustomFontLineHeightRecursively()
                alertDialog.applyScreenCapturePolicy()
                val deleteBtn = alertDialog.getButton(AlertDialog.BUTTON_NEGATIVE)
                val dangerText = SettingsCardUi.dangerTextColor(
                    AppearanceManager.resolve(this@showSkippedCryptoFilesConfirmDialog, config)
                )
                deleteBtn?.setTextColor(dangerText)
                deleteBtn?.setOnClickListener {
                    showDeleteSkippedFilesConfirmation(
                        activity = this@showSkippedCryptoFilesConfirmDialog,
                        onConfirm = {
                            handled = true
                            if (!binding.skippedCryptoFilesAlwaysAsk.isChecked) {
                                config.skippedEncryptFilesMode = CRYPTO_SKIPPED_FILES_DELETE
                            }
                            alertDialog.dismiss()
                            onPerformDelete()
                        }
                    )
                }
            }
        }
}
