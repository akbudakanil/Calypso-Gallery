package org.fossify.gallery.helpers.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import android.view.View
import android.widget.ImageView
import com.bumptech.glide.Priority
import com.bumptech.glide.RequestBuilder
import com.bumptech.glide.RequestManager
import com.bumptech.glide.load.DataSource
import com.bumptech.glide.load.DecodeFormat
import com.bumptech.glide.load.Key
import com.bumptech.glide.load.MultiTransformation
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.load.engine.GlideException
import com.bumptech.glide.load.resource.bitmap.CenterCrop
import com.bumptech.glide.load.resource.bitmap.FitCenter
import com.bumptech.glide.load.resource.bitmap.RoundedCorners
import com.bumptech.glide.request.RequestListener
import com.bumptech.glide.request.RequestOptions
import com.bumptech.glide.request.target.Target
import org.fossify.gallery.extensions.useThumbnailWebpCache
import org.fossify.gallery.helpers.CryptoManager
import org.fossify.gallery.helpers.ROUNDED_CORNERS_NONE
import org.fossify.gallery.helpers.ROUNDED_CORNERS_SMALL
import java.io.File
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

internal data class GridThumbnailCacheSpec(
    val width: Int,
    val height: Int,
    val cropThumbnails: Boolean,
    val roundCorners: Int,
)

internal object ViewerSwipePolicy {
    const val OFFSCREEN_FLING_PRELOAD_DELAY_MS = 40L

    fun resolveEffectivePreloadDelayMs(
        isFragmentVisible: Boolean,
        shufflePreloadDelayMs: Long,
        isPagerScrolling: Boolean,
    ): Long {
        return when {
            isFragmentVisible -> 0L
            shufflePreloadDelayMs > 0L -> shufflePreloadDelayMs
            isPagerScrolling -> OFFSCREEN_FLING_PRELOAD_DELAY_MS
            else -> 0L
        }
    }

    fun cachedAnimatedHint(path: String): Boolean? {
        if (path.isEmpty() || path.startsWith("content://")) return null
        val file = File(path.removePrefix("file://"))
        return IsolatedMetadataCache.get(file, CryptoManager.isEncryptedFile(path))?.isAnimated
    }

    fun shouldUpgradeVisiblePhotoLoad(
        hasStartedImageLoad: Boolean,
        hasMainResourceLoaded: Boolean,
        lastPriority: Priority?,
        isAnimatedMedia: Boolean,
        isSvg: Boolean,
    ): Boolean {
        return hasStartedImageLoad &&
            !hasMainResourceLoaded &&
            lastPriority != null &&
            lastPriority != Priority.IMMEDIATE &&
            !isAnimatedMedia &&
            !isSvg
    }
}

/**
 * Reuses already-cached public grid WebP/RAM thumbnails in fullscreen viewers via
 * `onlyRetrieveFromCache(true)` so rapid swiping renders an immediate cover with zero
 * extra decode cost and zero Vault cache exposure.
 */
internal object ViewerGridCacheThumbnail {
    const val LARGE_PHOTO_PREVIEW_THRESHOLD_BYTES = 500_000L
    const val PUBLIC_PREVIEW_FALLBACK_SIZE_PX = 320
    private val NO_EMBEDDED_PREVIEW_EXTENSIONS = setOf(
        "png", "apng", "webp", "gif", "jxl", "svg", "avif", "bmp", "ico",
    )

    @Volatile
    private var latestGridSpec: GridThumbnailCacheSpec? = null
    private val pendingLayoutCapture = AtomicBoolean(false)

    fun recordSpec(width: Int, height: Int, cropThumbnails: Boolean, roundCorners: Int) {
        if (width <= 0 || height <= 0) return
        latestGridSpec = GridThumbnailCacheSpec(
            width = width,
            height = height,
            cropThumbnails = cropThumbnails,
            roundCorners = roundCorners,
        )
    }

    fun currentSpec(): GridThumbnailCacheSpec? = latestGridSpec

