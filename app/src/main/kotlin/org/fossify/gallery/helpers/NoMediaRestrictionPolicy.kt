package org.fossify.gallery.helpers

import android.system.ErrnoException
import android.system.OsConstants
import java.io.IOException

object NoMediaRestrictionPolicy {
    private val permissionErrorMarkers = setOf(
        "operation not permitted",
        "permission denied",
        "eperm",
        "eacces",
        "invalid argument",
        "einval",
        "operation not supported",
        "eopnotsupp",
        "unable to create",
    )

    private val primaryEmulatedStorageRegex = Regex("^/storage/emulated/\\d+(?:/.*)?$")
    private val sdcardStorageRegex = Regex("^/sdcard(?:/.*)?$")

    fun isSystemRestrictedError(
        error: Throwable?,
        folderPath: String,
        storageBasePath: String,
        isAndroid11Plus: Boolean,
        hasAllFilesAccess: Boolean
    ): Boolean {
        if (!isAndroid11Plus || !hasAllFilesAccess || error == null) {
            return false
        }
        return isPermissionOrFuseError(error) && isPrimarySharedStorage(folderPath, storageBasePath)
    }

    internal fun isPermissionOrFuseError(error: Throwable): Boolean {
        var current: Throwable? = error
        while (current != null) {
            if (current is SecurityException) {
                return true
            }
            if (isPermissionOrAccessError(current)) {
                return true
            }
            if (current is IOException && isPermissionErrorMessage(current.message)) {
                return true
            }
            current = current.cause
        }
        return false
    }

    private fun isPermissionErrorMessage(message: String?): Boolean {
        val normalizedMessage = message?.lowercase() ?: return false
        return permissionErrorMarkers.any(normalizedMessage::contains)
    }

    private fun isPermissionOrAccessError(error: Throwable): Boolean {
        val errnoError = error as? ErrnoException ?: return false
        return when (errnoError.errno) {
            OsConstants.EPERM, OsConstants.EACCES, OsConstants.EINVAL -> true
            else -> false
        }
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
