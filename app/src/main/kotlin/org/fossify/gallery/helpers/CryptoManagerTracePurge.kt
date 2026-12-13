package org.fossify.gallery.helpers

import android.content.ContentResolver
import android.content.Context
import android.media.MediaScannerConnection
import android.os.Environment
import android.provider.MediaStore
import com.google.gson.Gson
import org.fossify.gallery.databases.GalleryDatabase
import org.fossify.gallery.extensions.config
import org.fossify.gallery.extensions.deleteDBPaths
import org.fossify.gallery.extensions.directoryDB
import org.fossify.gallery.extensions.mediaDB
import org.fossify.gallery.fragments.VideoFragment
import org.fossify.gallery.helpers.media.IsolatedMetadataCache
import java.io.File

private const val MEDIASTORE_QUERY_CHUNK_SIZE = 200
private const val THUMBNAILS_DIR_NAME = ".thumbnails"

internal fun CryptoManager.purgeSinglePlaintextFileTraces(context: Context, plaintextPath: String) {
    val fileNames = setOf(File(plaintextPath).name).filter { it.isNotEmpty() }.toSet()
    val paths = listOf(plaintextPath)
    purgeMediaStoreAndThumbnails(context, paths, fileNames, cleanFolderPrefix = null, wipeAllInFolderThumbDir = false)
    if (GalleryDatabase.isInitializedOrPresent(context)) {
        runCatching {
            context.mediaDB.deleteMediumPath(plaintextPath)
            GalleryDatabase.getInstance(context.applicationContext).DateTakensDao().deleteDateTaken(plaintextPath)
            context.directoryDB.clearThumbnailPath(plaintextPath)
        }
    }
    purgeRuntimeMemoryTraces(paths, cleanFolderPrefix = null)
    scrubFilePreferencesTraces(context, paths)
    MyWidgetProvider.purgePlaintextWidgetPreviews(context, paths, wipedFolderPrefix = null)
}

internal fun CryptoManager.purgeFolderPlaintextTraces(context: Context, folderPath: String) {
    val cleanPath = folderPath.trimEnd('/', '\\')
    if (cleanPath.isEmpty()) return

    purgeMediaStoreAndThumbnails(context, emptyList(), emptySet(), cleanPath, wipeAllInFolderThumbDir = true)
    if (GalleryDatabase.isInitializedOrPresent(context)) {
        runCatching {
            context.deleteDBPaths(emptyList(), listOf(cleanPath))
            context.directoryDB.deleteDirPath(cleanPath)
            context.directoryDB.deleteDirPrefix(cleanPath)
            context.directoryDB.clearThumbnailPrefix(cleanPath)
            val dateDao = GalleryDatabase.getInstance(context.applicationContext).DateTakensDao()
            dateDao.deleteDateTakensFromPath(cleanPath)
            dateDao.deleteDateTakensByPrefix(cleanPath)
            GalleryDatabase.scrubDatabaseIfPresent(context)
        }
    }
    runCatching { context.config.scrubFolderPreferences(cleanPath) }
    purgeRuntimeMemoryTraces(emptyList(), cleanFolderPrefix = cleanPath)
    MyWidgetProvider.purgePlaintextWidgetPreviews(context, emptyList(), wipedFolderPrefix = cleanPath)
}