    /**
     * A grid thumbnail may only cover the fullscreen viewer when it keeps the media's aspect ratio.
     * Center-cropped or rounded-corner grid thumbnails would show as a cropped rectangle with empty
     * sides until the full image replaces them.
     */
    internal fun isViewerCoverCompatible(spec: GridThumbnailCacheSpec): Boolean {
        return !spec.cropThumbnails && spec.roundCorners == ROUNDED_CORNERS_NONE
    }

    fun clearSpec() {
        latestGridSpec = null
        pendingLayoutCapture.set(false)
    }

    fun recordFromGridView(target: View, cropThumbnails: Boolean, roundCorners: Int) {
        val horizontalPadding = target.paddingLeft + target.paddingRight
        val verticalPadding = target.paddingTop + target.paddingBottom
        val paramWidth = target.layoutParams?.width ?: 0
        val paramHeight = target.layoutParams?.height ?: 0
        val width = resolveGlideTargetDimen(target.width, paramWidth, horizontalPadding)
        val height = resolveGlideTargetDimen(target.height, paramHeight, verticalPadding)
        if (width > 0 && height > 0) {
            recordSpec(width, height, cropThumbnails, roundCorners)
        }
        val needsPostLayoutCapture = width <= 0 || height <= 0 || target.isLayoutRequested
        if (needsPostLayoutCapture && pendingLayoutCapture.compareAndSet(false, true)) {
            target.post {
                pendingLayoutCapture.set(false)
                val postW = resolveGlideTargetDimen(
                    target.width,
                    target.layoutParams?.width ?: 0,
                    target.paddingLeft + target.paddingRight,
                )
                val postH = resolveGlideTargetDimen(
                    target.height,
                    target.layoutParams?.height ?: 0,
                    target.paddingTop + target.paddingBottom,
                )
                recordSpec(postW, postH, cropThumbnails, roundCorners)
            }
        }
    }

    fun buildCacheOnlyRequest(
        context: Context,
        requestManager: RequestManager,
        path: String,
        sourceSignature: Key,
        onThumbnailReady: ((Drawable) -> Unit)? = null,
    ): RequestBuilder<Drawable>? {
        if (path.isEmpty() || CryptoManager.isEncryptedFile(path)) return null
        val spec = latestGridSpec ?: return null
        if (spec.width <= 0 || spec.height <= 0) return null
        if (!isViewerCoverCompatible(spec)) return null

        val options = buildGridMatchingOptions(context, spec, sourceSignature)
        var builder = requestManager.load(path).apply(options)
        if (onThumbnailReady != null) {
            builder = builder.listener(drawableReadyListener(onThumbnailReady))
        }
        return builder
    }

    fun drawableReadyListener(onReady: (Drawable) -> Unit): RequestListener<Drawable> {
        return object : RequestListener<Drawable> {
            override fun onLoadFailed(
                e: GlideException?,
                model: Any?,
                target: Target<Drawable>,
                isFirstResource: Boolean,
            ): Boolean = false

            override fun onResourceReady(
                resource: Drawable,
                model: Any,
                target: Target<Drawable>,
                dataSource: DataSource,
                isFirstResource: Boolean,
            ): Boolean {
                onReady(resource)
                return false
            }
        }
    }

    fun loadCachedIntoTarget(
        context: Context,
        requestManager: RequestManager,
        path: String,
        sourceSignature: Key,
        target: ImageView,
    ): Boolean {
        if (target.drawable != null) return false
        val request = buildCacheOnlyRequest(context, requestManager, path, sourceSignature) ?: return false
        request.into(target)
        return true
    }

    fun shouldAttachPublicPreviewFallback(path: String, fileSizeBytes: Long, rotationDegrees: Int): Boolean {
        if (path.isEmpty() || rotationDegrees != 0 || CryptoManager.isEncryptedFile(path)) return false
        val clean = path.substringBefore('?').substringBefore('#')
        val dot = clean.lastIndexOf('.')
        if (dot in 0 until clean.lastIndex) {
            val ext = clean.substring(dot + 1).lowercase(Locale.US)
            if (ext in NO_EMBEDDED_PREVIEW_EXTENSIONS) return false
        }
        return fileSizeBytes <= 0L || fileSizeBytes > LARGE_PHOTO_PREVIEW_THRESHOLD_BYTES
    }

