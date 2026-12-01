package org.fossify.gallery.helpers.vault

import org.fossify.gallery.helpers.CryptoManager
import org.fossify.gallery.helpers.openDecryptedPayloadChannel
import java.io.Closeable
import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.channels.SeekableByteChannel
import java.security.GeneralSecurityException

/**
 * Random-access fail-closed reader for an encrypted vault payload used by
 * [org.fossify.gallery.helpers.EncryptedVideoDataSource].
 *
 * Unlike linear [java.io.InputStream] wrappers, this reuses a single authenticated
 * [SeekableByteChannel] across forward and backward seeks, checks vault lock generation on every
 * read, and closes immediately when [VaultPlaybackSessionRegistry.onVaultLocked] fires.
 */
internal class VaultRandomAccessChannelReader(private val file: File) : VaultLockAwareStream, Closeable {
    private val lock = Any()
    private var channel: SeekableByteChannel? = null
    private var channelSessionGeneration: Long = 0L
    private var closed: Boolean = false

    val size: Long = if (CryptoManager.isVaultUnlocked) {
        runCatching { CryptoManager.readMetadata(file)?.originalSize ?: 0L }.getOrDefault(0L)
    } else {
        0L
    }

    internal val isChannelOpenForTesting: Boolean
        get() = synchronized(lock) { channel != null }

    fun readAt(position: Long, buffer: ByteArray, offset: Int, size: Int): Int {
        if (size <= 0) {
            return 0
        }
        val invalidRange = position < 0L || offset < 0 || offset > buffer.size - size
        if (invalidRange) {
            return -1
        }
        synchronized(lock) {
            val activeChannel = ensureChannelLocked() ?: return -1
            return try {
                activeChannel.position(position)
                activeChannel.read(ByteBuffer.wrap(buffer, offset, size))
            } catch (_: IOException) {
                closeChannelLocked()
                -1
            } catch (_: GeneralSecurityException) {
                closeChannelLocked()
                -1
            }
        }
    }

    override fun closeAndZeroizeOnLock() {
        synchronized(lock) {
            closed = true
            closeChannelLocked()
        }
    }

    override fun close() {
        synchronized(lock) {
            closed = true
            closeChannelLocked()
        }
        VaultPlaybackSessionRegistry.unregisterStream(this)
    }

    private fun ensureChannelLocked(): SeekableByteChannel? {
        if (closed || !CryptoManager.isVaultUnlocked) {
            closeChannelLocked()
            return null
        }
        val currentGen = VaultPlaybackSessionRegistry.currentGeneration()
        val existing = channel
        if (existing != null) {
            if (channelSessionGeneration == currentGen) {
                return existing
            }
            closeChannelLocked()
            return null
        }
        return reopenChannelLocked(currentGen)
    }

    private fun reopenChannelLocked(currentGen: Long): SeekableByteChannel? {
        val opened = CryptoManager.openDecryptedPayloadChannel(file) ?: return null
        val invalidatedWhileOpening = closed ||
            !CryptoManager.isVaultUnlocked ||
            VaultPlaybackSessionRegistry.currentGeneration() != currentGen
        if (invalidatedWhileOpening) {
            runCatching { opened.close() }
            return null
        }
        channel = opened
        channelSessionGeneration = currentGen
        VaultPlaybackSessionRegistry.registerStream(this)
        return opened
    }

    private fun closeChannelLocked() {
        val ch = channel
        channel = null
        channelSessionGeneration = 0L
        if (ch != null) {
            runCatching { ch.close() }
        }
    }
}
