package org.fossify.gallery.helpers

import android.net.Uri
import androidx.annotation.VisibleForTesting
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.BaseDataSource
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import org.fossify.gallery.helpers.vault.VaultLockAwareStream
import org.fossify.gallery.helpers.vault.VaultPlaybackSessionRegistry
import java.io.EOFException
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.channels.SeekableByteChannel
import java.security.GeneralSecurityException
import java.util.Collections
import java.util.WeakHashMap

/**
 * Lock-aware Media3 [DataSource] for canonical `FGVLTENC` v1 vault videos.
 *
 * Reuses a single session-bound Tink [SeekableByteChannel] and an off-heap direct read-ahead
 * buffer across seeks for the same unchanged file while the vault remains unlocked. Never caches
 * raw DEKs in JVM memory (ADR 0010), and immediately closes channels + zeroes buffered plaintext on
 * [closeAndZeroizeOnLock] / [releaseSession].
 */
@UnstableApi
class EncryptedMediaDataSource : BaseDataSource(false), VaultLockAwareStream {
    private val readProbe = MediaReadPatternProbe()
    private val sessionState = VaultReadAheadSession(this)
    private var uri: Uri? = null
    private var bytesRemaining: Long = 0L
    private var opened = false

    @VisibleForTesting
    internal val channelOpenCountForTesting: Int
        get() = sessionState.channelOpenCount

    @VisibleForTesting
    internal fun isChannelOpenForTesting(): Boolean = sessionState.isChannelOpen

    @VisibleForTesting
    internal fun isReadAheadZeroedForTesting(): Boolean = sessionState.isReadAheadZeroed

    @VisibleForTesting
    internal val isReadAheadDirectForTesting: Boolean
        get() = sessionState.isReadAheadDirect

    override fun open(dataSpec: DataSpec): Long {
        uri = dataSpec.uri
        transferInitializing(dataSpec)

        val path = dataSpec.uri.path ?: throw FileNotFoundException("Null path in URI")
        return openRange(
            path = path,
            position = dataSpec.position,
            length = dataSpec.length,
            dataSpec = dataSpec,
        )
    }

    @VisibleForTesting
    internal fun openPathForTesting(
        path: String,
        position: Long = 0L,
        length: Long = C.LENGTH_UNSET.toLong(),
    ): Long = openRange(path = path, position = position, length = length, dataSpec = null)

    private fun openRange(
        path: String,
        position: Long,
        length: Long,
        dataSpec: DataSpec?,
    ): Long {
        val originalSize = sessionState.prepareAt(path, position)
        readProbe.onOpen(position)
        bytesRemaining = if (length != C.LENGTH_UNSET.toLong()) {
            length
        } else {
            originalSize - position
        }
        if (dataSpec != null) {
            opened = true
            transferStarted(dataSpec)
        }
        return bytesRemaining
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        if (bytesRemaining == 0L) return C.RESULT_END_OF_INPUT

        val bytesToRead = minOf(bytesRemaining, length.toLong()).toInt()
        val copied = sessionState.read(buffer, offset, bytesToRead)

        if (copied == -1) {
            if (bytesRemaining != C.LENGTH_UNSET.toLong() && bytesRemaining > 0) {
                throw EOFException()
            }
            return C.RESULT_END_OF_INPUT
        }

        if (bytesRemaining != C.LENGTH_UNSET.toLong()) {
            bytesRemaining -= copied
        }
        readProbe.onRead(bytesToRead, copied)
        bytesTransferred(copied)
        return copied
    }

    override fun getUri(): Uri? = uri

    override fun close() {
        uri = null
        sessionState.onTransferClosed()
        if (opened) {
            opened = false
            transferEnded()
        }
        readProbe.dumpIfEnabled()
    }

    fun releaseSession() {
        sessionState.teardown(clearBuffer = true)
    }

    override fun closeAndZeroizeOnLock() {
        sessionState.teardown(clearBuffer = true)
    }

    class Factory : DataSource.Factory {
        private val lock = Any()
        private val createdSources: MutableSet<EncryptedMediaDataSource> =
            Collections.newSetFromMap(WeakHashMap())

