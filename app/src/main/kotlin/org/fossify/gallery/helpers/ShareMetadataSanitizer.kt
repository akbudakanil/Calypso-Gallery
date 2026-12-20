package org.fossify.gallery.helpers

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.provider.MediaStore
import android.util.Log
import org.fossify.commons.extensions.getFileInputStreamSync
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.gallery.extensions.config
import org.fossify.gallery.jobs.ShareCleanupJobService
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.security.SecureRandom
import java.util.concurrent.CancellationException

/** Progress snapshot emitted while preparing sanitized copies for sharing. */
data class ShareSanitizeProgress(
    val currentIndex: Int,
    val totalCount: Int,
    val filePercent: Int? = null
)

/** Describes whether share-preparation progress UI should be skipped or shown after a debounce. */
internal enum class ShareProgressPolicy {
    NONE,
    DEBOUNCED
}

/** A metadata-free copy could not be produced; sharing must not continue silently. */
class ShareMetadataSanitizationException(cause: Throwable? = null) :
    IOException("Unable to create a metadata-free share copy", cause)

/**
 * Creates sanitized *copies* of outgoing images and videos. The original is never modified, so
 * the user's own library keeps its capture date and camera details. Only the copy handed to the
 * share intent is cleaned.
 *
 * Location-only mode removes the GPS block for images (and container metadata for MP4/MOV);
 * all-metadata mode reuses [AllNonDimensionExifAttributes], strips JPEG/PNG/WebP container
 * metadata chunks via [ImageContainerMetadataStripper], and anonymizes the shared filename.
 * Orientation is deliberately preserved so shared media still displays upright.
 */
object ShareMetadataSanitizer {

    private const val TAG = "CalypsoShareSanitize"

    internal const val SHARE_TEMP_DIR = "share_sanitized"

    /** Legacy location, kept only so old cache copies are cleaned up on app start. */
    internal const val LEGACY_SHARE_TEMP_DIR = "images/share_clean"

    private const val MEDIA_RELATIVE_PATH = "Pictures/Calypso/Shared"
    private const val VIDEO_MEDIA_RELATIVE_PATH = "Movies/Calypso/Shared"
    private const val PREFS_NAME = "share_metadata_sanitizer"
    private const val PENDING_MEDIA_URIS = "pending_media_uris"
    private const val NOMEDIA_CREATED = "nomedia_created"
    private const val RANDOM_NAME_BYTES = 4

    /**
     * Grace period for slow uploads and for target apps that open the URI only when the user
     * finally sends. Once the copy is deleted, already-open file descriptors stay readable, but
     * a later re-open would fail - hence the generous window. Leftovers are also removed on the
     * next app start, so this only affects short-term visibility in the gallery.
     */
    private const val CLEANUP_DELAY_MS = 30 * 60 * 1000L
    private const val FOREGROUND_SWEEP_INTERVAL_MS = 5 * 60 * 1000L

    private val secureRandom = SecureRandom()
    private val pendingLock = Any()

    @Volatile
    private var lastForegroundSweepElapsedMs = 0L

    @Suppress("DEPRECATION")
    fun getPublicShareDirectory(): File {
        val pictures = runCatching {
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
        }.getOrNull()
        return if (pictures != null) {
            File(pictures, "Calypso/Shared")
        } else {
            File(Environment.getExternalStorageDirectory(), MEDIA_RELATIVE_PATH)
        }
    }

