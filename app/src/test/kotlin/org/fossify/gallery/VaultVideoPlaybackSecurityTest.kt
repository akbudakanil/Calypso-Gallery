package org.fossify.gallery

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Timeline
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.LoadControl
import androidx.media3.exoplayer.analytics.PlayerId
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.SinglePeriodTimeline
import androidx.media3.exoplayer.source.TrackGroupArray
import androidx.media3.exoplayer.upstream.Allocation
import androidx.media3.exoplayer.upstream.Allocator
import androidx.media3.exoplayer.upstream.DefaultAllocator
import androidx.media3.exoplayer.upstream.PlayerIdAwareAllocator
import org.fossify.gallery.helpers.CryptoManager
import org.fossify.gallery.helpers.EXOPLAYER_PLAYBACK_BUFFER_MS
import org.fossify.gallery.helpers.EXOPLAYER_VAULT_MAX_BUFFER_MS
import org.fossify.gallery.helpers.EXOPLAYER_VAULT_TARGET_BUFFER_BYTES
import org.fossify.gallery.helpers.EncryptedMediaDataSource
import org.fossify.gallery.helpers.VAULT_DATA_SOURCE_READ_AHEAD_BYTES
import org.fossify.gallery.helpers.VideoPlaybackUtils
import org.fossify.gallery.helpers.encryptStreamToDirectory
import org.fossify.gallery.helpers.vault.VaultContainer
import org.fossify.gallery.helpers.vault.VaultExoLoadControlFactory
import org.fossify.gallery.helpers.vault.VaultLockAwarePlayer
import org.fossify.gallery.helpers.vault.VaultPlaybackSessionRegistry
import org.fossify.gallery.helpers.vault.VaultRandomAccessChannelReader
import org.fossify.gallery.helpers.vault.ZeroizingExoAllocator
import org.fossify.gallery.helpers.vault.ZeroizingLoadControl
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.nio.file.Files

@OptIn(UnstableApi::class)
class VaultVideoPlaybackSecurityTest {

    private lateinit var tempDir: File

    @Before
    fun setUp() {
        CryptoManager.lockVault()
        tempDir = Files.createTempDirectory("vault_video_sec_test").toFile()
    }

    @After
    fun tearDown() {
        CryptoManager.lockVault()
        tempDir.deleteRecursively()
    }

    private fun installTestSession() {
        val vmk = ByteArray(32) { (it * 5 + 3).toByte() }
        val kek = ByteArray(32) { (it * 9 + 7).toByte() }
        CryptoManager.installSessionForTesting(vmk, kek, keyId = 1)
    }

    private fun createEncryptedVideoBin(name: String, size: Int): Pair<File, ByteArray> {
        val payload = ByteArray(size) { ((it * 31) xor (it ushr 7)).toByte() }
        val bin = CryptoManager.encryptStreamToDirectory(
            context = null,
            inputStream = ByteArrayInputStream(payload),
            targetDir = tempDir,
            originalName = name,
            contentLength = payload.size.toLong(),
        )!!
        return bin to payload
    }

    private fun readFully(source: EncryptedMediaDataSource, length: Int): ByteArray {
        val out = ByteArray(length)
        var offset = 0
        while (offset < length) {
            val read = source.read(out, offset, minOf(1024, length - offset))
            if (read == C.RESULT_END_OF_INPUT) break
            offset += read
        }
        assertEquals(length, offset)
        return out
    }

    private fun locateAppFile(relPath: String): File {
        val candidates = listOf(
            File(relPath),
            File("app/$relPath"),
            File("../app/$relPath"),
        )
        return candidates.first { it.exists() }
    }