        override fun createDataSource(): DataSource {
            return EncryptedMediaDataSource().also { source ->
                synchronized(lock) {
                    createdSources.add(source)
                }
            }
        }

        fun release() {
            val snapshot: List<EncryptedMediaDataSource>
            synchronized(lock) {
                snapshot = createdSources.toList()
                createdSources.clear()
            }
            for (source in snapshot) {
                source.releaseSession()
            }
        }
    }
}

private const val ZERO_CHUNK_BYTES = 4096
private val ZERO_CHUNK = ByteArray(ZERO_CHUNK_BYTES)

private fun zeroizeDirectBuffer(buf: ByteBuffer) {
    buf.clear()
    while (buf.hasRemaining()) {
        buf.put(ZERO_CHUNK, 0, minOf(ZERO_CHUNK.size, buf.remaining()))
    }
    buf.clear()
}

private fun existingEncryptedFile(path: String): File {
    val file = File(path)
    if (!file.exists()) {
        throw FileNotFoundException("Encrypted file not found: $path")
    }
    return file
}

private fun readFromChannelLocked(
    channel: SeekableByteChannel,
    buf: ByteBuffer,
    onFailure: () -> Unit,
): Int {
    buf.clear()
    var succeeded = false
    return try {
        var readCount = channel.read(buf)
        while (readCount == 0) {
            readCount = channel.read(buf)
        }
        succeeded = true
        readCount
    } catch (e: GeneralSecurityException) {
        throw IOException("Encrypted media authentication failed", e)
    } finally {
        if (!succeeded) {
            onFailure()
        }
    }
}

