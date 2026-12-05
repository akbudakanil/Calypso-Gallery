package org.fossify.gallery

import org.fossify.gallery.helpers.NoMediaRestrictionPolicy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class NoMediaRestrictionPolicyTest {

    @Test
    fun `detects EPERM on top-level and nested public directories on primary storage`() {
        val error = IOException("open failed: EPERM (Operation not permitted)")
        assertTrue(
            NoMediaRestrictionPolicy.isSystemRestrictedError(
                error = error,
                folderPath = "/storage/emulated/0/Download",
                storageBasePath = "/storage/emulated/0",
                isAndroid11Plus = true,
                hasAllFilesAccess = true
            )
        )
        val missingNoMedia = IOException("open failed: ENOENT (No such file or directory)")
        assertTrue(
            NoMediaRestrictionPolicy.isSystemRestrictedError(
                error = missingNoMedia,
                folderPath = "/storage/emulated/0/Pictures/Screenshots",
                storageBasePath = "/storage/emulated/0",
                isAndroid11Plus = true,
                hasAllFilesAccess = true,
                folderExists = true
            )
        )
        assertTrue(
            NoMediaRestrictionPolicy.isSystemRestrictedError(
                error = error,
                folderPath = "/storage/emulated/0/DCIM/Camera",
                storageBasePath = "/storage/emulated/0",
                isAndroid11Plus = true,
                hasAllFilesAccess = true
            )
        )
    }

    @Test
    fun `detects SecurityException on storage root on Android 11+`() {
        val error = SecurityException("Permission denied")
        assertTrue(
            NoMediaRestrictionPolicy.isSystemRestrictedError(
                error = error,
                folderPath = "/storage/emulated/0",
                storageBasePath = "/storage/emulated/0",
                isAndroid11Plus = true,
                hasAllFilesAccess = true
            )
        )
    }

    @Test
    fun `does not flag external SD card or USB drive paths`() {
        val error = IOException("open failed: EPERM (Operation not permitted)")
        assertFalse(
            NoMediaRestrictionPolicy.isSystemRestrictedError(
                error = error,
                folderPath = "/storage/1234-5678/DCIM/Camera",
                storageBasePath = "/storage/1234-5678",
                isAndroid11Plus = true,
                hasAllFilesAccess = true
            )
        )
        assertFalse(
            NoMediaRestrictionPolicy.isSystemRestrictedError(
                error = error,
                folderPath = "/storage/ABCD-1234/Audiobooks",
                storageBasePath = "/storage/ABCD-1234",
                isAndroid11Plus = true,
                hasAllFilesAccess = true
            )
        )
    }

    @Test
    fun `does not flag read-only filesystem errors as system nomedia restriction`() {
        val erofsError = IOException("open failed: EROFS (Read-only file system)")
        assertFalse(
            NoMediaRestrictionPolicy.isSystemRestrictedError(
                error = erofsError,
                folderPath = "/storage/emulated/0/Pictures",
                storageBasePath = "/storage/emulated/0",
                isAndroid11Plus = true,
                hasAllFilesAccess = true
            )
        )
    }

    @Test
    fun `does not flag missing folder as a system restriction`() {
        val error = IOException("open failed: ENOENT (No such file or directory)")
        assertFalse(
            NoMediaRestrictionPolicy.isSystemRestrictedError(
                error = error,
                folderPath = "/storage/emulated/0/Pictures/Missing",
                storageBasePath = "/storage/emulated/0",
                isAndroid11Plus = true,
                hasAllFilesAccess = true,
                folderExists = false
            )
        )
    }

    @Test
    fun `does not flag out of space filesystem errors as system restriction`() {
        val error = IOException("open failed: ENOSPC (No space left on device)")
        assertFalse(
            NoMediaRestrictionPolicy.isSystemRestrictedError(
                error = error,
                folderPath = "/storage/emulated/0/Pictures",
                storageBasePath = "/storage/emulated/0",
                isAndroid11Plus = true,
                hasAllFilesAccess = true,
                folderExists = true
            )
        )
    }

    @Test
    fun `does not flag below Android 11 or without all files access`() {
        val error = IOException("open failed: EPERM (Operation not permitted)")
        assertFalse(
            NoMediaRestrictionPolicy.isSystemRestrictedError(
                error = error,
                folderPath = "/storage/emulated/0/Pictures",
                storageBasePath = "/storage/emulated/0",
                isAndroid11Plus = false,
                hasAllFilesAccess = true
            )
        )
        assertFalse(
            NoMediaRestrictionPolicy.isSystemRestrictedError(
                error = error,
                folderPath = "/storage/emulated/0/Pictures",
                storageBasePath = "/storage/emulated/0",
                isAndroid11Plus = true,
                hasAllFilesAccess = false
            )
        )
    }

    @Test
    fun `detects EINVAL or unable to create on Audiobooks with root base fallback`() {
        val einvalError = IOException("open failed: EINVAL (Invalid argument)")
        assertTrue(
            NoMediaRestrictionPolicy.isSystemRestrictedError(
                error = einvalError,
                folderPath = "/storage/emulated/0/Audiobooks",
                storageBasePath = "/",
                isAndroid11Plus = true,
                hasAllFilesAccess = true
            )
        )

        val fallbackError = IOException("Unable to create /storage/emulated/0/Audiobooks/.nomedia")
        assertTrue(
            NoMediaRestrictionPolicy.isSystemRestrictedError(
                error = fallbackError,
                folderPath = "/storage/emulated/0/Audiobooks",
                storageBasePath = "/storage/emulated/0",
                isAndroid11Plus = true,
                hasAllFilesAccess = true
            )
        )
    }
}
