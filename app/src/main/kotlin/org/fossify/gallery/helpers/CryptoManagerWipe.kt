package org.fossify.gallery.helpers

import android.content.Context
import android.os.Environment
import android.provider.MediaStore
import android.system.Os
import com.bumptech.glide.Glide
import org.fossify.commons.extensions.*
import org.fossify.commons.helpers.*
import org.fossify.gallery.extensions.config
import org.fossify.gallery.extensions.deleteDBPaths
import org.fossify.gallery.extensions.deleteVirtualAlbumItemFromAllAlbums
import org.fossify.gallery.extensions.directoryDB
import org.fossify.gallery.extensions.mediaDB
import java.io.*
import java.security.SecureRandom
import android.media.MediaScannerConnection
import android.os.Build
import org.fossify.gallery.databases.GalleryDatabase
import org.fossify.gallery.extensions.favoritesDB
import org.fossify.gallery.helpers.operations.ForegroundOperationRegistry
import org.fossify.gallery.helpers.operations.isSourceConfirmedAbsent

/**
 * Extracted from [CryptoManager]. Feature group: CryptoManagerWipe.
 */

// ==================== ANTI-RECOVERY / SECURE WIPE ====================

private val pendingWipeLock = Any()

private val pendingWipeRetryScheduled = java.util.concurrent.atomic.AtomicBoolean(false)

internal fun CryptoManager.getPendingWipeJournalFile(context: Context): File {
    return File(context.filesDir, "pending_wipe_journal.txt")
}


internal fun CryptoManager.appendPendingWipe(context: Context, path: String) {
    synchronized(pendingWipeLock) {
        try {
            val file = getPendingWipeJournalFile(context)
            file.parentFile?.let { if (!it.exists()) it.mkdirs() }
            val existing = if (file.exists()) {
                file.readLines(Charsets.UTF_8).map { it.trim() }.filter { it.isNotEmpty() }
            } else {
                emptyList()
            }
            if (path in existing) return
            FileOutputStream(file, true).use { fos ->
                fos.write((path + "\n").toByteArray(Charsets.UTF_8))
                fos.flush()
                runCatching { fos.fd.sync() }
            }
        } catch (_: Exception) {}
    }
}


internal fun CryptoManager.removePendingWipe(context: Context, path: String) {
    synchronized(pendingWipeLock) {
        try {
            val file = getPendingWipeJournalFile(context)
            if (!file.exists()) return
            val lines = file.readLines(Charsets.UTF_8).map { it.trim() }.filter { it.isNotEmpty() && it != path }
            if (lines.isEmpty()) {
                secureWipeAndDeleteFile(file, null, syncParentDir = false, purgeTraces = false)
            } else {
                FileOutputStream(file, false).use { fos ->
                    fos.write((lines.joinToString("\n") + "\n").toByteArray(Charsets.UTF_8))
                    fos.flush()
                    runCatching { fos.fd.sync() }
                }
            }
        } catch (_: Exception) {}
    }
}


fun CryptoManager.processPendingWipeJournal(context: Context) {
    ensureBackgroundThread {
        processPendingWipeJournalSync(context)
    }
}


internal fun CryptoManager.processPendingWipeJournalSync(context: Context): Int {
    val hasPendingEntries = synchronized(pendingWipeLock) {
        val file = getPendingWipeJournalFile(context)
        file.exists() && file.length() > 0L
    }
    if (!hasPendingEntries) return 0

    val wiped = ForegroundOperationRegistry.withOperation(context, "pending-wipe") {
        try {
            val snapshot = synchronized(pendingWipeLock) {
                val file = getPendingWipeJournalFile(context)
                if (!file.exists()) emptyList()
                else file.readLines(Charsets.UTF_8).map { it.trim() }.filter { it.isNotEmpty() }
            }
            if (snapshot.isEmpty()) return@withOperation 0

            var wipedCount = 0
            for (trimmed in snapshot) {
                if (ForegroundOperationRegistry.isCancelled) {
                    break
                }
                val target = File(trimmed)
                if (isSourceConfirmedAbsent(target)) {
                    removePendingWipe(context, trimmed)
                } else if (target.exists() && secureWipeAndDeleteFile(target, context)) {
                    wipedCount++
                }
            }
            wipedCount
        } catch (_: Exception) {
            0
        }
    }
    if (wiped == null) {
        // Another operation (e.g. startup recovery maintenance) won the registry race; retry
        // once idle instead of leaving the secure wipes for the next process start.
        schedulePendingWipeRetry(context)
    }
    return wiped ?: 0
}

