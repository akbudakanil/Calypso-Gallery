package org.fossify.gallery.extensions

import android.content.ContentValues
import android.provider.MediaStore.Files
import android.util.Log
import org.fossify.commons.activities.BaseSimpleActivity
import org.fossify.commons.extensions.getBasePath
import org.fossify.commons.extensions.getDocumentFile
import org.fossify.commons.extensions.getDoesFilePathExist
import org.fossify.commons.extensions.needsStupidWritePermissions
import org.fossify.commons.extensions.rescanPaths
import org.fossify.commons.extensions.toast
import org.fossify.commons.helpers.NOMEDIA
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.commons.helpers.isRPlus
import org.fossify.gallery.BuildConfig
import org.fossify.gallery.R
import org.fossify.gallery.helpers.NoMediaRestrictionPolicy
import java.io.File
import java.io.FileOutputStream

private const val TAG = "AddNoMedia"

sealed interface NoMediaResult {
    data object Success : NoMediaResult
    data object BlockedBySystemRestriction : NoMediaResult
    data class Failed(val error: Throwable?) : NoMediaResult
}

/**
 * Hides the album at [path] by creating a `.nomedia` file in it. [callback] is always invoked on the UI thread,
 * whether the file could be created or not. File I/O never runs on the UI thread, and callers may invoke this from
 * either thread.
 */
fun BaseSimpleActivity.addNoMedia(path: String, callback: (NoMediaResult) -> Unit) {
    ensureBackgroundThread {
        val file = File(path, NOMEDIA)
        val error = createNoMediaDirect(file)
        if (error == null) {
            onNoMediaCreated(path, file) {
                callback(NoMediaResult.Success)
            }
        } else if (needsStupidWritePermissions(path) && !isDirectWriteAllowed()) {
            runOnUiThread { addNoMediaViaSaf(path, file, callback) }
        } else {
            if (BuildConfig.DEBUG) Log.e(TAG, "Could not create $file", error)
            val isBlocked = NoMediaRestrictionPolicy.isSystemRestrictedError(
                error = error,
                folderPath = path,
                storageBasePath = path.getBasePath(this),
                isAndroid11Plus = isRPlus(),
                hasAllFilesAccess = isDirectWriteAllowed()
            )
            runOnUiThread {
                if (isBlocked) {
                    callback(NoMediaResult.BlockedBySystemRestriction)
                } else {
                    toast(R.string.nomedia_create_failed)
                    callback(NoMediaResult.Failed(error))
                }
            }
        }
    }
}

// With "all files access" a plain File write always works, even where the SAF-only heuristics say otherwise.
private fun BaseSimpleActivity.isDirectWriteAllowed(): Boolean =
    !isRPlus() || android.os.Environment.isExternalStorageManager()

/** Returns null on success (file exists afterwards), or the failure cause. */
private fun BaseSimpleActivity.createNoMediaDirect(file: File): Throwable? {
    return try {
        if (getDoesFilePathExist(file.absolutePath) || file.exists()) {
            return null
        }
        file.parentFile?.takeIf { !it.exists() }?.mkdirs()
        if (file.createNewFile() || file.exists()) {
            null
        } else {
            FileOutputStream(file).close()
            if (file.exists()) null else java.io.IOException("Unable to create ${file.absolutePath}")
        }
    } catch (e: java.io.IOException) {
        e
    } catch (e: SecurityException) {
        e
    }
}

private fun BaseSimpleActivity.onNoMediaCreated(path: String, file: File, callback: () -> Unit) {
    config.addKnownHiddenFolder(path)
    addNoMediaIntoMediaStore(file.absolutePath)
    runOnUiThread { callback() }
}

private fun BaseSimpleActivity.addNoMediaViaSaf(path: String, file: File, callback: (NoMediaResult) -> Unit) {
    handleSAFDialog(file.absolutePath) { granted ->
        if (!granted) {
            callback(NoMediaResult.Failed(null))
            return@handleSAFDialog
        }
        ensureBackgroundThread {
            val dir = getDocumentFile(path)
            val created = dir?.exists() == true && dir.isDirectory && dir.createFile("", NOMEDIA) != null
            if (created) {
                config.addKnownHiddenFolder(path)
                addNoMediaIntoMediaStore(file.absolutePath)
            }
            runOnUiThread {
                if (!created) {
                    toast(R.string.nomedia_create_failed)
                }
                callback(if (created) NoMediaResult.Success else NoMediaResult.Failed(null))
            }
        }
    }
}

fun BaseSimpleActivity.addNoMediaIntoMediaStore(path: String) {
    try {
        val content = ContentValues().apply {
            put(Files.FileColumns.TITLE, NOMEDIA)
            put(Files.FileColumns.DATA, path)
            put(Files.FileColumns.MEDIA_TYPE, Files.FileColumns.MEDIA_TYPE_NONE)
        }
        contentResolver.insert(Files.getContentUri("external"), content)
    } catch (ignored: Exception) {
        // Best effort only: the .nomedia file already exists; MediaStore may reject manual inserts (Android 10+).
        try {
            rescanPaths(arrayListOf(path))
        } catch (ignoredToo: Exception) {
            // ignore
        }
    }
}