    @Test
    fun zeroizingAllocatorWipesSingleNodeAndInFlightAllocations() {
        val delegate = DefaultAllocator(true, 4096)
        val allocator = ZeroizingExoAllocator(delegate)

        val a1 = allocator.allocate()
        a1.data.fill(0x5A)
        allocator.release(a1)
        assertTrue(a1.data.all { it == 0.toByte() })

        val a2 = allocator.allocate()
        val a3 = allocator.allocate()
        a2.data.fill(0x3C)
        a3.data.fill(0x7E)
        val node2 = object : Allocator.AllocationNode {
            override fun getAllocation(): Allocation = a3
            override fun next(): Allocator.AllocationNode? = null
        }
        val node1 = object : Allocator.AllocationNode {
            override fun getAllocation(): Allocation = a2
            override fun next(): Allocator.AllocationNode = node2
        }
        allocator.release(node1)
        assertTrue(a2.data.all { it == 0.toByte() })
        assertTrue(a3.data.all { it == 0.toByte() })

        val a4 = allocator.allocate()
        a4.data.fill(0x1F)
        allocator.zeroizeAllTracked()
        assertTrue(a4.data.all { it == 0.toByte() })
    }

    @Test
    fun encryptedMediaDataSourceReusesChannelAcrossSeeksAndMatchesPlaintext() {
        installTestSession()
        val totalSize = 320 * 1024
        val (bin, payload) = createEncryptedVideoBin("clip.mp4", totalSize)

        val factory = EncryptedMediaDataSource.Factory()
        val source = factory.createDataSource() as EncryptedMediaDataSource

        assertEquals(totalSize.toLong(), source.openPathForTesting(bin.absolutePath, position = 0L))
        val head = readFully(source, 4096)
        assertArrayEquals(payload.copyOfRange(0, 4096), head)
        assertTrue(source.isReadAheadDirectForTesting)
        source.close()
        assertTrue(source.isChannelOpenForTesting())
        assertEquals(1, source.channelOpenCountForTesting)

        // Seek within the already-loaded 64 KiB read-ahead window
        val nearOffset = 12_000
        assertEquals(2048L, source.openPathForTesting(bin.absolutePath, position = nearOffset.toLong(), length = 2048L))
        val nearSlice = readFully(source, 2048)
        assertArrayEquals(payload.copyOfRange(nearOffset, nearOffset + 2048), nearSlice)
        source.close()
        assertEquals(1, source.channelOpenCountForTesting)

        // Seek across a 256 KiB Tink segment boundary (outside read-ahead window)
        val farOffset = 270_000
        val farLen = 8192
        val openedFar = source.openPathForTesting(
            bin.absolutePath,
            position = farOffset.toLong(),
            length = farLen.toLong(),
        )
        assertEquals(farLen.toLong(), openedFar)
        val farSlice = readFully(source, farLen)
        assertArrayEquals(payload.copyOfRange(farOffset, farOffset + farLen), farSlice)
        source.close()
        assertEquals(1, source.channelOpenCountForTesting)

        // Backward seek reuses the same Tink channel without re-unwrapping DEK
        assertEquals(4096L, source.openPathForTesting(bin.absolutePath, position = 1024L, length = 4096L))
        val backSlice = readFully(source, 4096)
        assertArrayEquals(payload.copyOfRange(1024, 5120), backSlice)
        source.close()
        assertEquals(1, source.channelOpenCountForTesting)

        factory.release()
        assertFalse(source.isChannelOpenForTesting())
        assertTrue(source.isReadAheadZeroedForTesting())
    }

    @Test
    fun lockVaultClosesChannelsZeroesReadAheadNotifiesPlayerAndFailsClosed() {
        installTestSession()
        val (bin, _) = createEncryptedVideoBin("secret_video.mp4", 128 * 1024)

        var playerTeardownCalls = 0
        val playerHook = object : VaultLockAwarePlayer {
            override fun onVaultLockedTeardown() {
                playerTeardownCalls++
            }
        }
        VaultPlaybackSessionRegistry.registerPlayer(playerHook)

        val factory = EncryptedMediaDataSource.Factory()
        val source = factory.createDataSource() as EncryptedMediaDataSource
        source.openPathForTesting(bin.absolutePath, position = 0L)
        val buf = ByteArray(1024)
        assertEquals(1024, source.read(buf, 0, buf.size))
        assertTrue(source.isChannelOpenForTesting())

        // Lock vault while stream is active
        CryptoManager.lockVault()

        assertEquals(1, playerTeardownCalls)
        assertFalse(source.isChannelOpenForTesting())
        assertTrue(source.isReadAheadZeroedForTesting())

        try {
            source.read(buf, 0, buf.size)
            fail("Expected IOException on read after vault lock")
        } catch (_: IOException) {
            // Fail-closed expected
        }

        try {
            source.openPathForTesting(bin.absolutePath, position = 0L)
            fail("Expected IOException on open after vault lock")
        } catch (_: IOException) {
            // Fail-closed expected
        }

        VaultPlaybackSessionRegistry.unregisterPlayer(playerHook)
    }

