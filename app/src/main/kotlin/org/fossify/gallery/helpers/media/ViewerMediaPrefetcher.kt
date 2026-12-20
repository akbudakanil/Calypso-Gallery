package org.fossify.gallery.helpers.media

import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import android.media.MediaMetadataRetriever
import android.os.Handler
import android.os.Looper
import android.util.DisplayMetrics
import androidx.fragment.app.FragmentActivity
import com.bumptech.glide.Glide
import com.bumptech.glide.Priority
import com.bumptech.glide.load.DecodeFormat
import com.bumptech.glide.load.Key
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.load.resource.bitmap.BitmapEncoder
import com.bumptech.glide.load.resource.bitmap.VideoDecoder
import com.bumptech.glide.request.RequestOptions
import com.bumptech.glide.request.target.Target
import org.fossify.commons.extensions.isPathOnOTG
import org.fossify.gallery.extensions.config
import org.fossify.gallery.fragments.VideoFragment
import org.fossify.gallery.helpers.ColorModeHelper
import org.fossify.gallery.helpers.CryptoManager
import org.fossify.gallery.helpers.VideoPlaybackUtils
import org.fossify.gallery.models.Medium
import java.security.MessageDigest
import java.util.Collections

private const val VIDEO_PREVIEW_CACHE_CODEC_VERSION = "video-preview-webp-v1"
internal const val VIDEO_PREVIEW_CACHE_QUALITY = 82

private data class VideoPreviewCacheSignature(val source: Key) : Key {
    override fun updateDiskCacheKey(messageDigest: MessageDigest) {
        source.updateDiskCacheKey(messageDigest)
        messageDigest.update(VIDEO_PREVIEW_CACHE_CODEC_VERSION.toByteArray(Charsets.UTF_8))
    }
}

/**
 * Configures WebP resource disk caching for public default (frame 0) fullscreen video covers
 * while keeping resume/seek frames RAM-only (`DiskCacheStrategy.NONE`).
 */
internal fun applyPublicVideoPreviewCacheOptions(
    options: RequestOptions,
    sourceSignature: Key,
    frameTimeMicros: Long?,
): RequestOptions {
    val cacheOnDisk = VideoPlaybackUtils.shouldDiskCacheVideoPreview(
        isEncrypted = false,
        frameTimeMicros = frameTimeMicros,
    )
    val configured = options
        .signature(VideoPreviewCacheSignature(sourceSignature))
        .diskCacheStrategy(if (cacheOnDisk) DiskCacheStrategy.RESOURCE else DiskCacheStrategy.NONE)
        .skipMemoryCache(false)
    return if (cacheOnDisk) {
        configured
            .set(BitmapEncoder.COMPRESSION_FORMAT, Bitmap.CompressFormat.WEBP)
            .set(BitmapEncoder.COMPRESSION_QUALITY, VIDEO_PREVIEW_CACHE_QUALITY)
    } else {
        configured
    }
}

/**
 * Direction-aware RAM-only prefetcher for public media positioned just beyond ViewPager's
 * `offscreenPageLimit = 1`. Encrypted Vault media and content URIs are strictly excluded so zero
 * decrypted pixels or thumbnails enter Glide's memory cache via prefetching.
 */
internal class ViewerMediaPrefetcher {
    companion object {
        private const val MIN_PREFETCH_OFFSET = 2
        private const val MAX_PREFETCH_OFFSET = 3
        private const val MAX_PREFETCH_FILE_BYTES = 25L * 1024L * 1024L

        fun computePrefetchIndices(
            currentPos: Int,
            previousPos: Int,
            totalCount: Int,
        ): List<Int> {
            if (totalCount <= 0 || currentPos !in 0 until totalCount) {
                return emptyList()
            }
            val rawIndices = when {
                previousPos < 0 || previousPos == currentPos -> listOf(
                    currentPos + MIN_PREFETCH_OFFSET,
                    currentPos - MIN_PREFETCH_OFFSET,
                )
                currentPos > previousPos -> listOf(
                    currentPos + MIN_PREFETCH_OFFSET,
                    currentPos + MAX_PREFETCH_OFFSET,
                )
                else -> listOf(
                    currentPos - MIN_PREFETCH_OFFSET,
                    currentPos - MAX_PREFETCH_OFFSET,
                )
            }
            return rawIndices.filter { it in 0 until totalCount && it != currentPos }.distinct()
        }
    }

    private var lastPosition = -1
    private val activeTargets = LinkedHashMap<String, Target<Drawable>>()
    private val desiredPaths = Collections.synchronizedSet(HashSet<String>())
    internal val mainHandler: Handler by lazy { Handler(Looper.getMainLooper()) }
    internal var pendingPrefetchRunnable: Runnable? = null

    fun onPageSelected(
        activity: FragmentActivity,
        media: List<Medium>,
        position: Int,
        savedVideoPositionProvider: (String) -> Long?,
        isVideoPlaying: Boolean = false,
    ) {
        pendingPrefetchRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingPrefetchRunnable = null
        if (activity.isDestroyed || activity.isFinishing || position !in media.indices) {
            return
        }
        val indices = computePrefetchIndices(position, lastPosition, media.size)
        lastPosition = position

        val targetsToPrefetch = indices.mapNotNull { idx ->
            media.getOrNull(idx)?.takeIf { isEligibleForPrefetch(activity, it) }
        }
        val newPaths = targetsToPrefetch.mapTo(HashSet()) { it.path }
        desiredPaths.clear()
        desiredPaths.addAll(newPaths)

        pruneStaleTargets(activity, newPaths)

        for (medium in targetsToPrefetch) {
            if (activeTargets.containsKey(medium.path)) continue
            if (medium.isVideo()) {
                if (ViewerMediaPrefetchScheduler.shouldPrefetchVideoPreview(isVideoPlaying)) {
                    prefetchPublicVideoPreview(activity, medium, savedVideoPositionProvider)
                }
            } else {
                prefetchPublicPhoto(activity, medium)
            }
        }
    }