private fun schedulePendingWipeRetry(context: Context) {
    if (!pendingWipeRetryScheduled.compareAndSet(false, true)) return
    val appContext = context.applicationContext
    lateinit var retry: () -> Unit
    retry = {
        ForegroundOperationRegistry.removeIdleListener(retry)
        pendingWipeRetryScheduled.set(false)
        ensureBackgroundThread { CryptoManager.processPendingWipeJournalSync(appContext) }
    }
    ForegroundOperationRegistry.addIdleListener(retry)
    if (!ForegroundOperationRegistry.isActive) {
        retry.invoke()
    }
}


fun CryptoManager.purgeMediaTracesPreservingReferences(context: Context, plaintextPath: String) {
    purgeSinglePlaintextFileTraces(context, plaintextPath)
}


fun CryptoManager.purgeTracesForFile(context: Context, plaintextPath: String) {
    purgeMediaTracesPreservingReferences(context, plaintextPath)

    try {
        val hadFav = context.favoritesDB.getFavorite(plaintextPath) != null
        context.favoritesDB.deleteFavoritePath(plaintextPath)
        if (hadFav) {
            ReferenceBackupManager.saveFavorites(context)
        }
        // The extension also rewrites the backup files, so they stay in sync with the database.
        context.deleteVirtualAlbumItemFromAllAlbums(plaintextPath)
    } catch (_: Exception) {}
}


fun CryptoManager.purgeFolderTraces(context: Context, folderPath: String) {
    val cleanPath = folderPath.trimEnd('/', '\\')
    if (cleanPath.isEmpty()) return
    purgeFolderPlaintextTraces(context, cleanPath)

    runCatching {
        val filesRoot = runCatching { context.filesDir }.getOrNull() ?: return@runCatching
        val recycleBin = File(filesRoot, RECYCLE_BIN)
        if (recycleBin.exists() && recycleBin.isDirectory) {
            recycleBin.listFiles()?.filter { it.absolutePath.contains(cleanPath) }?.forEach { binFile ->
                secureWipeAndDeleteFile(binFile, null)
            }
        }
    }
}


@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
internal fun CryptoManager.clearMemoryImageCaches(context: Context) {
    runCatching { SeekableExtractorsFactory.clearEncryptedCache() }
    val appContext = context.applicationContext ?: context
    val clearMemory = {
        try {
            Glide.get(appContext).clearMemory()
        } catch (_: Exception) {}
    }
    val mainLooper = runCatching { android.os.Looper.getMainLooper() }.getOrNull()
    if (mainLooper != null && android.os.Looper.myLooper() == mainLooper) {
        clearMemory()
    } else if (mainLooper != null) {
        try {
            android.os.Handler(mainLooper).post(clearMemory)
        } catch (_: Exception) {}
    }
}


internal fun CryptoManager.getAppPlaintextCacheDirs(appContext: Context): List<File> {
    val cacheRoot = runCatching { appContext.cacheDir }.getOrNull()
    val extCacheRoot = runCatching { appContext.externalCacheDir }.getOrNull()
    val extFilesRoot = runCatching { appContext.getExternalFilesDir(null) }.getOrNull()
    val candidates = LinkedHashSet<File>()
    if (cacheRoot != null) {
        candidates.add(File(cacheRoot, "image_manager_disk_cache"))
        candidates.add(File(cacheRoot, "picasso-cache"))
        candidates.add(File(cacheRoot, "glide"))
        candidates.add(File(cacheRoot, TEMP_FOLDER_NAME))
        candidates.add(File(cacheRoot, ShareMetadataSanitizer.SHARE_TEMP_DIR))
        candidates.add(File(cacheRoot, ShareMetadataSanitizer.LEGACY_SHARE_TEMP_DIR))
        candidates.add(File(cacheRoot, InPlaceMetadataSanitizer.STAGING_DIR_NAME))
    }
    if (extCacheRoot != null) {
        candidates.add(extCacheRoot)
    }
    if (extFilesRoot != null) {
        candidates.add(File(extFilesRoot, ShareMetadataSanitizer.SHARE_TEMP_DIR))
        candidates.add(File(extFilesRoot, ShareMetadataSanitizer.LEGACY_SHARE_TEMP_DIR))
    }
    return candidates.toList()
}


internal fun CryptoManager.secureWipeDirectoryContents(dir: File, deleteRoot: Boolean = false) {
    if (!dir.exists() || !dir.isDirectory) return
    dir.walkBottomUp().forEach { f ->
        if (f.isFile) {
            secureWipeFileInternal(f)
            f.delete()
        } else if (f.isDirectory && (deleteRoot || f != dir)) {
            f.delete()
        }
    }
    syncDir(if (deleteRoot) dir.parentFile else dir)
}


