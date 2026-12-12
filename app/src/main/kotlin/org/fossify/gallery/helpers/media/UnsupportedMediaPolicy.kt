package org.fossify.gallery.helpers.media

import android.os.Build

/**
 * Extensions MediaStore does not index on this API level: SVG is never
 * indexed, AVIF only from API 31, and JPEG XL only from API 34. A folder
 * containing such files must also be scanned through the filesystem,
 * otherwise a partially indexed folder (e.g. one MediaStore-indexed AVIF
 * next to several unindexed JXL files) suppresses the scan fallback and
 * the unindexed files disappear from the listing.
 *
 * AVIF itself decodes on every API level via the bundled CrabbyAvif/dav1d
 * decoder, so there is no unsupported-AVIF gate anymore; this only tracks
 * MediaStore's indexing, which is an OS property of the API level.
 */
internal object UnsupportedMediaPolicy {

    fun isMediaStoreUnindexedName(fileName: String, sdkInt: Int = Build.VERSION.SDK_INT): Boolean =
        when {
            fileName.endsWith(".svg", ignoreCase = true) -> true
            fileName.endsWith(".jxl", ignoreCase = true) -> sdkInt < Build.VERSION_CODES.UPSIDE_DOWN_CAKE
            fileName.endsWith(".avif", ignoreCase = true) -> sdkInt < Build.VERSION_CODES.S
            else -> false
        }
}
