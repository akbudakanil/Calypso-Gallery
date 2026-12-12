package org.fossify.gallery.helpers.media

import android.graphics.Bitmap
import android.os.Build
import android.util.Log

private const val TAG = "IsolatedMediaDecoder"

internal fun probeAvifBounds(bytes: ByteArray): Pair<Int, Int>? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
    probePlatformBounds(bytes)?.let { return it }
    val decoded = decodeWithImageDecoder(
        bytes,
        IsolatedFormatSniffer.MAX_OUTPUT_DIMENSION,
        IsolatedFormatSniffer.MAX_OUTPUT_DIMENSION,
    ) ?: run {
        Log.e(TAG, "AVIF bounds probe produced no bitmap")
        return null
    }
    return try {
        decoded.width to decoded.height
    } finally {
        decoded.recycle()
    }
}

internal fun decodeAvif(bytes: ByteArray, targetW: Int, targetH: Int): Bitmap? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
    val decoded = decodeWithImageDecoder(bytes, targetW, targetH)
    if (decoded == null) {
        Log.e(TAG, "AVIF decode returned no bitmap")
    }
    return decoded
}
