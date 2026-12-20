package org.fossify.gallery

import android.os.Build
import androidx.exifinterface.media.ExifInterface
import com.bumptech.glide.Priority
import org.fossify.gallery.helpers.ColorModeHelper
import org.fossify.gallery.helpers.ROUNDED_CORNERS_BIG
import org.fossify.gallery.helpers.media.IsolatedFormatSniffer
import org.fossify.gallery.helpers.media.IsolatedMediaFormat
import org.fossify.gallery.helpers.media.IsolatedMetadataCache
import org.fossify.gallery.helpers.media.PhotoSwipeOptimizer
import org.fossify.gallery.helpers.media.ViewerGridCacheThumbnail
import org.fossify.gallery.helpers.media.ViewerMediaPrefetchScheduler
import org.fossify.gallery.helpers.media.ViewerMediaPrefetcher
import org.fossify.gallery.helpers.media.ViewerSwipePolicy
import org.fossify.gallery.helpers.media.isPreviewAspectCompatible
import org.fossify.gallery.helpers.media.resolveGlideTargetDimen
import org.fossify.gallery.helpers.media.shouldPreferImageDecoderForFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class IsolatedSwipeOptimizationTest {

    private fun locateRepoFile(relativePath: String): File {
        val candidates = listOf(
            File(relativePath),
            File("app/$relativePath"),
            File("../$relativePath"),
        )
        return candidates.first { it.exists() }
    }

    @Test
    fun photoSwipeOptimizerClassifiesStaticPathsAndTargetSizes() {
        assertTrue(PhotoSwipeOptimizer.isDefinitelyStaticByPath("/storage/emulated/0/DCIM/photo.jpg"))
        assertTrue(PhotoSwipeOptimizer.isDefinitelyStaticByPath("/storage/emulated/0/DCIM/photo.HEIC"))
        assertTrue(PhotoSwipeOptimizer.isDefinitelyStaticByPath("/storage/emulated/0/DCIM/raw.dng"))

        assertFalse(PhotoSwipeOptimizer.isDefinitelyStaticByPath("/storage/emulated/0/DCIM/anim.gif"))
        assertFalse(PhotoSwipeOptimizer.isDefinitelyStaticByPath("/storage/emulated/0/DCIM/anim.png"))
        assertFalse(PhotoSwipeOptimizer.isDefinitelyStaticByPath("/storage/emulated/0/DCIM/anim.apng"))
        assertFalse(PhotoSwipeOptimizer.isDefinitelyStaticByPath("/storage/emulated/0/DCIM/anim.webp"))
        assertFalse(PhotoSwipeOptimizer.isDefinitelyStaticByPath("content://media/external/images/media/42"))
        assertFalse(PhotoSwipeOptimizer.isDefinitelyStaticByPath("/storage/emulated/0/Vault/secret.bin"))
        assertFalse(PhotoSwipeOptimizer.isDefinitelyStaticByPath("/storage/emulated/0/Vault/secret.fenc"))

        assertEquals(1080 to 2400, PhotoSwipeOptimizer.resolveGlideTargetDimensions(1080, 2400, false))
        assertNull(PhotoSwipeOptimizer.resolveGlideTargetDimensions(1080, 2400, true))
        assertNull(PhotoSwipeOptimizer.resolveGlideTargetDimensions(0, 2400, false))

        assertTrue(
            PhotoSwipeOptimizer.shouldKeepAnimatedPlaying(
                isFragmentVisible = true,
                isResumed = true,
                isPagerScrolling = false,
            ),
        )
        assertTrue(
            PhotoSwipeOptimizer.shouldKeepAnimatedPlaying(
                isFragmentVisible = false,
                isResumed = true,
                isPagerScrolling = true,
            ),
        )
        assertFalse(
            PhotoSwipeOptimizer.shouldKeepAnimatedPlaying(
                isFragmentVisible = false,
                isResumed = true,
                isPagerScrolling = false,
            ),
        )
        assertFalse(
            PhotoSwipeOptimizer.shouldKeepAnimatedPlaying(
                isFragmentVisible = true,
                isResumed = false,
                isPagerScrolling = true,
            ),
        )

        assertEquals(ExifInterface.ORIENTATION_ROTATE_90, PhotoSwipeOptimizer.rotationDegreesToExifOrientation(90))
        assertEquals(ExifInterface.ORIENTATION_ROTATE_180, PhotoSwipeOptimizer.rotationDegreesToExifOrientation(180))
        assertEquals(ExifInterface.ORIENTATION_ROTATE_270, PhotoSwipeOptimizer.rotationDegreesToExifOrientation(270))
        assertEquals(ExifInterface.ORIENTATION_NORMAL, PhotoSwipeOptimizer.rotationDegreesToExifOrientation(0))
    }

    @Test
    fun isolatedMetadataCacheSegregatesVaultEntriesAndClearsOnLock() {
        val publicFile = File("C:/tmp/calypso-public-sample.jpg")
        val vaultFile = File("C:/tmp/calypso-vault-sample.enc")

        IsolatedMetadataCache.clearVault()
        IsolatedMetadataCache.putBounds(publicFile, isVault = false, width = 4000, height = 3000, rotationDegrees = 90)
        IsolatedMetadataCache.putAnimatedHint(publicFile, isVault = false, isAnimated = false)

        IsolatedMetadataCache.putBounds(vaultFile, isVault = true, width = 1920, height = 1080, rotationDegrees = 0)
        IsolatedMetadataCache.putAnimatedHint(vaultFile, isVault = true, isAnimated = true)

        val pub = IsolatedMetadataCache.get(publicFile, isVault = false)
        assertEquals(4000, pub?.width)
        assertEquals(3000, pub?.height)
        assertEquals(90, pub?.rotationDegrees)
        assertEquals(false, pub?.isAnimated)

        val vault = IsolatedMetadataCache.get(vaultFile, isVault = true)
        assertEquals(1920, vault?.width)
        assertEquals(1080, vault?.height)
        assertEquals(true, vault?.isAnimated)

        assertNull(IsolatedMetadataCache.get(publicFile, isVault = true))
        assertNull(IsolatedMetadataCache.get(vaultFile, isVault = false))

        IsolatedMetadataCache.clearVault()
        assertNull(IsolatedMetadataCache.get(vaultFile, isVault = true))
        assertEquals(4000, IsolatedMetadataCache.get(publicFile, isVault = false)?.width)
    }

    @Test
    fun swipeOptimizationSecurityAndLifecycleContractsHold() {
        val encSupportText = locateRepoFile(
            "app/src/main/kotlin/org/fossify/gallery/helpers/media/IsolatedEncryptedDecoderSupport.kt",
        ).readText()
        assertTrue(encSupportText.contains("IsolatedMetadataCache.clearVault()"))
        assertTrue(encSupportText.contains("VaultBitmapPool.clearAndZeroize()"))

        val vaultPoolText = locateRepoFile(
            "app/src/main/kotlin/org/fossify/gallery/helpers/media/VaultBitmapPool.kt",
        ).readText()
        assertTrue(vaultPoolText.contains("eraseColor(0)"))

        val photoFragmentText = locateRepoFile(
            "app/src/main/kotlin/org/fossify/gallery/fragments/PhotoFragment.kt",
        ).readText()
        assertTrue(photoFragmentText.contains("override fun onPageScrollStateChanged"))
        assertFalse(photoFragmentText.contains("toBitmapOrNull"))

        val colorModeText = locateRepoFile(
            "app/src/main/kotlin/org/fossify/gallery/helpers/ColorModeHelper.kt",
        ).readText()
        assertTrue(colorModeText.contains("window.colorMode == colorMode"))

        val regionStoreText = locateRepoFile(
            "app/src/main/kotlin/org/fossify/gallery/helpers/media/IsolatedRegionDecoderStore.kt",
        ).readText()
        assertTrue(regionStoreText.contains("colorSpaceId = IsolatedHdrTransport.extractColorSpaceId(bmp)"))

        assertFalse(ColorModeHelper.shouldPreferGesturesZoomForHdr(null, true))
        assertTrue(photoFragmentText.contains("shouldPreferGesturesZoomForHdr"))
    }

    @Test
    fun regionDecoderRefusesCustomIccColorSpaces() {
        val policyText = locateRepoFile(
            "app/src/main/kotlin/org/fossify/gallery/helpers/media/RegionColorSpacePolicy.kt",
        ).readText()
        assertTrue(policyText.contains("ColorSpace.Named.DISPLAY_P3"))
        assertTrue(policyText.contains("colorSpace === ColorSpace.get(it)"))
        assertTrue(policyText.contains("ColorSpace.Model.RGB"))

        val regionStoreText = locateRepoFile(
            "app/src/main/kotlin/org/fossify/gallery/helpers/media/IsolatedRegionDecoderStore.kt",
        ).readText()
        assertEquals(2, regionStoreText.lines().count { "RegionColorSpacePolicy.isSafeForRegionDecoding" in it })
        assertEquals(2, regionStoreText.lines().count { "IsolatedDecodeResult.STATUS_UNSUPPORTED" in it })

        val clientText = locateRepoFile(
            "app/src/main/kotlin/org/fossify/gallery/helpers/media/IsolatedRegionClient.kt",
        ).readText()
        assertTrue(clientText.contains("res.status == IsolatedDecodeResult.STATUS_OK"))
    }

    @Test
    fun flingPreloadDelayAndPriorityUpgradeAndGridCacheContractsHold() {
        assertEquals(0L, ViewerSwipePolicy.resolveEffectivePreloadDelayMs(true, 220L, true))
        assertEquals(220L, ViewerSwipePolicy.resolveEffectivePreloadDelayMs(false, 220L, true))
        assertEquals(
            ViewerSwipePolicy.OFFSCREEN_FLING_PRELOAD_DELAY_MS,
            ViewerSwipePolicy.resolveEffectivePreloadDelayMs(false, 0L, true),
        )
        assertEquals(0L, ViewerSwipePolicy.resolveEffectivePreloadDelayMs(false, 0L, false))

        assertTrue(
            ViewerSwipePolicy.shouldUpgradeVisiblePhotoLoad(
                hasStartedImageLoad = true,
                hasMainResourceLoaded = false,
                lastPriority = Priority.NORMAL,
                isAnimatedMedia = false,
                isSvg = false,
            ),
        )
        assertFalse(
            ViewerSwipePolicy.shouldUpgradeVisiblePhotoLoad(
                hasStartedImageLoad = true,
                hasMainResourceLoaded = false,
                lastPriority = Priority.IMMEDIATE,
                isAnimatedMedia = false,
                isSvg = false,
            ),
        )
        assertFalse(
            ViewerSwipePolicy.shouldUpgradeVisiblePhotoLoad(
                hasStartedImageLoad = true,
                hasMainResourceLoaded = true,
                lastPriority = Priority.NORMAL,
                isAnimatedMedia = false,
                isSvg = false,
            ),
        )
        assertFalse(
            ViewerSwipePolicy.shouldUpgradeVisiblePhotoLoad(
                hasStartedImageLoad = true,
                hasMainResourceLoaded = false,
                lastPriority = null,
                isAnimatedMedia = false,
                isSvg = false,
            ),
        )

        val animSample = File(System.getProperty("java.io.tmpdir"), "calypso-anim-hint-sample.webp")
        IsolatedMetadataCache.putAnimatedHint(animSample, isVault = false, isAnimated = false)
        assertEquals(false, ViewerSwipePolicy.cachedAnimatedHint(animSample.absolutePath))
        assertNull(ViewerSwipePolicy.cachedAnimatedHint("content://media/external/images/media/1"))

        ViewerGridCacheThumbnail.clearSpec()
        assertNull(ViewerGridCacheThumbnail.currentSpec())
        ViewerGridCacheThumbnail.recordSpec(0, 300, true, ROUNDED_CORNERS_BIG)
        assertNull(ViewerGridCacheThumbnail.currentSpec())
        ViewerGridCacheThumbnail.recordSpec(360, 360, true, ROUNDED_CORNERS_BIG)
        assertEquals(360, ViewerGridCacheThumbnail.currentSpec()?.width)

        val bridgeText = locateRepoFile(
            "app/src/main/kotlin/org/fossify/gallery/helpers/media/IsolatedServiceBridge.kt",
        ).readText()
        assertTrue(bridgeText.contains("immediateDecodeExecutor"))
        assertTrue(bridgeText.contains("if (priority == PRIORITY_IMMEDIATE) immediateDecodeExecutor"))

        val cacheThumbText = locateRepoFile(
            "app/src/main/kotlin/org/fossify/gallery/helpers/media/ViewerGridCacheThumbnail.kt",
        ).readText()
        assertTrue(cacheThumbText.contains("onlyRetrieveFromCache(true)"))
        assertTrue(cacheThumbText.contains("CryptoManager.isEncryptedFile(path)"))

        val photoFragmentText = locateRepoFile(
            "app/src/main/kotlin/org/fossify/gallery/fragments/PhotoFragment.kt",
        ).readText()
        assertTrue(photoFragmentText.contains("ViewerGridCacheThumbnail"))
        assertTrue(photoFragmentText.contains("resolveEffectivePreloadDelayMs"))
        assertTrue(photoFragmentText.contains("shouldUpgradeVisiblePhotoLoad"))

        val videoFragmentText = locateRepoFile(
            "app/src/main/kotlin/org/fossify/gallery/fragments/VideoFragment.kt",
        ).readText()
        assertTrue(videoFragmentText.contains("ViewerGridCacheThumbnail"))
        assertTrue(videoFragmentText.contains("resolveEffectivePreloadDelayMs"))
    }

    @Test
    fun publicPreviewFallbackAndIsolatedDecoderExpressContractsHold() {
        assertTrue(ViewerGridCacheThumbnail.shouldAttachPublicPreviewFallback("/DCIM/IMG_1.jpg", 600_000L, 0))
        assertTrue(ViewerGridCacheThumbnail.shouldAttachPublicPreviewFallback("/DCIM/IMG_1.heic", 0L, 0))
        assertTrue(ViewerGridCacheThumbnail.shouldAttachPublicPreviewFallback("/DCIM/IMG_1.dng", 600_000L, 0))
        assertFalse(ViewerGridCacheThumbnail.shouldAttachPublicPreviewFallback("/DCIM/photo.png", 600_000L, 0))
        assertFalse(ViewerGridCacheThumbnail.shouldAttachPublicPreviewFallback("/DCIM/photo.webp", 600_000L, 0))
        assertFalse(ViewerGridCacheThumbnail.shouldAttachPublicPreviewFallback("/DCIM/photo.gif", 600_000L, 0))
        assertFalse(ViewerGridCacheThumbnail.shouldAttachPublicPreviewFallback("/DCIM/photo.jxl", 600_000L, 0))
        assertFalse(ViewerGridCacheThumbnail.shouldAttachPublicPreviewFallback("/DCIM/photo.svg", 600_000L, 0))
        assertFalse(ViewerGridCacheThumbnail.shouldAttachPublicPreviewFallback("/DCIM/photo.avif", 600_000L, 0))
        assertFalse(ViewerGridCacheThumbnail.shouldAttachPublicPreviewFallback("/DCIM/small.jpg", 200_000L, 0))
        assertFalse(ViewerGridCacheThumbnail.shouldAttachPublicPreviewFallback("/DCIM/IMG_1.jpg", 600_000L, 90))
        assertFalse(ViewerGridCacheThumbnail.shouldAttachPublicPreviewFallback("/vault/abc.bin", 600_000L, 0))
        assertFalse(ViewerGridCacheThumbnail.shouldAttachPublicPreviewFallback("", 600_000L, 0))

        assertTrue(isPreviewAspectCompatible(4000, 3000, 320, 240))
        assertFalse(isPreviewAspectCompatible(4000, 3000, 240, 320))
        assertFalse(isPreviewAspectCompatible(4000, 2250, 320, 320))
        assertFalse(isPreviewAspectCompatible(0, 3000, 320, 240))

        assertTrue(shouldPreferImageDecoderForFormat(IsolatedMediaFormat.HEIC, true, Build.VERSION_CODES.P))
        assertTrue(shouldPreferImageDecoderForFormat(IsolatedMediaFormat.AVIF, true, Build.VERSION_CODES.TIRAMISU))
        assertFalse(shouldPreferImageDecoderForFormat(IsolatedMediaFormat.JPEG, true, Build.VERSION_CODES.TIRAMISU))
        assertFalse(shouldPreferImageDecoderForFormat(IsolatedMediaFormat.RAW, true, Build.VERSION_CODES.TIRAMISU))
        assertFalse(shouldPreferImageDecoderForFormat(IsolatedMediaFormat.HEIC, false, Build.VERSION_CODES.TIRAMISU))
        assertFalse(shouldPreferImageDecoderForFormat(IsolatedMediaFormat.HEIC, true, Build.VERSION_CODES.O_MR1))

        val photoFragmentText = locateRepoFile(
            "app/src/main/kotlin/org/fossify/gallery/fragments/PhotoFragment.kt",
        ).readText()
        assertTrue(photoFragmentText.contains("mZoomableViewRunnable"))
        assertFalse(photoFragmentText.contains(".placeholder(existingDrawable)"))

        val serviceText = locateRepoFile(
            "app/src/main/kotlin/org/fossify/gallery/helpers/media/IsolatedMediaDecoderService.kt",
        ).readText()
        assertTrue(serviceText.contains("IMMEDIATE_CONCURRENT_DECODES = 2"))
        assertTrue(serviceText.contains("FLAG_PREFER_EMBEDDED_PREVIEW"))
    }

    @Test
    fun fastHeaderBoundsAndExifCheckHandlePngAndWebpVariants() {
        val pngNoExif = byteArrayOf(
            0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
            0x00, 0x00, 0x00, 0x0D, 0x49, 0x48, 0x44, 0x52,
            0x00, 0x00, 0x07, 0x80.toByte(), // 1920
            0x00, 0x00, 0x04, 0x38, // 1080
            0x08, 0x06, 0x00, 0x00, 0x00,
            0x00, 0x00, 0x00, 0x00,
            0x00, 0x00, 0x00, 0x00, 0x49, 0x45, 0x4E, 0x44,
        )
        assertEquals(1920 to 1080, IsolatedFormatSniffer.parseFastHeaderBounds(IsolatedMediaFormat.PNG, pngNoExif))
        assertFalse(IsolatedFormatSniffer.mightContainExif(IsolatedMediaFormat.PNG, pngNoExif))

        val pngWithExif = byteArrayOf(
            0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
            0x00, 0x00, 0x00, 0x0D, 0x49, 0x48, 0x44, 0x52,
            0x00, 0x00, 0x04, 0x00, 0x00, 0x00, 0x03, 0x00,
            0x08, 0x02, 0x00, 0x00, 0x00,
            0x00, 0x00, 0x00, 0x00,
            0x00, 0x00, 0x00, 0x02, 0x65, 0x58, 0x49, 0x66, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
        )
        assertTrue(IsolatedFormatSniffer.mightContainExif(IsolatedMediaFormat.PNG, pngWithExif))

        // WebP VP8X: 1200x800 (stored as w-1=1199=0x04AF, h-1=799=0x031F), flags=0x08 (EXIF bit)
        val webpVp8xExif = byteArrayOf(
            'R'.code.toByte(), 'I'.code.toByte(), 'F'.code.toByte(), 'F'.code.toByte(),
            0x20, 0x00, 0x00, 0x00,
            'W'.code.toByte(), 'E'.code.toByte(), 'B'.code.toByte(), 'P'.code.toByte(),
            'V'.code.toByte(), 'P'.code.toByte(), '8'.code.toByte(), 'X'.code.toByte(),
            0x0A, 0x00, 0x00, 0x00,
            0x08, 0x00, 0x00, 0x00,
            0xAF.toByte(), 0x04, 0x00,
            0x1F, 0x03, 0x00,
        )
        assertEquals(1200 to 800, IsolatedFormatSniffer.parseFastHeaderBounds(IsolatedMediaFormat.WEBP, webpVp8xExif))
        assertTrue(IsolatedFormatSniffer.mightContainExif(IsolatedMediaFormat.WEBP, webpVp8xExif))

        // WebP VP8L: 640x480 -> w-1=639 (0x027F), h-1=479 (0x01DF)
        val wMinus1 = 639
        val hMinus1 = 479
        val packedVp8l = wMinus1 or (hMinus1 shl 14)
        val webpVp8l = byteArrayOf(
            'R'.code.toByte(), 'I'.code.toByte(), 'F'.code.toByte(), 'F'.code.toByte(),
            0x20, 0x00, 0x00, 0x00,
            'W'.code.toByte(), 'E'.code.toByte(), 'B'.code.toByte(), 'P'.code.toByte(),
            'V'.code.toByte(), 'P'.code.toByte(), '8'.code.toByte(), 'L'.code.toByte(),
            0x0C, 0x00, 0x00, 0x00,
            0x2F,
            (packedVp8l and 0xFF).toByte(),
            ((packedVp8l ushr 8) and 0xFF).toByte(),
            ((packedVp8l ushr 16) and 0xFF).toByte(),
            ((packedVp8l ushr 24) and 0xFF).toByte(),
        )
        assertEquals(640 to 480, IsolatedFormatSniffer.parseFastHeaderBounds(IsolatedMediaFormat.WEBP, webpVp8l))
        assertFalse(IsolatedFormatSniffer.mightContainExif(IsolatedMediaFormat.WEBP, webpVp8l))

        // WebP lossy VP8: 800x600
        val webpVp8 = byteArrayOf(
            'R'.code.toByte(), 'I'.code.toByte(), 'F'.code.toByte(), 'F'.code.toByte(),
            0x20, 0x00, 0x00, 0x00,
            'W'.code.toByte(), 'E'.code.toByte(), 'B'.code.toByte(), 'P'.code.toByte(),
            'V'.code.toByte(), 'P'.code.toByte(), '8'.code.toByte(), ' '.code.toByte(),
            0x10, 0x00, 0x00, 0x00,
            0x00, 0x00, 0x00,
            0x9D.toByte(), 0x01, 0x2A,
            0x20, 0x03, // 800
            0x58, 0x02, // 600
        )
        assertEquals(800 to 600, IsolatedFormatSniffer.parseFastHeaderBounds(IsolatedMediaFormat.WEBP, webpVp8))
        assertFalse(IsolatedFormatSniffer.mightContainExif(IsolatedMediaFormat.WEBP, webpVp8))
        assertNull(IsolatedFormatSniffer.parseFastHeaderBounds(IsolatedMediaFormat.WEBP, byteArrayOf(1, 2, 3)))
        assertFalse(IsolatedFormatSniffer.mightContainExif(IsolatedMediaFormat.GIF, byteArrayOf()))
        assertTrue(IsolatedFormatSniffer.mightContainExif(IsolatedMediaFormat.JPEG, byteArrayOf()))
    }

    @Test
    fun directionalMediaPrefetcherIndicesAndVaultExclusionsHold() {
        assertEquals(listOf(2), ViewerMediaPrefetcher.computePrefetchIndices(0, -1, 5))
        assertEquals(listOf(7, 3), ViewerMediaPrefetcher.computePrefetchIndices(5, -1, 10))
        assertEquals(listOf(7, 8), ViewerMediaPrefetcher.computePrefetchIndices(5, 4, 10))
        assertEquals(listOf(3, 2), ViewerMediaPrefetcher.computePrefetchIndices(5, 6, 10))
        assertEquals(listOf(0), ViewerMediaPrefetcher.computePrefetchIndices(2, 3, 10))
        assertTrue(ViewerMediaPrefetcher.computePrefetchIndices(0, 0, 2).isEmpty())
        assertTrue(ViewerMediaPrefetcher.computePrefetchIndices(-1, 0, 5).isEmpty())

        val prefetcherText = locateRepoFile(
            "app/src/main/kotlin/org/fossify/gallery/helpers/media/ViewerMediaPrefetcher.kt",
        ).readText()
        assertTrue(prefetcherText.contains("CryptoManager.isEncryptedFile(path)"))
        assertTrue(prefetcherText.contains("path.startsWith(\"content://\")"))
        assertTrue(prefetcherText.contains("DiskCacheStrategy.NONE"))
        assertTrue(prefetcherText.contains("shouldPrefetchVideoPreview(isVideoPlaying)"))
        assertTrue(ViewerMediaPrefetchScheduler.shouldPrefetchVideoPreview(isVideoPlaying = false))
        assertFalse(ViewerMediaPrefetchScheduler.shouldPrefetchVideoPreview(isVideoPlaying = true))

        val schedulerText = locateRepoFile(
            "app/src/main/kotlin/org/fossify/gallery/helpers/media/ViewerMediaPrefetchScheduler.kt",
        ).readText()
        assertTrue(schedulerText.contains("ShufflePreloadPolicy.OFFSCREEN_SHUFFLE_PRELOAD_DELAY_MS"))
        val viewerText = locateRepoFile(
            "app/src/main/kotlin/org/fossify/gallery/activities/ViewPagerActivity.kt",
        ).readText()
        assertTrue(viewerText.contains("mMediaPrefetcher.scheduleAfterShuffle("))
        assertTrue(viewerText.contains("isCurrentVideoActivelyPlaying"))
    }

    @Test
    fun gridThumbnailCacheSpecParityContractsHold() {
        assertEquals(160, resolveGlideTargetDimen(viewSize = 0, paramSize = 168, paddingSize = 8))
        assertEquals(360, resolveGlideTargetDimen(viewSize = 368, paramSize = -1, paddingSize = 8))
        assertEquals(360, resolveGlideTargetDimen(viewSize = 368, paramSize = -2, paddingSize = 8))
        assertEquals(0, resolveGlideTargetDimen(viewSize = 0, paramSize = -1, paddingSize = 0))
        assertEquals(0, resolveGlideTargetDimen(viewSize = 8, paramSize = -1, paddingSize = 8))

        val contextText = locateRepoFile(
            "app/src/main/kotlin/org/fossify/gallery/extensions/Context.kt",
        ).readText()
        assertTrue(contextText.contains("recordViewerGridSpec: Boolean = false"))
        assertTrue(contextText.contains("if (recordViewerGridSpec && !isEncrypted"))
        assertTrue(contextText.contains("applyGridThumbnailTransform"))

        val mediaAdapterText = locateRepoFile(
            "app/src/main/kotlin/org/fossify/gallery/adapters/MediaAdapter.kt",
        ).readText()
        assertTrue(mediaAdapterText.contains("recordViewerGridSpec = true"))

        val directoryAdapterText = locateRepoFile(
            "app/src/main/kotlin/org/fossify/gallery/adapters/DirectoryAdapter.kt",
        ).readText()
        assertFalse(directoryAdapterText.contains("recordViewerGridSpec = true"))

        val cacheThumbText = locateRepoFile(
            "app/src/main/kotlin/org/fossify/gallery/helpers/media/ViewerGridCacheThumbnail.kt",
        ).readText()
        assertTrue(cacheThumbText.contains("pendingLayoutCapture"))
        assertTrue(cacheThumbText.contains("applyGridThumbnailTransform"))
        assertFalse(cacheThumbText.contains("if (latestGridSpec == null)"))

        val videoFragmentText = locateRepoFile(
            "app/src/main/kotlin/org/fossify/gallery/fragments/VideoFragment.kt",
        ).readText()
        assertTrue(
            videoFragmentText.contains("context, Glide.with(this), getPathToLoad(mMedium), mMedium.getKey()"),
        )
        assertTrue(
            videoFragmentText.contains(
                "requireContext(), Glide.with(this), getPathToLoad(mMedium), mMedium.getKey()",
            ),
        )
    }
}
