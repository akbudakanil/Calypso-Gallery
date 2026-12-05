package org.fossify.gallery.helpers

import android.system.ErrnoException
import android.system.OsConstants
import java.io.IOException

object NoMediaRestrictionPolicy {
    private val nonRestrictionErrorMarkers = setOf(
        "read-only",
        "erofs",
        "no space left",
        "enospc",
        "disk quota",
        "edquot",
    )

    private val primaryEmulatedStorageRegex = Regex("^/storage/emulated/\\d+(?:/.*)?$")
    private val sdcardStorageRegex = Regex("^/sdcard(?:/.*)?$")

    fun isSystemRestrictedError(
        error: Throwable?,
        folderPath: String,
        storageBasePath: String,
        isAndroid11Plus: Boolean,
        hasAllFilesAccess: Boolean,
        folderExists: Boolean = true
    ): Boolean {
        if (!isAndroid11Plus || !hasAllFilesAccess) {
            return false
        }
        if (!folderExists || error == null) {
            return false
        }
        if (!isPrimarySharedStorage(folderPath, storageBasePath)) {
            return false
        }
        if (isNonRestrictionFilesystemError(error)) {
            return false
        }
        return hasRestrictionExceptionType(error)
    }

    private fun hasRestrictionExceptionType(error: Throwable): Boolean {
        var current: Throwable? = error
        while (current != null) {
            if (current is SecurityException || current is IOException || current is ErrnoException) {
                return true
            }
            current = current.cause
        }
        return false
    }

    private fun isNonRestrictionFilesystemError(error: Throwable): Boolean {
        var current: Throwable? = error
        while (current != null) {
            if (current is ErrnoException) {
                when (current.errno) {
                    OsConstants.EROFS, OsConstants.ENOSPC, OsConstants.EDQUOT -> return true
                }
            }
            val msg = current.message?.lowercase()
            if (msg != null && nonRestrictionErrorMarkers.any(msg::contains)) {
                return true
            }
            current = current.cause
        }
        return false
    }

    internal fun isPrimarySharedStorage(folderPath: String, storageBasePath: String): Boolean {
        val normalizedPath = folderPath.trimEnd('/')
        val normalizedBase = storageBasePath.trimEnd('/')
        return isPrimaryStoragePath(normalizedPath) || isPrimaryStoragePath(normalizedBase)
    }

    private fun isPrimaryStoragePath(path: String): Boolean {
        if (path.isEmpty()) return false
        return primaryEmulatedStorageRegex.matches(path) || sdcardStorageRegex.matches(path)
    }
}