internal fun CryptoManager.purgeFolderEncryptionTraces(
    context: Context,
    folder: File,
    wipedPaths: List<String>,
    wipedFileNames: Set<String>,
    allSourceMediaGone: Boolean,
    folderEmptiedCompletely: Boolean = allSourceMediaGone
) {
    val cleanFolderPath = folder.absolutePath.trimEnd('/', '\\')
    val prefixForQuery = if (folderEmptiedCompletely) cleanFolderPath else null

    // Never pass a folder wildcard to MediaStore.Files.delete during folder encryption:
    // wipedPaths already covers every encrypted media file by exact path, while a prefix
    // wildcard would also match surviving non-media files and unencrypted subfolders.
    purgeMediaStoreAndThumbnails(
        context = context,
        plaintextPaths = wipedPaths,
        wipedFileNames = wipedFileNames,
        cleanFolderPrefix = prefixForQuery,
        wipeAllInFolderThumbDir = folderEmptiedCompletely,
        deleteFolderPrefixFromMediaStore = false
    )
    if (GalleryDatabase.isInitializedOrPresent(context)) {
        runCatching {
            val dateDao = GalleryDatabase.getInstance(context.applicationContext).DateTakensDao()
            if (allSourceMediaGone) {
                context.mediaDB.deleteMediaFromPath(cleanFolderPath)
                dateDao.deleteDateTakensFromPath(cleanFolderPath)
            } else {
                wipedPaths.forEach { path ->
                    context.mediaDB.deleteMediumPath(path)
                    dateDao.deleteDateTaken(path)
                }
            }
            if (folderEmptiedCompletely) {
                context.directoryDB.clearThumbnailPrefix(cleanFolderPath)
            } else {
                wipedPaths.forEach { path ->
                    context.directoryDB.clearThumbnailPath(path)
                }
            }
        }
    }
    purgeRuntimeMemoryTraces(wipedPaths, cleanFolderPrefix = prefixForQuery)
    scrubFilePreferencesTraces(context, wipedPaths)
    MyWidgetProvider.purgePlaintextWidgetPreviews(context, wipedPaths, wipedFolderPrefix = prefixForQuery)
}

internal object MediaStoreTracePurge {
    fun escapeSqlLikePattern(value: String): String {
        return buildString(value.length) {
            for (ch in value) {
                when (ch) {
                    '\\', '%', '_' -> {
                        append('\\')
                        append(ch)
                    }
                    else -> append(ch)
                }
            }
        }
    }

    fun buildFolderSubtreeSelection(cleanFolderPrefix: String): Pair<String, Array<String>> {
        val escapedPrefix = escapeSqlLikePattern(cleanFolderPrefix)
        val selection = "${MediaStore.MediaColumns.DATA} LIKE ? ESCAPE '\\' OR ${MediaStore.MediaColumns.DATA} = ?"
        return selection to arrayOf("$escapedPrefix/%", cleanFolderPrefix)
    }

    fun deleteExactPaths(context: Context, paths: List<String>) {
        val distinctPaths = paths.filter { it.isNotEmpty() }.distinct()
        if (distinctPaths.isEmpty()) return
        runCatching {
            val resolver = context.contentResolver
            val filesUri = MediaStore.Files.getContentUri("external")
            for (chunk in distinctPaths.chunked(MEDIASTORE_QUERY_CHUNK_SIZE)) {
                val placeholders = chunk.joinToString(",") { "?" }
                val selection = "${MediaStore.MediaColumns.DATA} IN ($placeholders)"
                resolver.delete(filesUri, selection, chunk.toTypedArray())
            }
        }
    }

    fun collectMediaStoreIds(
        resolver: ContentResolver,
        plaintextPaths: List<String>,
        subtreePrefix: String?
    ): LinkedHashSet<Long> {
        val discoveredIds = LinkedHashSet<Long>()
        val filesUri = MediaStore.Files.getContentUri("external")
        val idProjection = arrayOf(MediaStore.MediaColumns._ID)
        for (chunk in plaintextPaths.chunked(MEDIASTORE_QUERY_CHUNK_SIZE)) {
            val selection = "${MediaStore.MediaColumns.DATA} IN (${chunk.joinToString(",") { "?" }})"
            resolver.query(filesUri, idProjection, selection, chunk.toTypedArray(), null)?.use { cursor ->
                while (cursor.moveToNext()) discoveredIds.add(cursor.getLong(0))
            }
        }
        if (!subtreePrefix.isNullOrEmpty()) {
            val (prefixSel, prefixArgs) = buildFolderSubtreeSelection(subtreePrefix)
            resolver.query(filesUri, idProjection, prefixSel, prefixArgs, null)?.use { cursor ->
                while (cursor.moveToNext()) discoveredIds.add(cursor.getLong(0))
            }
        }
        return discoveredIds
    }