    @Test
    fun tamperedPayloadFailsClosedAndZeroesReadAheadBuffer() {
        installTestSession()
        val (bin, _) = createEncryptedVideoBin("tamper.mp4", 100 * 1024)
        val meta = CryptoManager.readMetadata(bin)!!

        // Flip a byte inside the encrypted payload after the Tink stream header
        RandomAccessFile(bin, "rw").use { raf ->
            val flipPos = meta.payloadOffset + 128L
            raf.seek(flipPos)
            val orig = raf.readByte()
            raf.seek(flipPos)
            raf.writeByte(orig.toInt() xor 0xFF)
        }

        val source = EncryptedMediaDataSource()
        source.openPathForTesting(bin.absolutePath, position = 0L)
        val buf = ByteArray(4096)
        try {
            source.read(buf, 0, buf.size)
            fail("Expected AEAD authentication failure on tampered payload")
        } catch (_: IOException) {
            // Fail-closed expected
        }
        assertTrue(source.isReadAheadZeroedForTesting())
        source.releaseSession()
    }

    @Test
    fun modifiedFileStampInvalidatesCachedChannel() {
        installTestSession()
        val (bin, payload) = createEncryptedVideoBin("stamp.mp4", 64 * 1024)

        val source = EncryptedMediaDataSource()
        source.openPathForTesting(bin.absolutePath, position = 0L)
        val first = readFully(source, 512)
        assertArrayEquals(payload.copyOfRange(0, 512), first)
        source.close()
        assertEquals(1, source.channelOpenCountForTesting)

        // Update file modification timestamp
        assertTrue(bin.setLastModified(bin.lastModified() + 5_000L))
        source.openPathForTesting(bin.absolutePath, position = 0L)
        val second = readFully(source, 512)
        assertArrayEquals(payload.copyOfRange(0, 512), second)
        assertEquals(2, source.channelOpenCountForTesting)
        source.releaseSession()
    }

    @Test
    fun vaultLoadControlFactoryAndSecurityContractsHold() {
        assertEquals(50, EXOPLAYER_PLAYBACK_BUFFER_MS)
        assertEquals(12_000, EXOPLAYER_VAULT_MAX_BUFFER_MS)
        assertEquals(24 * 1024 * 1024, EXOPLAYER_VAULT_TARGET_BUFFER_BYTES)
        assertEquals(64 * 1024, VAULT_DATA_SOURCE_READ_AHEAD_BYTES)

        val vaultControl = VaultExoLoadControlFactory.createLoadControl(isEncrypted = true, fastStart = true)
        val normalControl = VaultExoLoadControlFactory.createLoadControl(isEncrypted = false, fastStart = true)
        assertTrue(vaultControl is ZeroizingLoadControl)
        assertTrue(normalControl is DefaultLoadControl)
        assertTrue(vaultControl.getAllocator(PlayerId.UNSET) is ZeroizingExoAllocator)

        val dataSourceSrc = locateAppFile("src/main/kotlin/org/fossify/gallery/helpers/EncryptedMediaDataSource.kt")
            .readText()
        assertFalse(dataSourceSrc.contains("unwrapFileDek"))
        assertFalse(dataSourceSrc.contains("var dek"))
        assertFalse(dataSourceSrc.contains("val dek"))
        assertTrue(dataSourceSrc.contains("VaultLockAwareStream"))
        assertTrue(dataSourceSrc.contains("ByteBuffer.allocateDirect(VAULT_DATA_SOURCE_READ_AHEAD_BYTES)"))
        assertTrue(dataSourceSrc.contains("zeroizeDirectBuffer"))

        val cryptoManagerSrc = locateAppFile("src/main/kotlin/org/fossify/gallery/helpers/CryptoManager.kt")
            .readText()
        assertTrue(cryptoManagerSrc.contains("VaultPlaybackSessionRegistry.onVaultLocked()"))

        val playerVaultSrc = locateAppFile("src/main/kotlin/org/fossify/gallery/activities/VideoPlayerActivityVault.kt")
            .readText()
        assertTrue(playerVaultSrc.contains("VaultExoLoadControlFactory.createLoadControl"))
        assertTrue(playerVaultSrc.contains("handleVaultLockedTeardown"))

        val fragmentVaultSrc = locateAppFile("src/main/kotlin/org/fossify/gallery/fragments/VideoFragmentVault.kt")
            .readText()
        assertTrue(fragmentVaultSrc.contains("handleVaultLockedTeardown"))
        assertTrue(fragmentVaultSrc.contains("releaseVaultDataSourceFactory"))

        val viewPagerSrc = locateAppFile("src/main/kotlin/org/fossify/gallery/activities/ViewPagerActivity.kt")
            .readText()
        assertTrue(viewPagerSrc.contains("VaultPlaybackSessionRegistry.registerPlayer"))
        assertTrue(viewPagerSrc.contains("VaultExoLoadControlFactory.createLoadControl"))
    }