    fun clear(activity: FragmentActivity?) {
        pendingPrefetchRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingPrefetchRunnable = null
        lastPosition = -1
        desiredPaths.clear()
        if (activeTargets.isEmpty()) return
        val targets = activeTargets.values.toList()
        activeTargets.clear()
        if (activity == null || activity.isDestroyed) return
        val glide = runCatching { Glide.with(activity) }.getOrNull() ?: return
        for (target in targets) {
            runCatching { glide.clear(target) }
        }
    }

    private fun pruneStaleTargets(activity: FragmentActivity, keepPaths: Set<String>) {
        if (activeTargets.isEmpty()) return
        val glide = runCatching { Glide.with(activity) }.getOrNull()
        val iterator = activeTargets.entries.iterator()
        while (iterator.hasNext()) {
            val (path, target) = iterator.next()
            if (path !in keepPaths) {
                iterator.remove()
                if (glide != null && !activity.isDestroyed) {
                    runCatching { glide.clear(target) }
                }
            }
        }
    }

    private fun isActivityActive(activity: FragmentActivity): Boolean {
        return !activity.isDestroyed && !activity.isFinishing
    }

    private fun isEligibleForPrefetch(activity: FragmentActivity, medium: Medium): Boolean {
        val path = medium.path
        val invalidPath = path.isEmpty() || path.startsWith("content://")
        if (invalidPath || CryptoManager.isEncryptedFile(path)) {
            return false
        }
        if (medium.size > MAX_PREFETCH_FILE_BYTES) {
            return false
        }
        val unsupportedType = medium.isPortrait() || medium.isSVG() || medium.isGIF()
        if (unsupportedType || medium.isRaw()) {
            return false
        }
        return !activity.isPathOnOTG(path)
    }

    private fun prefetchPublicPhoto(activity: FragmentActivity, medium: Medium) {
        val cfg = activity.config
        if (cfg.showHighestQuality) {
            return
        }
        val path = medium.path
        val isDefinitelyStatic = PhotoSwipeOptimizer.isDefinitelyStaticByPath(path, medium.name)
        val cachedAnimated = if (isDefinitelyStatic) false else ViewerSwipePolicy.cachedAnimatedHint(path)
        if (cachedAnimated == true) {
            return
        }
        if (cachedAnimated == null) {
            val appCtx = activity.applicationContext
            runAnimatedProbeAsync {
                val isAnimated = IsolatedGifClient.isAnimatedMediaCandidate(appCtx, path)
                if (!isAnimated && desiredPaths.contains(path) && isActivityActive(activity)) {
                    activity.runOnUiThread {
                        if (desiredPaths.contains(path) && isActivityActive(activity) &&
                            !activeTargets.containsKey(path)
                        ) {
                            enqueuePhotoPreload(activity, medium)
                        }
                    }
                }
            }
            return
        }
        enqueuePhotoPreload(activity, medium)
    }

    private fun enqueuePhotoPreload(activity: FragmentActivity, medium: Medium) {
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        activity.windowManager?.defaultDisplay?.getRealMetrics(metrics)
        val dims = PhotoSwipeOptimizer.resolveGlideTargetDimensions(
            metrics.widthPixels,
            metrics.heightPixels,
            activity.config.showHighestQuality,
        ) ?: return
        val includeGainmap = ColorModeHelper.isGainmapSupported() && activity.config.ultraHdrRendering
        val options = RequestOptions()
            .signature(medium.getKey())
            .format(DecodeFormat.PREFER_ARGB_8888)
            .set(IsolatedGlideOptions.INCLUDE_GAINMAP, includeGainmap)
            .priority(Priority.LOW)
            .diskCacheStrategy(DiskCacheStrategy.NONE)
            .skipMemoryCache(false)
            .fitCenter()
            .override(dims.first, dims.second)

        val target = Glide.with(activity)
            .load(medium.path)
            .apply(options)
            .preload(dims.first, dims.second)
        activeTargets[medium.path] = target
    }

    private fun prefetchPublicVideoPreview(
        activity: FragmentActivity,
        medium: Medium,
        savedVideoPositionProvider: (String) -> Long?,
    ) {
        val path = medium.path
        if ((savedVideoPositionProvider(path) ?: 0L) > 0L) {
            return
        }
        if (activity.config.rememberLastVideoPosition && activity.config.getLastVideoPosition(path) > 0) {
            return
        }
        if (VideoFragment.getCachedFrame(path) != null) {
            return
        }
        val metrics = activity.resources.displayMetrics
        val previewSize = VideoPlaybackUtils.resolvePreviewTargetDimensions(
            metrics.widthPixels,
            metrics.heightPixels,
        ) ?: return
        val options = applyPublicVideoPreviewCacheOptions(
            options = RequestOptions(),
            sourceSignature = medium.getKey(),
            frameTimeMicros = null,
        )
            .priority(Priority.LOW)
            .set(VideoDecoder.FRAME_OPTION, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            .optionalFitCenter()
            .override(previewSize.first, previewSize.second)

        val target = Glide.with(activity)
            .load(path)
            .apply(options)
            .preload(previewSize.first, previewSize.second)
        activeTargets[path] = target
    }
}
