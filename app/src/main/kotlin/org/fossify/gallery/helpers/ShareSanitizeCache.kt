package org.fossify.gallery.helpers

import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import java.io.File

/**
 * In-memory reuse cache for recently sanitized share copies. Avoids remuxing large videos twice
 * when the user dismisses the share sheet or immediately shares to a second app.
 *
 * Entries expire for reuse after [MAX_REUSE_AGE_MS] (10 min), guaranteeing at least 20 min of the
 * 30-min cleanup window remains for the receiving app. Callers MUST still verify URI readability
 * outside [lock] before handing out a cached URI (the file may have been removed externally).
 */
internal object ShareSanitizeCache {

    /** 10 minutes: guarantees >= 20 min left out of the 30-minute cleanup TTL. */
    internal const val MAX_REUSE_AGE_MS = 10 * 60 * 1000L

    internal const val MAX_ENTRIES = 32
    private const val INITIAL_CAPACITY = 16
    private const val LOAD_FACTOR = 0.75f

    internal data class Key(
        val path: String,
        val size: Long,
        val lastModified: Long,
        val mode: Int
    )

    internal data class Entry(
        val uriString: String,
        val createdAtMs: Long
    )

    private val lock = Any()
    private val entries = object : LinkedHashMap<Key, Entry>(INITIAL_CAPACITY, LOAD_FACTOR, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Key, Entry>?): Boolean =
            size > MAX_ENTRIES
    }

    internal fun isReusable(
        createdAtMs: Long,
        nowMs: Long,
        maxAgeMs: Long = MAX_REUSE_AGE_MS
    ): Boolean {
        val ageMs = nowMs - createdAtMs
        return ageMs in 0L..maxAgeMs
    }

    internal fun getFresh(key: Key, nowMs: Long = System.currentTimeMillis()): String? {
        synchronized(lock) {
            val entry = entries[key] ?: return null
            if (!isReusable(entry.createdAtMs, nowMs)) {
                entries.remove(key)
                return null
            }
            return entry.uriString
        }
    }

    internal fun put(key: Key, uriString: String, createdAtMs: Long = System.currentTimeMillis()) {
        synchronized(lock) {
            entries[key] = Entry(uriString = uriString, createdAtMs = createdAtMs)
        }
    }

    internal fun removeKey(key: Key) {
        synchronized(lock) {
            entries.remove(key)
        }
    }

    internal fun removeUri(uriString: String) {
        synchronized(lock) {
            val iterator = entries.entries.iterator()
            while (iterator.hasNext()) {
                if (iterator.next().value.uriString == uriString) {
                    iterator.remove()
                }
            }
        }
    }

    internal fun clear() {
        synchronized(lock) {
            entries.clear()
        }
    }

    internal fun resolveKey(
        context: Context,
        source: File,
        isVideo: Boolean,
        mode: Int
    ): Key? {
        val stats = resolveSourceStats(context, source, isVideo) ?: return null
        return Key(path = source.absolutePath, size = stats.first, lastModified = stats.second, mode = mode)
    }

    /**
     * Returns a verified, still-readable cached URI for [key], or null if missing, older than
     * [MAX_REUSE_AGE_MS], or no longer readable on disk (evicting stale entries automatically).
     */
    internal fun getVerifiedReusableUri(context: Context, key: Key?): String? {
        if (key == null) return null
        val cachedUri = getFresh(key) ?: return null
        if (isUriReadableAndNonEmpty(context, Uri.parse(cachedUri))) return cachedUri
        removeKey(key)
        return null
    }
}

private const val MILLIS_PER_SECOND = 1000L

private fun resolveSourceStats(
    context: Context,
    source: File,
    isVideo: Boolean
): Pair<Long, Long>? {
    if (source.isFile) {
        val size = source.length()
        val lastModified = source.lastModified()
        if (size > 0L && lastModified > 0L) {
            return size to lastModified
        }
    }
    return queryMediaStoreStats(context, source, isVideo)
}

private fun isUriReadableAndNonEmpty(context: Context, uri: Uri): Boolean {
    return runCatching {
        context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
            val statSize = pfd.statSize
            if (statSize > 0L) return@use true
            if (statSize == 0L) return@use false
            // Unknown stat size: probe one byte to confirm real content is readable.
            android.os.ParcelFileDescriptor.AutoCloseInputStream(pfd).use { input ->
                input.read() >= 0
            }
        } ?: false
    }.getOrDefault(false)
}

@Suppress("DEPRECATION")
private fun queryMediaStoreStats(
    context: Context,
    source: File,
    isVideo: Boolean
): Pair<Long, Long>? {
    val collection = if (isVideo) {
        MediaStore.Video.Media.EXTERNAL_CONTENT_URI
    } else {
        MediaStore.Images.Media.EXTERNAL_CONTENT_URI
    }
    val projection = arrayOf(
        MediaStore.MediaColumns.SIZE,
        MediaStore.MediaColumns.DATE_MODIFIED
    )
    return runCatching {
        context.contentResolver.query(
            collection,
            projection,
            "${MediaStore.MediaColumns.DATA} = ?",
            arrayOf(source.absolutePath),
            null
        )?.use { cursor ->
            if (!cursor.moveToFirst()) return@use null
            val size = cursor.getLong(0)
            val dateModifiedSec = cursor.getLong(1)
            if (size > 0L && dateModifiedSec > 0L) {
                size to (dateModifiedSec * MILLIS_PER_SECOND)
            } else {
                null
            }
        }
    }.getOrNull()
}