internal fun CryptoManager.wipeAppDiskCachesSync(appContext: Context) {
    runCatching {
        getAppPlaintextCacheDirs(appContext).forEach { dir ->
            secureWipeDirectoryContents(dir, deleteRoot = false)
        }
    }
    runCatching { Glide.get(appContext).clearDiskCache() }
    runCatching {
        getAppPlaintextCacheDirs(appContext).forEach { dir ->
            secureWipeDirectoryContents(dir, deleteRoot = false)
        }
    }
    runCatching { GalleryDatabase.scrubDatabaseIfPresent(appContext) }
}


@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
fun CryptoManager.clearAppImageCaches(context: Context) {
    clearMemoryImageCaches(context)
    val appContext = context.applicationContext ?: context
    val mainLooper = runCatching { android.os.Looper.getMainLooper() }.getOrNull()
    val isOnMainThread = mainLooper != null && android.os.Looper.myLooper() == mainLooper
    if (!isOnMainThread) {
        wipeAppDiskCachesSync(appContext)
    } else {
        ensureBackgroundThread {
            wipeAppDiskCachesSync(appContext)
        }
    }
}


fun CryptoManager.secureWipeAndDeleteFile(context: Context, file: File): Boolean {
    return secureWipeAndDeleteFile(file, context)
}


fun CryptoManager.secureWipeAndDeleteFile(
    file: File,
    context: Context? = null,
    syncParentDir: Boolean = true,
    purgeTraces: Boolean = true
): Boolean {
    fun perform(): Boolean {
        val originalPath = file.absolutePath
        if (!file.exists()) {
            if (context != null) removePendingWipe(context, originalPath)
            return true
        }

        if (context != null) {
            appendPendingWipe(context, originalPath)
        }

        val wiped = secureWipeFileInternal(file)
        if (!wiped) {
            return false
        }

        var deleted = file.delete()
        if (!deleted && context != null) {
            deleted = context.tryFastDocumentDelete(originalPath, false)
        }

        if (syncParentDir) {
            syncDir(file.parentFile)
        }

        if (purgeTraces && context != null) {
            runCatching { purgeTracesForFile(context, originalPath) }
        }

        if (deleted && context != null) {
            removePendingWipe(context, originalPath)
        }

        return deleted
    }

    return if (context != null) {
        ForegroundOperationRegistry.withOperation(context, "secure-wipe") { perform() } ?: false
    } else {
        perform()
    }
}


fun CryptoManager.deleteEncryptedFile(context: Context, file: File): Boolean {
    val path = file.absolutePath
    metadataCache.remove(path)
    if (!file.exists()) return true
    var deleted = file.delete()
    if (!deleted) {
        deleted = context.tryFastDocumentDelete(path, false)
    }
    return deleted
}


internal fun CryptoManager.secureWipeFileInternal(file: File): Boolean {
    val bufSize = 1024 * 1024 // 1 MiB chunk
    val buf = ByteArray(bufSize)
    return try {
        val length = file.length()
        if (length > 0L) {
            RandomAccessFile(file, "rw").use { raf ->
                val ch = raf.channel
                var rem = length
                var wipedBytes = 0L
                ch.position(0L)
                while (rem > 0L) {
                    val toWrite = minOf(rem, bufSize.toLong()).toInt()
                    secureRandom.nextBytes(buf)
                    val byteBuf = java.nio.ByteBuffer.wrap(buf, 0, toWrite)
                    while (byteBuf.hasRemaining()) {
                        ch.write(byteBuf)
                    }
                    rem -= toWrite
                    wipedBytes += toWrite
                    ForegroundOperationRegistry.touchHeartbeat()
                    CryptoByteProgressScope.reportCleanupBytes(wipedBytes, length)
                }
                ch.force(true)
                ch.truncate(0L)
                ch.force(true)
            }
        }
        true
    } catch (_: Exception) {
        false
    } finally {
        buf.fill(0)
    }
}


internal fun CryptoManager.syncDir(dir: File?) {
    if (dir == null || !dir.exists() || !dir.isDirectory) return
    try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            val fd = android.system.Os.open(dir.absolutePath, android.system.OsConstants.O_RDONLY, 0)
            try {
                android.system.Os.fsync(fd)
            } finally {
                android.system.Os.close(fd)
            }
        }
    } catch (_: Throwable) {
    }
}