    @Suppress("LongParameterList")
    fun attachPublicThumbnailIfEligible(
        context: Context,
        requestManager: RequestManager,
        mainBuilder: RequestBuilder<Drawable>,
        path: String,
        sourceSignature: Key,
        rotationDegrees: Int,
        fileSizeBytes: Long = 0L,
        onThumbnailReady: ((Drawable) -> Unit)? = null,
    ): RequestBuilder<Drawable> {
        if (rotationDegrees != 0 || path.isEmpty() || CryptoManager.isEncryptedFile(path)) {
            return mainBuilder
        }
        val gridThumb = buildCacheOnlyRequest(context, requestManager, path, sourceSignature, onThumbnailReady)
        val fallbackPreview = if (shouldAttachPublicPreviewFallback(path, fileSizeBytes, rotationDegrees)) {
            buildFastPublicPreviewRequest(
                requestManager,
                path,
                sourceSignature,
                onThumbnailReady?.let(::drawableReadyListener),
            )
        } else {
            null
        }
        val thumbChain = when {
            gridThumb != null && fallbackPreview != null -> gridThumb.error(fallbackPreview)
            gridThumb != null -> gridThumb
            else -> fallbackPreview
        }
        return if (thumbChain != null) mainBuilder.thumbnail(thumbChain) else mainBuilder
    }
}

private fun buildFastPublicPreviewRequest(
    requestManager: RequestManager,
    path: String,
    sourceSignature: Key,
    readyListener: RequestListener<Drawable>? = null,
): RequestBuilder<Drawable> {
    val options = RequestOptions()
        .signature(sourceSignature)
        .diskCacheStrategy(DiskCacheStrategy.NONE)
        .skipMemoryCache(false)
        .priority(Priority.IMMEDIATE)
        .fitCenter()
        .override(
            ViewerGridCacheThumbnail.PUBLIC_PREVIEW_FALLBACK_SIZE_PX,
            ViewerGridCacheThumbnail.PUBLIC_PREVIEW_FALLBACK_SIZE_PX,
        )
        .dontAnimate()
    var builder = requestManager.load(path).apply(options)
    if (readyListener != null) {
        builder = builder.listener(readyListener)
    }
    return builder
}

internal fun resolveGlideTargetDimen(viewSize: Int, paramSize: Int, paddingSize: Int): Int {
    val adjustedParamSize = paramSize - paddingSize
    if (adjustedParamSize > 0) return adjustedParamSize
    val adjustedViewSize = viewSize - paddingSize
    return if (adjustedViewSize > 0) adjustedViewSize else 0
}

internal fun applyGridThumbnailTransform(
    context: Context,
    options: RequestOptions,
    cropThumbnails: Boolean,
    roundCorners: Int,
): RequestOptions {
    val transform = when {
        roundCorners != ROUNDED_CORNERS_NONE -> {
            val cornerSize = if (roundCorners == ROUNDED_CORNERS_SMALL) {
                org.fossify.commons.R.dimen.rounded_corner_radius_small
            } else {
                org.fossify.commons.R.dimen.rounded_corner_radius_big
            }
            val cornerRadius = context.resources.getDimension(cornerSize).toInt()
            MultiTransformation(CenterCrop(), RoundedCorners(cornerRadius))
        }
        cropThumbnails -> CenterCrop()
        else -> FitCenter()
    }
    return options.optionalTransform(transform)
}

private fun buildGridMatchingOptions(
    context: Context,
    spec: GridThumbnailCacheSpec,
    sourceSignature: Key,
): RequestOptions {
    val options = RequestOptions()
        .useThumbnailWebpCache(sourceSignature)
        .skipMemoryCache(false)
        .priority(Priority.IMMEDIATE)
        .diskCacheStrategy(DiskCacheStrategy.RESOURCE)
        .format(DecodeFormat.PREFER_ARGB_8888)
        .dontAnimate()
        .decode(Bitmap::class.java)
        .override(spec.width, spec.height)
        .onlyRetrieveFromCache(true)
        .set(IsolatedGlideOptions.SCALE_CENTER_CROP, spec.cropThumbnails)

    return applyGridThumbnailTransform(context, options, spec.cropThumbnails, spec.roundCorners)
}
