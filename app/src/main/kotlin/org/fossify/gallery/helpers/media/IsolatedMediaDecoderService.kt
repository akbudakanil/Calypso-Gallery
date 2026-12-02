package org.fossify.gallery.helpers.media

import android.app.Service
import android.content.Intent
import android.os.Binder
import android.os.IBinder
import java.util.concurrent.Semaphore

private const val MIN_CONCURRENT_HEAVY_DECODES = 2
private const val MAX_CONCURRENT_HEAVY_DECODES = 2
private const val IMMEDIATE_CONCURRENT_DECODES = 2
private const val HEAVY_DECODE_MIN_BYTES = 500_000L

/**
 * Runs in `android:isolatedProcess="true"` with no filesystem, network, or main-process memory access.
 */
open class IsolatedMediaDecoderService : Service() {
    protected open val allowTrustedCacheFastPath: Boolean = true

    private val heavyDecodeSemaphore = Semaphore(
        Runtime.getRuntime().availableProcessors().coerceIn(
            MIN_CONCURRENT_HEAVY_DECODES,
            MAX_CONCURRENT_HEAVY_DECODES,
        ),
        true,
    )
    private val immediateDecodeSemaphore = Semaphore(IMMEDIATE_CONCURRENT_DECODES, true)

    private val binder = object : IIsolatedMediaDecoder.Stub() {
        override fun probeBounds(request: IsolatedDecodeRequest?): IsolatedBoundsResult {
            val req = request ?: return IsolatedBoundsResult(IsolatedDecodeResult.STATUS_INVALID_INPUT)
            val token = Binder.clearCallingIdentity()
            return try {
                req.use { IsolatedMediaDecoders.probeBounds(it) }
            } finally {
                Binder.restoreCallingIdentity(token)
            }
        }

        override fun decodeStatic(request: IsolatedDecodeRequest?): IsolatedDecodeResult {
            val req = request ?: return IsolatedDecodeResult(IsolatedDecodeResult.STATUS_INVALID_INPUT)
            val token = Binder.clearCallingIdentity()
            val isPreview = (req.flags and IsolatedDecodeRequest.FLAG_PREFER_EMBEDDED_PREVIEW) != 0
            val isHeavy = !isPreview && (req.inputLength <= 0L || req.inputLength > HEAVY_DECODE_MIN_BYTES)
            val lane = if (!isHeavy) {
                null
            } else if ((req.flags and IsolatedDecodeRequest.FLAG_HIGH_PRIORITY) != 0) {
                immediateDecodeSemaphore
            } else {
                heavyDecodeSemaphore
            }
            lane?.acquire()
            return try {
                val effectiveReq = if (!allowTrustedCacheFastPath &&
                    (req.flags and IsolatedDecodeRequest.FLAG_TRUSTED_PUBLIC_CACHE) != 0
                ) {
                    req.copy(flags = req.flags and IsolatedDecodeRequest.FLAG_TRUSTED_PUBLIC_CACHE.inv())
                } else {
                    req
                }
                req.use { IsolatedMediaDecoders.decodeStatic(effectiveReq) }
            } finally {
                lane?.release()
                Binder.restoreCallingIdentity(token)
            }
        }

        override fun openRegionSession(request: IsolatedDecodeRequest?): IsolatedRegionOpenResult {
            val req = request ?: return IsolatedRegionOpenResult(IsolatedDecodeResult.STATUS_INVALID_INPUT)
            val token = Binder.clearCallingIdentity()
            return try {
                req.use { IsolatedRegionDecoderStore.openSession(it) }
            } finally {
                Binder.restoreCallingIdentity(token)
            }
        }

        override fun decodeRegionTile(
            sessionId: Long,
            left: Int,
            top: Int,
            right: Int,
            bottom: Int,
            sampleSize: Int,
        ): IsolatedDecodeResult {
            val token = Binder.clearCallingIdentity()
            return try {
                IsolatedRegionDecoderStore.decodeTile(sessionId, left, top, right, bottom, sampleSize)
            } finally {
                Binder.restoreCallingIdentity(token)
            }
        }

        override fun closeRegionSession(sessionId: Long) {
            val token = Binder.clearCallingIdentity()
            try {
                IsolatedRegionDecoderStore.closeSession(sessionId)
            } finally {
                Binder.restoreCallingIdentity(token)
            }
        }

        override fun openGifSession(request: IsolatedDecodeRequest?): IsolatedGifOpenResult {
            val safeRequest = request ?: return IsolatedGifOpenResult(
                status = IsolatedDecodeResult.STATUS_INVALID_INPUT,
            )
            val token = Binder.clearCallingIdentity()
            return try {
                IsolatedGifSessionStore.openSession(safeRequest)
            } finally {
                Binder.restoreCallingIdentity(token)
            }
        }

        override fun renderGifFrame(sessionId: Long, frameIndex: Int, targetSlot: Int): IsolatedGifFrameResult {
            val token = Binder.clearCallingIdentity()
            return try {
                IsolatedGifSessionStore.renderFrame(sessionId, frameIndex, targetSlot)
            } finally {
                Binder.restoreCallingIdentity(token)
            }
        }

        override fun closeGifSession(sessionId: Long) {
            val token = Binder.clearCallingIdentity()
            try {
                IsolatedGifSessionStore.closeSession(sessionId)
            } finally {
                Binder.restoreCallingIdentity(token)
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= TRIM_MEMORY_RUNNING_LOW) {
            IsolatedRegionDecoderStore.closeAll()
        }
    }

    override fun onLowMemory() {
        super.onLowMemory()
        IsolatedRegionDecoderStore.closeAll()
    }

    override fun onDestroy() {
        IsolatedRegionDecoderStore.closeAll()
        IsolatedGifSessionStore.closeAll()
        super.onDestroy()
    }
}

/**
 * Dedicated isolated decoder process for decrypted Vault media; unbound immediately on vault lock.
 */
class VaultIsolatedMediaDecoderService : IsolatedMediaDecoderService() {
    override val allowTrustedCacheFastPath: Boolean = false
}