private class VaultReadAheadSession(
    private val owner: VaultLockAwareStream,
) {
    private val ioLock = Any()

    private var cachedPath: String? = null
    private var cachedFileLength: Long = -1L
    private var cachedLastModified: Long = -1L
    private var cachedSessionGen: Long = -1L
    private var cachedOriginalSize: Long = 0L
    private var payloadChannel: SeekableByteChannel? = null
    private var logicalPosition: Long = 0L

    private var readAheadBuffer: ByteBuffer? = null
    private var readAheadStartOffset: Long = -1L
    private var readAheadPos: Int = 0
    private var readAheadLimit: Int = 0

    @Volatile
    var channelOpenCount: Int = 0
        private set

    val isChannelOpen: Boolean
        get() = synchronized(ioLock) { payloadChannel?.isOpen == true }

    val isReadAheadDirect: Boolean
        get() = synchronized(ioLock) { readAheadBuffer?.isDirect == true }

    val isReadAheadZeroed: Boolean
        get() = synchronized(ioLock) {
            val buf = readAheadBuffer ?: return@synchronized true
            for (i in 0 until buf.capacity()) {
                if (buf.get(i) != 0.toByte()) {
                    return@synchronized false
                }
            }
            true
        }

    fun prepareAt(path: String, position: Long): Long {
        val file = existingEncryptedFile(path)
        return synchronized(ioLock) {
            val currentGen = VaultPlaybackSessionRegistry.currentGeneration()
            if (!CryptoManager.isVaultUnlocked) {
                teardownLocked(clearBuffer = true)
                throw IOException("Unable to read encrypted file metadata (Vault locked)")
            }

            val originalSize = ensureChannelLocked(file, path, currentGen)
            if (position > originalSize) {
                throw EOFException("Position out of range: $position > $originalSize")
            }

            positionChannelLocked(position)
            originalSize
        }
    }

    fun read(buffer: ByteArray, offset: Int, maxBytes: Int): Int {
        return synchronized(ioLock) {
            val channel = activeChannelLocked()
            if (readAheadPos >= readAheadLimit && !refillReadAheadLocked(channel)) {
                return@synchronized -1
            }

            val available = readAheadLimit - readAheadPos
            val toCopy = minOf(maxBytes, available)
            val src = readAheadBuffer ?: throw IOException("Encrypted read-ahead buffer unavailable")
            src.position(readAheadPos)
            src.get(buffer, offset, toCopy)
            readAheadPos += toCopy
            logicalPosition += toCopy
            toCopy
        }
    }

    fun onTransferClosed() {
        synchronized(ioLock) {
            val sessionInvalid = !CryptoManager.isVaultUnlocked ||
                cachedSessionGen != VaultPlaybackSessionRegistry.currentGeneration()
            if (sessionInvalid) {
                teardownLocked(clearBuffer = true)
            }
        }
    }

    fun teardown(clearBuffer: Boolean) {
        synchronized(ioLock) {
            teardownLocked(clearBuffer)
        }
    }

    private fun activeChannelLocked(): SeekableByteChannel {
        if (!CryptoManager.isVaultUnlocked ||
            cachedSessionGen != VaultPlaybackSessionRegistry.currentGeneration()
        ) {
            teardownLocked(clearBuffer = true)
            throw IOException("Vault locked during encrypted media read")
        }
        return payloadChannel ?: throw IOException("Encrypted media channel is closed")
    }

    private fun ensureChannelLocked(file: File, path: String, currentGen: Long): Long {
        val fileLen = file.length()
        val fileMod = file.lastModified()
        val existing = payloadChannel
        val canReuse = existing != null &&
            existing.isOpen &&
            cachedPath == path &&
            cachedFileLength == fileLen &&
            cachedLastModified == fileMod &&
            cachedSessionGen == currentGen
        if (canReuse) {
            return cachedOriginalSize
        }

        teardownLocked(clearBuffer = true)

        val meta = CryptoManager.readMetadata(file)
            ?: throw IOException("Unable to read encrypted file metadata (Vault locked?)")
        val channel = CryptoManager.openDecryptedPayloadChannel(file, meta)
            ?: throw IOException("Failed to open decrypted stream")

        payloadChannel = channel
        cachedPath = path
        cachedFileLength = fileLen
        cachedLastModified = fileMod
        cachedSessionGen = currentGen
        cachedOriginalSize = meta.originalSize
        channelOpenCount++
        VaultPlaybackSessionRegistry.registerStream(owner)
        return meta.originalSize
    }

    private fun positionChannelLocked(position: Long) {
        val windowStart = readAheadStartOffset
        val windowEnd = windowStart + readAheadLimit
        if (windowStart >= 0L && position >= windowStart && position < windowEnd) {
            readAheadPos = (position - windowStart).toInt()
            logicalPosition = position
            return
        }

        resetReadAheadLocked(dropBuffer = false)
        payloadChannel?.position(position)
        logicalPosition = position
    }

    private fun refillReadAheadLocked(channel: SeekableByteChannel): Boolean {
        val buf = readAheadBuffer ?: ByteBuffer.allocateDirect(VAULT_DATA_SOURCE_READ_AHEAD_BYTES).also {
            readAheadBuffer = it
        }
        resetReadAheadLocked(dropBuffer = false)

        val startPos = logicalPosition
        val n = readFromChannelLocked(channel, buf) {
            resetReadAheadLocked(dropBuffer = false)
        }

        if (n <= 0) {
            resetReadAheadLocked(dropBuffer = false)
            return false
        }

        readAheadStartOffset = startPos
        readAheadPos = 0
        readAheadLimit = n
        return true
    }

    private fun resetReadAheadLocked(dropBuffer: Boolean) {
        readAheadBuffer?.let(::zeroizeDirectBuffer)
        readAheadStartOffset = -1L
        readAheadPos = 0
        readAheadLimit = 0
        if (dropBuffer) {
            readAheadBuffer = null
        }
    }

    private fun teardownLocked(clearBuffer: Boolean) {
        VaultPlaybackSessionRegistry.unregisterStream(owner)
        try {
            payloadChannel?.close()
        } catch (_: IOException) {
        } finally {
            payloadChannel = null
            cachedPath = null
            cachedFileLength = -1L
            cachedLastModified = -1L
            cachedSessionGen = -1L
            cachedOriginalSize = 0L
            logicalPosition = 0L
            resetReadAheadLocked(dropBuffer = clearBuffer)
        }
    }
}
