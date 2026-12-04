package org.fossify.gallery

import org.fossify.gallery.helpers.NoMediaRestrictionPolicy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class NoMediaRestrictionPolicyTest {

    @Test
    fun `detects EPERM on top-level public directory on Android 11+`() {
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
    fun `does not flag nested subfolder`() {
        val error = IOException("open failed: EPERM (Operation not permitted)")
        assertFalse(
            NoMediaRestrictionPolicy.isSystemRestrictedError(
                error = error,
                folderPath = "/storage/emulated/0/DCIM/MyAlbum",
                storageBasePath = "/storage/emulated/0",
                isAndroid11Plus = true,
                hasAllFilesAccess = true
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
    fun `detects EINVAL or unable to create on top-level Audiobooks with root base fallback`() {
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

        assertFalse(
            NoMediaRestrictionPolicy.isSystemRestrictedError(
                error = einvalError,
                folderPath = "/storage/emulated/0/Audiobooks/Sub",
                storageBasePath = "/",
                isAndroid11Plus = true,
                hasAllFilesAccess = true
            )
        )
    }
}