    fun deleteMediaStoreFilesEntries(
        resolver: ContentResolver,
        plaintextPaths: List<String>,
        subtreePrefix: String?
    ) {
        val filesUri = MediaStore.Files.getContentUri("external")
        for (chunk in plaintextPaths.chunked(MEDIASTORE_QUERY_CHUNK_SIZE)) {
            val selection = "${MediaStore.MediaColumns.DATA} IN (${chunk.joinToString(",") { "?" }})"
            resolver.delete(filesUri, selection, chunk.toTypedArray())
        }
        if (!subtreePrefix.isNullOrEmpty()) {
            val (prefixSel, prefixArgs) = buildFolderSubtreeSelection(subtreePrefix)
            resolver.delete(filesUri, prefixSel, prefixArgs)
        }
    }
}

@Suppress("DEPRECATION")
private fun CryptoManager.purgeMediaStoreAndThumbnails(
    context: Context,
    plaintextPaths: List<String>,
    wipedFileNames: Set<String>,
    cleanFolderPrefix: String?,
    wipeAllInFolderThumbDir: Boolean,
    deleteFolderPrefixFromMediaStore: Boolean = true
) {
    var discoveredIds = LinkedHashSet<Long>()
    runCatching {
        val resolver = context.contentResolver
        val subtreePrefix = cleanFolderPrefix?.takeIf { deleteFolderPrefixFromMediaStore && it.isNotEmpty() }
        discoveredIds = MediaStoreTracePurge.collectMediaStoreIds(resolver, plaintextPaths, subtreePrefix)
        if (discoveredIds.isNotEmpty()) {
            wipeAndDeleteMediaStoreThumbnails(resolver, discoveredIds.toList())
        }
        MediaStoreTracePurge.deleteMediaStoreFilesEntries(resolver, plaintextPaths, subtreePrefix)
        val scanTargets = LinkedHashSet<String>(plaintextPaths).apply {
            if (subtreePrefix != null) add(subtreePrefix)
        }
        if (scanTargets.isNotEmpty()) {
            MediaScannerConnection.scanFile(context, scanTargets.toTypedArray(), null, null)
        }
    }

    val mediaIdStrings = discoveredIds.mapTo(HashSet()) { it.toString() }
    wipeMatchingThumbnailDirs(
        plaintextPaths, wipedFileNames, mediaIdStrings, cleanFolderPrefix, wipeAllInFolderThumbDir
    )
}

@Suppress("DEPRECATION")
private fun CryptoManager.wipeAndDeleteMediaStoreThumbnails(
    contentResolver: ContentResolver,
    mediaIds: List<Long>
) {
    mediaIds.chunked(MEDIASTORE_QUERY_CHUNK_SIZE).forEach { idChunk ->
        val placeholders = idChunk.joinToString(",") { "?" }
        val idArgs = idChunk.map { it.toString() }.toTypedArray()

        runCatching {
            val imgUri = MediaStore.Images.Thumbnails.EXTERNAL_CONTENT_URI
            val imgSel = "${MediaStore.Images.Thumbnails.IMAGE_ID} IN ($placeholders)"
            val imageThumbPaths = ArrayList<String>()
            contentResolver.query(imgUri, arrayOf(MediaStore.Images.Thumbnails.DATA), imgSel, idArgs, null)?.use { c ->
                while (c.moveToNext()) c.getString(0)?.takeIf { it.isNotBlank() }?.let(imageThumbPaths::add)
            }
            imageThumbPaths.filter { File(it).isFile }.forEach { thumbPath ->
                secureWipeAndDeleteFile(File(thumbPath), null, syncParentDir = true, purgeTraces = false)
            }
            contentResolver.delete(imgUri, imgSel, idArgs)
        }

        runCatching {
            val vidUri = MediaStore.Video.Thumbnails.EXTERNAL_CONTENT_URI
            val vidSel = "${MediaStore.Video.Thumbnails.VIDEO_ID} IN ($placeholders)"
            val videoThumbPaths = ArrayList<String>()
            contentResolver.query(vidUri, arrayOf(MediaStore.Video.Thumbnails.DATA), vidSel, idArgs, null)?.use { c ->
                while (c.moveToNext()) c.getString(0)?.takeIf { it.isNotBlank() }?.let(videoThumbPaths::add)
            }
            videoThumbPaths.filter { File(it).isFile }.forEach { thumbPath ->
                secureWipeAndDeleteFile(File(thumbPath), null, syncParentDir = true, purgeTraces = false)
            }
            contentResolver.delete(vidUri, vidSel, idArgs)
        }
    }
}

