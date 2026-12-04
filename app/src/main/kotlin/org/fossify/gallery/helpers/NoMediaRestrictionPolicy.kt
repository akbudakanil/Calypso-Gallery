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
    )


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
        return isPermissionOrFuseError(error) && isRootOrTopLevelFolder(folderPath, storageBasePath)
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
            if (current is IOException) {
                if (isPermissionErrorMessage(current.message)) {
                    return true
                }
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
            OsConstants.EPERM, OsConstants.EACCES -> true
            else -> false
        }
    }

    internal fun isRootOrTopLevelFolder(folderPath: String, storageBasePath: String): Boolean {
        val normalizedPath = folderPath.trimEnd('/')
        val normalizedBase = storageBasePath.trimEnd('/')
        if (normalizedPath == normalizedBase) {
            return true
        }
        if (normalizedBase.isEmpty() || !normalizedPath.startsWith("$normalizedBase/")) {
            return false
        }
        val relativeSegments = normalizedPath
            .removePrefix("$normalizedBase/")
            .split('/')
            .filter { it.isNotEmpty() }
        return relativeSegments.size <= 1
    }
}