    @Test
    fun progressTimerPolicyPausesInFullscreenAndSkipsSameSecondUpdates() {
        assertTrue(VideoPlaybackUtils.shouldRunProgressTimer(isPlaying = true, isFullscreen = false))
        assertFalse(VideoPlaybackUtils.shouldRunProgressTimer(isPlaying = true, isFullscreen = true))
        assertFalse(VideoPlaybackUtils.shouldRunProgressTimer(isPlaying = false, isFullscreen = false))
        assertFalse(VideoPlaybackUtils.shouldRunProgressTimer(isPlaying = false, isFullscreen = true))

        assertEquals(1L, VideoPlaybackUtils.displayedSecond(1250L))
        assertFalse(VideoPlaybackUtils.shouldUpdateDisplayedSecond(1250L, 1L))
        assertFalse(VideoPlaybackUtils.shouldUpdateDisplayedSecond(1999L, 1L))
        assertTrue(VideoPlaybackUtils.shouldUpdateDisplayedSecond(2000L, 1L))
        assertEquals(0L, VideoPlaybackUtils.displayedSecond(-500L))
    }

    @Test
    fun vaultRandomAccessChannelReaderSupportsBackwardAndForwardSeeksAndFailsClosedOnLock() {
        installTestSession()
        val (bin, payload) = createEncryptedVideoBin("retriever_seek.mp4", 64 * 1024)
        val reader = VaultRandomAccessChannelReader(bin)
        try {
            assertEquals(payload.size.toLong(), reader.size)

            val buf = ByteArray(1024)
            assertEquals(buf.size, reader.readAt(2000L, buf, 0, buf.size))
            assertArrayEquals(payload.copyOfRange(2000, 2000 + buf.size), buf)
            assertTrue(reader.isChannelOpenForTesting)

            // Backward seek reuses session channel and decrypts exact plaintext
            assertEquals(512, reader.readAt(0L, buf, 0, 512))
            assertArrayEquals(payload.copyOfRange(0, 512), buf.copyOfRange(0, 512))

            // Forward seek beyond prior offset
            assertEquals(256, reader.readAt(8192L, buf, 0, 256))
            assertArrayEquals(payload.copyOfRange(8192, 8192 + 256), buf.copyOfRange(0, 256))

            // Out-of-bounds offset check returns -1 safely
            assertEquals(-1, reader.readAt(0L, buf, buf.size, 1))

            // Lock vault while reader channel is open: fails closed immediately
            CryptoManager.lockVault()
            assertFalse(reader.isChannelOpenForTesting)
            assertEquals(-1, reader.readAt(0L, buf, 0, 16))
        } finally {
            reader.close()
        }
    }