    @Suppress("DEPRECATION")
    fun getPublicVideoShareDirectory(): File {
        val movies = runCatching {
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES)
        }.getOrNull()
        return if (movies != null) {
            File(movies, "Calypso/Shared")
        } else {
            File(Environment.getExternalStorageDirectory(), VIDEO_MEDIA_RELATIVE_PATH)
        }
    }

    fun isShareTempPath(path: String): Boolean {
        val clean = path.trimEnd('/').replace('\\', '/')
        if (clean.isEmpty()) return false
        return matchesRelativeSharePath(clean, MEDIA_RELATIVE_PATH) ||
            matchesRelativeSharePath(clean, VIDEO_MEDIA_RELATIVE_PATH)
    }

    private fun matchesRelativeSharePath(cleanPath: String, relativePath: String): Boolean =
        cleanPath.endsWith("/$relativePath", ignoreCase = true) ||
            cleanPath.contains("/$relativePath/", ignoreCase = true)

    /**
     * Classifies whether the UI should skip progress UI (Off, unsupported formats, or all files
     * available in the verified reuse cache) or show the cancelable dialog after a 250 ms debounce.
     */
    internal fun classifyProgressPolicy(context: Context, paths: List<String>): ShareProgressPolicy {
        val mode = context.config.shareMetadataMode
        if (mode == SHARE_METADATA_MODE_OFF || paths.isEmpty()) return ShareProgressPolicy.NONE
        val hasUncachedWork = paths.any { hasUncachedShareWork(context, it, mode) }
        return if (hasUncachedWork) ShareProgressPolicy.DEBOUNCED else ShareProgressPolicy.NONE
    }

    private fun hasUncachedShareWork(context: Context, path: String, mode: Int): Boolean {
        val isImage = MediaMetadataSanitizer.isSupportedImage(path)
        val isVideo = MediaMetadataSanitizer.isSupportedVideo(path)
        if (!isImage && !isVideo) return false

        val key = ShareSanitizeCache.resolveKey(context, File(path), isVideo, mode)
        return key == null || ShareSanitizeCache.getFresh(key) == null
    }

    fun sanitizedPaths(context: Context, paths: List<String>): List<String> =
        sanitizedPaths(context, paths, isCancelled = { false }, onProgress = null)

    fun sanitizedPaths(
        context: Context,
        paths: List<String>,
        isCancelled: () -> Boolean,
        onProgress: ((ShareSanitizeProgress) -> Unit)?
    ): List<String> {
        val mode = context.config.shareMetadataMode
        if (mode == SHARE_METADATA_MODE_OFF || paths.isEmpty()) return paths

        val scope = when (mode) {
            SHARE_METADATA_MODE_LOCATION -> MetadataRemovalScope.LOCATION_ONLY
            SHARE_METADATA_MODE_ALL -> MetadataRemovalScope.ALL_METADATA
            else -> return paths
        }
        return paths.mapIndexed { index, path ->
            if (isCancelled()) throw CancellationException("Share sanitization cancelled")
            onProgress?.invoke(ShareSanitizeProgress(index + 1, paths.size, null))
            sanitizeOne(
                context = context,
                path = path,
                mode = mode,
                scope = scope,
                isCancelled = isCancelled,
                onVideoProgress = if (onProgress != null) {
                    { pct -> onProgress(ShareSanitizeProgress(index + 1, paths.size, pct)) }
                } else {
                    null
                }
            )
        }
    }

    internal fun buildShareDisplayName(sourceName: String, extension: String, mode: Int): String {
        val bytes = ByteArray(RANDOM_NAME_BYTES)
        secureRandom.nextBytes(bytes)
        val hex = bytes.joinToString("") { "%02x".format(it) }
        if (mode == SHARE_METADATA_MODE_ALL) {
            return "$hex.$extension"
        }
        val baseName = sourceName.substringBeforeLast('.', sourceName).ifEmpty { "file" }
        return "${baseName}_$hex.$extension"
    }

    @Suppress("TooGenericExceptionCaught", "LongParameterList")
    private fun sanitizeOne(
        context: Context,
        path: String,
        mode: Int,
        scope: MetadataRemovalScope,
        isCancelled: () -> Boolean,
        onVideoProgress: ((Int) -> Unit)?
    ): String {
        // Content URIs and unsupported formats have no file-backed metadata we can safely rewrite.
        val isImage = MediaMetadataSanitizer.isSupportedImage(path)
        val isVideo = MediaMetadataSanitizer.isSupportedVideo(path)
        if (!isImage && !isVideo) return path

        val source = File(path)
        // Direct stat can fail for media under another app's Android/media/<pkg> directory (e.g.
        // WhatsApp images/videos), even though the file is readable through MediaStore. Only give
        // up when neither the filesystem nor MediaStore can see the source.
        if (!source.isFile && mediaStoreUriFor(context, source, isVideo) == null) return path

        val cacheKey = ShareSanitizeCache.resolveKey(context, source, isVideo, mode)
        ShareSanitizeCache.getVerifiedReusableUri(context, cacheKey)?.let { return it }

        val extension = mediaExtensionOf(path)
        // A filename extension can lie (e.g. WhatsApp stores some JPEG/PNG photos as ".webp"):
        // dispatch on the actual container bytes for images, and publish the copy under the
        // detected extension/MIME type so receivers can open it.
        val effectiveExtension = if (isImage) {
            sniffImageExtensionOf(shareSourceInput(context, source, isVideo = false)) ?: extension
        } else {
            extension
        }

        return try {
            val displayName = buildShareDisplayName(source.name, effectiveExtension, mode)
            val published = publishSanitizedCopy(
                context = context,
                source = source,
                extension = effectiveExtension,
                isVideo = isVideo,
                scope = scope,
                displayName = displayName,
                isCancelled = isCancelled,
                onVideoProgress = onVideoProgress
            )
            abortIfCancelled(context, published?.second, isCancelled)
            requireNotNull(published) { "Failed to publish sanitized media copy" }

            finalizeOrDelete(context, published.second)
            recordPendingUri(context, published.second)
            scheduleCleanup(context.applicationContext, published.second)
            // Return a bare content://media URI, NOT a file path. Commons resolves a public path
            // by querying MediaStore's deprecated DATA column; when that fails on modern Android
            // it falls back to our own FileProvider URI, which messaging apps reject as a private
            // file. Do not append query parameters either: receivers derive the filename/MIME
            // from the URI and a query string makes them show the numeric _ID instead.
            val uriString = published.second.toString()
            if (cacheKey != null) {
                ShareSanitizeCache.put(cacheKey, uriString)
            }
            uriString
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            handleSanitizeFailure(effectiveExtension, e)
        }
    }

    private fun handleSanitizeFailure(effectiveExtension: String, e: Throwable): Nothing {
        Log.e(TAG, "Failed to create metadata-free copy for .$effectiveExtension share", e)
        if (e is ShareMetadataSanitizationException) throw e
        throw ShareMetadataSanitizationException(e)
    }

    @Suppress("LongParameterList")
    private fun publishSanitizedCopy(
        context: Context,
        source: File,
        extension: String,
        isVideo: Boolean,
        scope: MetadataRemovalScope,
        displayName: String,
        isCancelled: () -> Boolean,
        onVideoProgress: ((Int) -> Unit)?
    ): Pair<String, Uri>? = if (isVideo) {
        ShareVideoPublisher.publish(
            context = context,
            source = source,
            extension = extension,
            displayName = displayName,
            relativePath = VIDEO_MEDIA_RELATIVE_PATH,
            isCancelled = isCancelled,
            onProgress = onVideoProgress
        )
    } else {
        publishToMediaStore(context, source, extension, scope, displayName)?.also { pair ->
            if (MediaMetadataSanitizer.needsExifPass(extension, scope)) {
                stripImageExifOrDelete(context, pair, scope)
            }
        }
    }

    private fun abortIfCancelled(context: Context, uri: Uri?, isCancelled: () -> Boolean) {
        if (!isCancelled()) return
        if (uri != null) {
            runCatching { context.contentResolver.delete(uri, null, null) }
        }
        throw CancellationException("Share sanitization cancelled")
    }

    @Suppress("TooGenericExceptionCaught")
    private fun finalizeOrDelete(context: Context, uri: Uri) {
        try {
            // CRITICAL: a pending MediaStore entry is invisible to other apps. Without this,
            // receivers only see the numeric _ID as the filename and cannot open the media.
            finalizeMediaStoreEntry(context, uri)
        } catch (e: Throwable) {
            runCatching { context.contentResolver.delete(uri, null, null) }
            throw ShareMetadataSanitizationException(e)
        }
    }

    @Suppress("TooGenericExceptionCaught")
    private fun stripImageExifOrDelete(
        context: Context,
        published: Pair<String, Uri>,
        scope: MetadataRemovalScope
    ) {
        try {
            stripExif(context, published.first, published.second, scope)
        } catch (e: Throwable) {
            // Never hand out a copy whose metadata was not actually removed.
            runCatching { context.contentResolver.delete(published.second, null, null) }
            throw ShareMetadataSanitizationException(e)
        }
    }

    private fun publishToMediaStore(
        context: Context,
        source: File,
        extension: String,
        scope: MetadataRemovalScope,
        displayName: String
    ): Pair<String, Uri>? {
        ensureNoMediaMarker(context)
        val mimeType = when (extension) {
            "png" -> "image/png"
            "webp" -> "image/webp"
            else -> "image/jpeg"
        }
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            publishImageModern(context, source, extension, scope, displayName, mimeType)
        } else {
            publishImageLegacy(context, source, extension, scope, displayName, mimeType)
        }
    }

    @Suppress("TooGenericExceptionCaught")
    private fun publishImageModern(
        context: Context,
        source: File,
        extension: String,
        scope: MetadataRemovalScope,
        displayName: String,
        mimeType: String
    ): Pair<String, Uri>? {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Images.Media.MIME_TYPE, mimeType)
            put(MediaStore.Images.Media.RELATIVE_PATH, MEDIA_RELATIVE_PATH)
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: return null
        return try {
            resolver.openOutputStream(uri)?.use { output ->
                val openInput = shareSourceInput(context, source, isVideo = false)
                MediaMetadataSanitizer.copyImageContainer(openInput, output, extension, scope)
            } ?: error("MediaStore returned no output stream")
            if (!File(getPublicShareDirectory(), ".nomedia").exists()) {
                ensureNoMediaMarker(context)
            }
            @Suppress("DEPRECATION")
            val publicPath = File(
                Environment.getExternalStorageDirectory(),
                "$MEDIA_RELATIVE_PATH/$displayName"
            ).absolutePath
            publicPath to uri
        } catch (e: Throwable) {
            Log.e(TAG, "Failed to publish sanitized image copy (.${mediaExtensionOf(source.name)})", e)
            runCatching { resolver.delete(uri, null, null) }
            null
        }
    }

    @Suppress("DEPRECATION")
    private fun publishImageLegacy(
        context: Context,
        source: File,
        extension: String,
        scope: MetadataRemovalScope,
        displayName: String,
        mimeType: String
    ): Pair<String, Uri>? {
        val publicDir = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
            "Calypso/Shared"
        )
        if ((!publicDir.exists() && !publicDir.mkdirs()) || !publicDir.canWrite()) return null
        val publicFile = File(publicDir, displayName)
        val copyResult = runCatching {
            publicFile.outputStream().use { output ->
                val openInput = shareSourceInput(context, source, isVideo = false)
                MediaMetadataSanitizer.copyImageContainer(openInput, output, extension, scope)
            }
        }
        if (copyResult.isFailure) {
            Log.e(TAG, "Failed to publish sanitized image copy (.$extension)", copyResult.exceptionOrNull())
            publicFile.delete()
            return null
        }

        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DATA, publicFile.absolutePath)
            put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Images.Media.MIME_TYPE, mimeType)
        }
        val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        if (uri == null) {
            publicFile.delete()
            return null
        }
        return publicFile.absolutePath to uri
    }

    /**
     * Opens the share source for reading. Direct filesystem access fails on scoped storage for
     * media owned by another app under `Android/media/<pkg>/...` (e.g. WhatsApp images/videos)
     * unless the app holds All Files Access, even though the same file is listed in MediaStore
     * and readable through its content URI - which is how the gallery itself displays it. Fall
     * back to MediaStore, then to the SAF-aware commons helper used by copy/move, before giving
     * up. The returned provider may be invoked more than once (two-pass WebP stripper).
     */
    private fun shareSourceInput(context: Context, source: File, isVideo: Boolean): () -> InputStream = {
        openShareSourceInput(context, source, isVideo)
    }

    private fun openShareSourceInput(context: Context, source: File, isVideo: Boolean): InputStream {
        val direct = runCatching { source.inputStream() }
        direct.getOrNull()?.let { return it }
        val fromMediaStore = mediaStoreUriFor(context, source, isVideo)
            ?.let { uri -> runCatching { context.contentResolver.openInputStream(uri) }.getOrNull() }
        if (fromMediaStore != null) return fromMediaStore
        val fromSaf = runCatching { context.getFileInputStreamSync(source.absolutePath) }.getOrNull()
        if (fromSaf != null) return fromSaf
        throw IOException("Unable to open share source media", direct.exceptionOrNull())
    }

    internal fun shareSourcePfd(context: Context, source: File): ParcelFileDescriptor {
        val direct = runCatching { ParcelFileDescriptor.open(source, ParcelFileDescriptor.MODE_READ_ONLY) }
        direct.getOrNull()?.let { return it }
        val fromMediaStore = mediaStoreUriFor(context, source, isVideo = true)
            ?.let { uri -> runCatching { context.contentResolver.openFileDescriptor(uri, "r") }.getOrNull() }
        if (fromMediaStore != null) return fromMediaStore
        throw IOException("Unable to open share source media", direct.exceptionOrNull())
    }

    private fun mediaStoreUriFor(context: Context, source: File, isVideo: Boolean): Uri? {
        val collection = if (isVideo) {
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        } else {
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        }
        val projection = arrayOf(MediaStore.MediaColumns._ID)
        val selection = "${MediaStore.MediaColumns.DATA} = ?"
        return runCatching {
            val args = arrayOf(source.absolutePath)
            context.contentResolver.query(collection, projection, selection, args, null)?.use { cursor ->
                if (cursor.moveToFirst()) ContentUris.withAppendedId(collection, cursor.getLong(0)) else null
            }
        }.getOrNull()
    }

    /** Strips EXIF from the published copy itself, without creating another full copy. */
    private fun stripExif(context: Context, publicPath: String, uri: Uri, scope: MetadataRemovalScope) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            context.contentResolver.openFileDescriptor(uri, "rw").use { pfd ->
                requireNotNull(pfd)
                MediaMetadataSanitizer.stripExif(pfd, scope)
            }
        } else {
            MediaMetadataSanitizer.stripExif(File(publicPath), scope)
        }
    }

    /** Makes the published entry visible to other apps once writing and EXIF cleanup are done. */
    private fun finalizeMediaStoreEntry(context: Context, uri: Uri) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        val rows = context.contentResolver.update(
            uri,
            ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) },
            null,
            null
        )
        require(rows > 0) { "Failed to publish MediaStore entry" }
    }

    /** One-time hidden marker for a dedicated share folder. Never deleted with the copies. */
    internal fun ensureNoMediaMarker(
        context: Context,
        dir: File = getPublicShareDirectory(),
        relativePath: String = MEDIA_RELATIVE_PATH
    ) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val noMediaFile = File(dir, ".nomedia")
        if (noMediaFile.exists()) {
            if (!prefs.getBoolean(NOMEDIA_CREATED, false)) {
                prefs.edit().putBoolean(NOMEDIA_CREATED, true).apply()
            }
            return
        }

        val directCreated = runCatching {
            (dir.exists() || dir.mkdirs()) && (noMediaFile.exists() || noMediaFile.createNewFile())
        }.getOrDefault(false)

        val fallbackCreated = if (!directCreated && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, ".nomedia")
                put(MediaStore.MediaColumns.MIME_TYPE, "application/octet-stream")
                put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
            }
            runCatching {
                context.contentResolver.insert(MediaStore.Files.getContentUri("external"), values) != null
            }.getOrDefault(false)
        } else {
            false
        }
        if (directCreated || fallbackCreated) {
            prefs.edit().putBoolean(NOMEDIA_CREATED, true).apply()
        }
    }

    private fun recordPendingUri(context: Context, uri: Uri) {
        synchronized(pendingLock) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val current = prefs.getStringSet(PENDING_MEDIA_URIS, null)?.toSet().orEmpty()
            val updated = current + "${uri}|${System.currentTimeMillis()}"
            // Called on the background share thread: persist synchronously so a killed process
            // cannot leave behind an untracked MediaStore copy.
            prefs.edit().putStringSet(PENDING_MEDIA_URIS, updated).commit()
        }
    }

    private fun scheduleCleanup(context: Context, uri: Uri) {
        val appContext = context.applicationContext ?: context
        Handler(Looper.getMainLooper()).postDelayed({
            ensureBackgroundThread {
                if (ShareMetadataCleanup.deleteMediaUriOrConfirmGone(appContext, uri)) {
                    removePendingUri(appContext, uri)
                }
            }
        }, CLEANUP_DELAY_MS)
        val nextDelayMs = nextPendingCleanupDelayMs(appContext) ?: CLEANUP_DELAY_MS
        ShareCleanupJobService.scheduleNext(appContext, nextDelayMs)
    }

    private fun nextPendingCleanupDelayMs(context: Context): Long? {
        val current = synchronized(pendingLock) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.getStringSet(PENDING_MEDIA_URIS, null)?.toSet().orEmpty()
        }
        val plan = ShareMetadataCleanup.planPendingCleanup(current, System.currentTimeMillis(), CLEANUP_DELAY_MS)
        return when {
            plan.expiredEntries.isNotEmpty() -> 0L
            else -> plan.earliestRemainingDelayMs
        }
    }

    private fun removePendingUri(context: Context, uri: Uri) {
        ShareSanitizeCache.removeUri(uri.toString())
        synchronized(pendingLock) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val updated = prefs.getStringSet(PENDING_MEDIA_URIS, null)?.toSet().orEmpty()
                .filterNot { ShareMetadataCleanup.parsePendingEntry(it).first == uri.toString() }
                .toSet()
            val editor = prefs.edit()
            if (updated.isEmpty()) {
                editor.remove(PENDING_MEDIA_URIS)
            } else {
                editor.putStringSet(PENDING_MEDIA_URIS, updated)
            }
            editor.commit()
        }
    }

    /**
     * Deletes expired share copies (preserving recent active shares within [CLEANUP_DELAY_MS]),
     * sweeps any untracked leftovers, and returns the delay until the next scheduled cleanup (or
     * null when nothing remains).
     */
    fun cleanupExpiredCopies(context: Context): Long? {
        val nowMs = System.currentTimeMillis()
        val initialEntries = synchronized(pendingLock) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.getStringSet(PENDING_MEDIA_URIS, null)?.toSet().orEmpty()
        }
        val plan = ShareMetadataCleanup.planPendingCleanup(initialEntries, nowMs, CLEANUP_DELAY_MS)
        val deletedEntries = HashSet<String>()
        val failedEntries = ArrayList<String>()

        for (entry in plan.expiredEntries) {
            val uri = Uri.parse(entry.substringBefore('|'))
            if (ShareMetadataCleanup.deleteMediaUriOrConfirmGone(context, uri)) {
                ShareSanitizeCache.removeUri(uri.toString())
                deletedEntries.add(entry)
            } else {
                failedEntries.add(entry)
            }
        }

        val finalEntries = synchronized(pendingLock) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val latest = prefs.getStringSet(PENDING_MEDIA_URIS, null)?.toSet().orEmpty()
            val updated = latest.filterNot { it in deletedEntries }.toSet()
            val editor = prefs.edit()
            if (updated.isEmpty()) {
                editor.remove(PENDING_MEDIA_URIS)
            } else {
                editor.putStringSet(PENDING_MEDIA_URIS, updated)
            }
            editor.commit()
            updated
        }

        ShareMetadataCleanup.sweepOrphanMediaStoreEntries(
            context = context,
            nowMs = nowMs,
            ttlMs = CLEANUP_DELAY_MS,
            imageRelativePath = MEDIA_RELATIVE_PATH,
            videoRelativePath = VIDEO_MEDIA_RELATIVE_PATH
        )
        runCatching {
            ShareMetadataCleanup.sweepExpiredFilesInDirectory(getPublicShareDirectory(), nowMs, CLEANUP_DELAY_MS)
            ShareMetadataCleanup.sweepExpiredFilesInDirectory(getPublicVideoShareDirectory(), nowMs, CLEANUP_DELAY_MS)
        }

        val nextPlan = ShareMetadataCleanup.planPendingCleanup(
            finalEntries,
            System.currentTimeMillis(),
            CLEANUP_DELAY_MS
        )
        return when {
            failedEntries.isNotEmpty() -> ShareCleanupJobService.RETRY_DELAY_MS
            else -> nextPlan.earliestRemainingDelayMs
        }
    }

    fun cleanupExpiredAndReschedule(context: Context) {
        val appContext = context.applicationContext ?: context
        val nextDelayMs = cleanupExpiredCopies(appContext)
        if (nextDelayMs != null) {
            ShareCleanupJobService.scheduleNext(appContext, nextDelayMs)
        }
    }

    fun cleanupExpiredOnForegroundIfNeeded(context: Context) {
        val appContext = context.applicationContext ?: context
        val hasPending = synchronized(pendingLock) {
            val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            !prefs.getStringSet(PENDING_MEDIA_URIS, null).isNullOrEmpty()
        }
        val elapsed = SystemClock.elapsedRealtime()
        val due = hasPending ||
            lastForegroundSweepElapsedMs == 0L ||
            elapsed - lastForegroundSweepElapsedMs >= FOREGROUND_SWEEP_INTERVAL_MS
        if (!due) return
        lastForegroundSweepElapsedMs = elapsed
        ensureBackgroundThread {
            runCatching { cleanupExpiredAndReschedule(appContext) }
        }
    }

    /** Called on app start so expired copies and legacy temp files from a killed process are removed. */
    fun clearTemp(context: Context) {
        runCatching {
            if (getPublicShareDirectory().exists()) {
                ensureNoMediaMarker(context)
            }
            val videoDir = getPublicVideoShareDirectory()
            if (videoDir.exists()) {
                ensureNoMediaMarker(context, videoDir, VIDEO_MEDIA_RELATIVE_PATH)
            }
            cleanupExpiredAndReschedule(context)
        }

        val externalFilesRoot = runCatching { context.getExternalFilesDir(null) }.getOrNull()
        listOfNotNull(
            runCatching { context.cacheDir }.getOrNull()?.let { File(it, SHARE_TEMP_DIR) },
            runCatching { context.cacheDir }.getOrNull()?.let { File(it, LEGACY_SHARE_TEMP_DIR) },
            runCatching { context.externalCacheDir }.getOrNull()?.let { File(it, SHARE_TEMP_DIR) },
            runCatching { context.externalCacheDir }.getOrNull()?.let { File(it, LEGACY_SHARE_TEMP_DIR) },
            externalFilesRoot?.let { File(it, SHARE_TEMP_DIR) },
            externalFilesRoot?.let { File(it, LEGACY_SHARE_TEMP_DIR) }
        ).forEach { dir ->
            CryptoManager.secureWipeDirectoryContents(dir, deleteRoot = true)
            runCatching { dir.deleteRecursively() }
        }
    }
}
