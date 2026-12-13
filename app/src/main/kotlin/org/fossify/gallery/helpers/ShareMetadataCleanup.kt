package org.fossify.gallery.helpers

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import java.io.File

internal data class PendingUriCleanupPlan(
    val expiredEntries: List<String>,
    val activeEntries: Set<String>,
    val earliestRemainingDelayMs: Long?
)

/**
 * Pure TTL planning and orphan-sweeping helpers for [ShareMetadataSanitizer].
 */
internal object ShareMetadataCleanup {
    private const val MILLIS_PER_SECOND = 1000L
    private const val ORPHAN_SAFETY_MARGIN_MS = 60L * 1000L
    private const val NOMEDIA_NAME = ".nomedia"

    fun parsePendingEntry(entry: String): Pair<String, Long> {
        val sep = entry.lastIndexOf('|')
        if (sep <= 0) return entry to 0L
        val uriPart = entry.substring(0, sep)
        val timestamp = entry.substring(sep + 1).toLongOrNull() ?: 0L
        return uriPart to timestamp
    }

    fun planPendingCleanup(
        entries: Set<String>,
        nowMs: Long,
        ttlMs: Long
    ): PendingUriCleanupPlan {
        if (entries.isEmpty()) {
            return PendingUriCleanupPlan(emptyList(), emptySet(), null)
        }
        val expired = ArrayList<String>()
        val active = LinkedHashSet<String>()
        var earliestRemaining: Long? = null

        for (entry in entries) {
            val (uriStr, createdAtMs) = parsePendingEntry(entry)
            if (uriStr.isBlank()) continue
            val ageMs = nowMs - createdAtMs
            if (createdAtMs <= 0L || ageMs >= ttlMs) {
                expired.add(entry)
            } else {
                active.add(entry)
                val remaining = (ttlMs - ageMs).coerceAtLeast(0L)
                earliestRemaining = if (earliestRemaining == null) {
                    remaining
                } else {
                    minOf(earliestRemaining, remaining)
                }
            }
        }
        return PendingUriCleanupPlan(expired, active, earliestRemaining)
    }

    @Suppress("TooGenericExceptionCaught")
    fun deleteMediaUriOrConfirmGone(context: Context, uri: Uri): Boolean {
        val resolver = runCatching { context.contentResolver }.getOrNull() ?: return true
        return try {
            val deletedRows = resolver.delete(uri, null, null)
            deletedRows > 0 || !mediaUriExists(resolver, uri)
        } catch (_: SecurityException) {
            !mediaUriExists(resolver, uri)
        } catch (_: IllegalArgumentException) {
            true
        } catch (_: Throwable) {
            false
        }
    }

    private fun mediaUriExists(resolver: ContentResolver, uri: Uri): Boolean {
        return runCatching {
            resolver.query(uri, arrayOf(MediaStore.MediaColumns._ID), null, null, null)?.use { cursor ->
                cursor.moveToFirst()
            } ?: false
        }.getOrDefault(true)
    }

    /**
     * Deletes expired files directly inside a dedicated share directory (excluding `.nomedia`).
     * Serves as a safety net for untracked/legacy files when direct filesystem access is available.
     */
    fun sweepExpiredFilesInDirectory(
        dir: File,
        nowMs: Long,
        ttlMs: Long
    ): Int {
        if (!dir.exists() || !dir.isDirectory) return 0
        var deletedCount = 0
        val children = dir.listFiles() ?: return 0
        for (child in children) {
            if (!child.isFile || child.name == NOMEDIA_NAME) continue
            val modifiedAt = child.lastModified()
            if (modifiedAt <= 0L || nowMs - modifiedAt >= ttlMs) {
                if (runCatching { child.delete() }.getOrDefault(false)) {
                    deletedCount++
                }
            }
        }
        return deletedCount
    }

    /**
     * Sweeps expired MediaStore rows under the dedicated share folders that were never recorded
     * in preferences (e.g. process death mid-write or stuck `IS_PENDING = 1` entries).
     */
    fun sweepOrphanMediaStoreEntries(
        context: Context,
        nowMs: Long,
        ttlMs: Long,
        imageRelativePath: String,
        videoRelativePath: String
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        val resolver = runCatching { context.contentResolver }.getOrNull() ?: return
        val cutoffSeconds = (nowMs - ttlMs - ORPHAN_SAFETY_MARGIN_MS).coerceAtLeast(0L) / MILLIS_PER_SECOND
        if (cutoffSeconds <= 0L) return

        sweepCollection(resolver, MediaStore.Images.Media.EXTERNAL_CONTENT_URI, imageRelativePath, cutoffSeconds)
        sweepCollection(resolver, MediaStore.Video.Media.EXTERNAL_CONTENT_URI, videoRelativePath, cutoffSeconds)
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun sweepCollection(
        resolver: ContentResolver,
        collectionUri: Uri,
        relativePath: String,
        cutoffSeconds: Long
    ) {
        val projection = arrayOf(MediaStore.MediaColumns._ID)
        val selection = "(${MediaStore.MediaColumns.RELATIVE_PATH} = ? OR " +
            "${MediaStore.MediaColumns.RELATIVE_PATH} = ?) AND " +
            "${MediaStore.MediaColumns.DISPLAY_NAME} != ? AND " +
            "${MediaStore.MediaColumns.DATE_ADDED} > 0 AND " +
            "${MediaStore.MediaColumns.DATE_ADDED} <= ?"
        val args = arrayOf("$relativePath/", relativePath, NOMEDIA_NAME, cutoffSeconds.toString())

        val staleUris = ArrayList<Uri>()
        try {
            val cursor = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val queryArgs = Bundle().apply {
                    putString(ContentResolver.QUERY_ARG_SQL_SELECTION, selection)
                    putStringArray(ContentResolver.QUERY_ARG_SQL_SELECTION_ARGS, args)
                    putInt(MediaStore.QUERY_ARG_MATCH_PENDING, MediaStore.MATCH_INCLUDE)
                }
                resolver.query(collectionUri, projection, queryArgs, null)
            } else {
                @Suppress("DEPRECATION")
                val queryUri = MediaStore.setIncludePending(collectionUri)
                resolver.query(queryUri, projection, selection, args, null)
            }
            cursor?.use {
                val idIdx = it.getColumnIndex(MediaStore.MediaColumns._ID)
                if (idIdx < 0) return@use
                while (it.moveToNext()) {
                    staleUris.add(ContentUris.withAppendedId(collectionUri, it.getLong(idIdx)))
                }
            }
        } catch (_: Throwable) {
            // Best-effort orphan sweep.
        }
        for (itemUri in staleUris) {
            try {
                resolver.delete(itemUri, null, null)
            } catch (_: Throwable) {
                // Ignore per-item deletion failures.
            }
        }
    }
}