    @Test
    fun timerSuspensionAndVaultLockAnimatorContractsHold() {
        val lockActivitySrc = locateAppFile("src/main/kotlin/org/fossify/gallery/activities/VaultLockActivity.kt")
            .readText()
        assertTrue(lockActivitySrc.contains("haloPulseAnimator?.pause()"))
        assertTrue(lockActivitySrc.contains("haloPulseAnimator?.resume()"))

        val videoPlayerFile = locateAppFile("src/main/kotlin/org/fossify/gallery/activities/VideoPlayerActivity.kt")
        val videoPlayerLines = videoPlayerFile.readLines()
        assertTrue(
            "VideoPlayerActivity.kt exceeded 1,000 lines (${videoPlayerLines.size})",
            videoPlayerLines.size <= 1000,
        )
        assertTrue(videoPlayerLines.joinToString("\n").contains("startProgressTimer()"))
        assertTrue(videoPlayerLines.joinToString("\n").contains("stopProgressTimer()"))

        val videoFragmentSrc = locateAppFile("src/main/kotlin/org/fossify/gallery/fragments/VideoFragment.kt")
            .readText()
        assertTrue(videoFragmentSrc.contains("VideoPlaybackUtils.shouldRunProgressTimer(mIsPlaying, mIsFullscreen)"))
        assertTrue(videoFragmentSrc.contains("stopTimer()"))

        val mediaDimensionsSrc = locateAppFile("src/main/kotlin/org/fossify/gallery/helpers/MediaDimensions.kt")
            .readText()
        assertTrue(mediaDimensionsSrc.contains("VaultRandomAccessChannelReader(file)"))
    }

    @Test
    fun zeroizingLoadControlDelegatesEveryMedia3LifecycleMethodWithoutThrowing() {
        val control = VaultExoLoadControlFactory.createLoadControl(isEncrypted = true, fastStart = true)
        assertTrue(control is ZeroizingLoadControl)
        val playerId = PlayerId("vault-test-player")

        // Calls that ExoPlayer.Builder.build() and playback preparation invoke immediately
        control.getBackBufferDurationUs(playerId)
        control.retainBackBufferFromKeyframe(playerId)
        control.onPrepared(playerId)

        val allocator = control.getAllocator(playerId)
        assertTrue(allocator is ZeroizingExoAllocator)
        assertTrue(allocator is PlayerIdAwareAllocator)
        (allocator as PlayerIdAwareAllocator).setPlayerId(playerId)

        val stoppedAlloc = allocator.allocate()
        stoppedAlloc.data.fill(0x5A)

        val timeline: Timeline = SinglePeriodTimeline(
            10_000_000L,
            true,
            false,
            false,
            null,
            MediaItem.Builder().setMediaId("vault-test").build(),
        )
        val periodId = MediaSource.MediaPeriodId(timeline.getUidOfPeriod(0))
        val params = LoadControl.Parameters(
            playerId,
            timeline,
            periodId,
            0L,
            0L,
            1.0f,
            true,
            false,
            C.TIME_UNSET,
            C.TIME_UNSET,
        )
        control.onTracksSelected(params, TrackGroupArray.EMPTY, emptyArray())
        assertTrue(control.shouldContinueLoading(params))
        assertFalse(control.shouldStartPlayback(params))
        val readyParams = LoadControl.Parameters(
            playerId,
            timeline,
            periodId,
            0L,
            100_000L,
            1.0f,
            true,
            false,
            C.TIME_UNSET,
            C.TIME_UNSET,
        )
        assertTrue(control.shouldStartPlayback(readyParams))
        control.shouldContinuePreloading(playerId, timeline, periodId, 0L)

        // Stopping zeroes tracked in-flight allocations and keeps the player wrapper reusable
        control.onStopped(playerId)
        assertTrue(stoppedAlloc.data.all { it == 0.toByte() })

        control.onPrepared(playerId)
        val reusedAllocator = control.getAllocator(playerId)
        assertTrue(reusedAllocator === allocator)

        val releasedAlloc = reusedAllocator.allocate()
        releasedAlloc.data.fill(0x3C)
        control.onReleased(playerId)
        assertTrue(releasedAlloc.data.all { it == 0.toByte() })
    }
}