private fun CryptoManager.wipeMatchingThumbnailDirs(
    plaintextPaths: List<String>,
    wipedFileNames: Set<String>,
    mediaIdStrings: Set<String>,
    cleanFolderPrefix: String?,
    wipeAllInFolderThumbDir: Boolean
) {
    val folderOwnThumbDir = cleanFolderPrefix?.takeIf { it.isNotEmpty() }?.let { File(File(it), THUMBNAILS_DIR_NAME) }
    val existingDirs = collectCandidateThumbnailDirs(plaintextPaths, cleanFolderPrefix).filter { it.isDirectory }
    for (tDir in existingDirs) {
        val wipeAllHere = wipeAllInFolderThumbDir && tDir == folderOwnThumbDir
        tDir.listFiles().orEmpty()
            .filter { shouldWipeThumbnailFile(it, wipeAllHere, wipedFileNames, mediaIdStrings) }
            .forEach { secureWipeAndDeleteFile(it, null, syncParentDir = false, purgeTraces = false) }
    }
}

private fun shouldWipeThumbnailFile(
    thumbFile: File,
    wipeAllHere: Boolean,
    wipedFileNames: Set<String>,
    mediaIdStrings: Set<String>
): Boolean {
    if (!thumbFile.isFile) return false
    if (wipeAllHere || mediaIdStrings.contains(thumbFile.nameWithoutExtension)) return true
    return wipedFileNames.any { name -> name.isNotEmpty() && thumbFile.name.contains(name, ignoreCase = true) }
}

private fun collectCandidateThumbnailDirs(plaintextPaths: List<String>, cleanFolderPrefix: String?): List<File> {
    val dirs = LinkedHashSet<File>()
    listOf(Environment.DIRECTORY_DCIM, Environment.DIRECTORY_PICTURES, Environment.DIRECTORY_MOVIES).forEach { type ->
        val pubDir = runCatching { Environment.getExternalStoragePublicDirectory(type) }.getOrNull()
        if (pubDir != null) dirs.add(File(pubDir, THUMBNAILS_DIR_NAME))
    }
    for (path in plaintextPaths) {
        val parent = File(path).parentFile ?: continue
        dirs.add(File(parent, THUMBNAILS_DIR_NAME))
        parent.parentFile?.let { dirs.add(File(it, THUMBNAILS_DIR_NAME)) }
    }
    if (!cleanFolderPrefix.isNullOrEmpty()) {
        val folderFile = File(cleanFolderPrefix)
        dirs.add(File(folderFile, THUMBNAILS_DIR_NAME))
        folderFile.parentFile?.let { dirs.add(File(it, THUMBNAILS_DIR_NAME)) }
    }
    return dirs.toList()
}

private fun purgeRuntimeMemoryTraces(plaintextPaths: Collection<String>, cleanFolderPrefix: String?) {
    for (path in plaintextPaths) {
        IsolatedMetadataCache.invalidate(File(path), isVault = false)
        runCatching { VideoFragment.removeCachedFrame(path) }
    }
    if (!cleanFolderPrefix.isNullOrEmpty()) {
        IsolatedMetadataCache.invalidatePrefix(cleanFolderPrefix, isVault = false)
        runCatching {
            val slashPrefix = "$cleanFolderPrefix/"
            val backslashPrefix = "$cleanFolderPrefix\\"
            VideoFragment.sVideoFrameCache.snapshot().keys.toList().filter { key ->
                key.equals(cleanFolderPrefix, ignoreCase = true) ||
                    key.startsWith(slashPrefix, ignoreCase = true) ||
                    key.startsWith(backslashPrefix, ignoreCase = true)
            }.forEach { VideoFragment.removeCachedFrame(it) }
        }
    }
}

private fun scrubFilePreferencesTraces(context: Context, plaintextPaths: Collection<String>) {
    if (plaintextPaths.isEmpty()) return
    runCatching {
        val cfg = context.config
        plaintextPaths.forEach { cfg.removeLastVideoPosition(it) }
        val covers = cfg.parseAlbumCovers()
        val changed = covers.isNotEmpty() &&
            covers.removeAll { c -> plaintextPaths.any { c.tmb.equals(it, ignoreCase = true) } }
        if (changed) {
            cfg.albumCovers = Gson().toJson(covers)
        }
    }
}
