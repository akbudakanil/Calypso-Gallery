package org.fossify.gallery.helpers.vault

import android.annotation.SuppressLint
import androidx.media3.common.Timeline
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.LoadControl
import androidx.media3.exoplayer.analytics.PlayerId
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.TrackGroupArray
import androidx.media3.exoplayer.trackselection.ExoTrackSelection
import androidx.media3.exoplayer.upstream.Allocation
import androidx.media3.exoplayer.upstream.Allocator
import androidx.media3.exoplayer.upstream.PlayerIdAwareAllocator
import org.fossify.gallery.helpers.EXOPLAYER_MAX_BUFFER_MS
import org.fossify.gallery.helpers.EXOPLAYER_MIN_BUFFER_MS
import org.fossify.gallery.helpers.EXOPLAYER_PLAYBACK_BUFFER_MS
import org.fossify.gallery.helpers.EXOPLAYER_REBUFFER_BUFFER_MS
import org.fossify.gallery.helpers.EXOPLAYER_TARGET_BUFFER_BYTES
import org.fossify.gallery.helpers.EXOPLAYER_VAULT_MAX_BUFFER_MS
import org.fossify.gallery.helpers.EXOPLAYER_VAULT_TARGET_BUFFER_BYTES
import java.util.Collections
import java.util.IdentityHashMap

@UnstableApi
private fun zeroAllocationSlice(allocation: Allocation, segmentSize: Int) {
    val start = allocation.offset.coerceIn(0, allocation.data.size)
    val len = segmentSize.coerceAtLeast(0)
    val end = minOf(allocation.data.size.toLong(), start.toLong() + len.toLong()).toInt()
    if (start < end) {
        allocation.data.fill(0, start, end)
    }
}

/**
 * [PlayerIdAwareAllocator] wrapper for encrypted vault playback that deterministically zeroes
 * every [Allocation.data] slice on [release] and tracks in-flight allocations so
 * [zeroizeAllTracked] can scrub buffered plaintext bytes when playback stops or the vault locks.
 */
@UnstableApi
// RestrictedApi: PlayerIdAwareAllocator is Media3 library-group restricted, but
// implementing it is the only public-free way to key per-player allocators;
// the pinned Media3 version keeps the interface stable for this wrapper.
@SuppressLint("RestrictedApi")
internal class ZeroizingExoAllocator(
    private val delegate: Allocator,
) : PlayerIdAwareAllocator {

    private val lock = Any()
    private val inFlight: MutableSet<Allocation> =
        Collections.newSetFromMap(IdentityHashMap())

    override fun setPlayerId(playerId: PlayerId) {
        (delegate as? PlayerIdAwareAllocator)?.setPlayerId(playerId)
    }

    override fun allocate(): Allocation {
        val allocation = delegate.allocate()
        synchronized(lock) {
            inFlight.add(allocation)
        }
        return allocation
    }

    override fun release(allocation: Allocation) {
        synchronized(lock) {
            inFlight.remove(allocation)
        }
        zeroAllocationSlice(allocation, delegate.individualAllocationLength)
        delegate.release(allocation)
    }

    override fun release(allocationNode: Allocator.AllocationNode) {
        val segmentSize = delegate.individualAllocationLength
        synchronized(lock) {
            var node: Allocator.AllocationNode? = allocationNode
            while (node != null) {
                val allocation = node.allocation
                inFlight.remove(allocation)
                zeroAllocationSlice(allocation, segmentSize)
                node = node.next()
            }
        }
        delegate.release(allocationNode)
    }

    override fun trim() {
        delegate.trim()
    }

    override fun getTotalBytesAllocated(): Int = delegate.totalBytesAllocated

    override fun getIndividualAllocationLength(): Int = delegate.individualAllocationLength

    fun zeroizeAllTracked() {
        val segmentSize = delegate.individualAllocationLength
        val snapshot: List<Allocation>
        synchronized(lock) {
            snapshot = inFlight.toList()
            inFlight.clear()
        }
        for (allocation in snapshot) {
            zeroAllocationSlice(allocation, segmentSize)
        }
        delegate.trim()
    }
}

/**
 * [LoadControl] wrapper that explicitly forwards every Media3 [DefaultLoadControl] lifecycle hook
 * (avoiding Kotlin interface delegation skipping Java `default` methods) while exposing
 * [ZeroizingExoAllocator] per [PlayerId] and zeroing tracked buffers on [onStopped] / [onReleased].
 */
@UnstableApi
internal class ZeroizingLoadControl(
    private val delegate: DefaultLoadControl,
) : LoadControl {

    private val allocatorLock = Any()
    private val allocatorsByPlayer = HashMap<PlayerId, ZeroizingExoAllocator>()

    override fun onPrepared(playerId: PlayerId) {
        delegate.onPrepared(playerId)
    }

    override fun onTracksSelected(
        parameters: LoadControl.Parameters,
        trackGroups: TrackGroupArray,
        trackSelections: Array<ExoTrackSelection?>,
    ) {
        delegate.onTracksSelected(parameters, trackGroups, trackSelections)
    }

    override fun onStopped(playerId: PlayerId) {
        delegate.onStopped(playerId)
        synchronized(allocatorLock) { allocatorsByPlayer[playerId] }?.zeroizeAllTracked()
    }

    override fun onReleased(playerId: PlayerId) {
        delegate.onReleased(playerId)
        synchronized(allocatorLock) { allocatorsByPlayer.remove(playerId) }?.zeroizeAllTracked()
    }

    override fun getAllocator(playerId: PlayerId): Allocator {
        val underlying = delegate.getAllocator(playerId)
        synchronized(allocatorLock) {
            return allocatorsByPlayer.getOrPut(playerId) { ZeroizingExoAllocator(underlying) }
        }
    }

    override fun getBackBufferDurationUs(playerId: PlayerId): Long {
        return delegate.getBackBufferDurationUs(playerId)
    }

    override fun retainBackBufferFromKeyframe(playerId: PlayerId): Boolean {
        return delegate.retainBackBufferFromKeyframe(playerId)
    }

    override fun shouldContinueLoading(parameters: LoadControl.Parameters): Boolean {
        return delegate.shouldContinueLoading(parameters)
    }

    override fun shouldStartPlayback(parameters: LoadControl.Parameters): Boolean {
        return delegate.shouldStartPlayback(parameters)
    }

    override fun shouldContinuePreloading(
        playerId: PlayerId,
        timeline: Timeline,
        mediaPeriodId: MediaSource.MediaPeriodId,
        bufferedDurationUs: Long,
    ): Boolean {
        return delegate.shouldContinuePreloading(playerId, timeline, mediaPeriodId, bufferedDurationUs)
    }
}

/**
 * Builds byte-capped [LoadControl] instances for normal and encrypted vault video playback.
 */
@UnstableApi
internal object VaultExoLoadControlFactory {
    fun createLoadControl(isEncrypted: Boolean, fastStart: Boolean = true): LoadControl {
        val maxBufferMs = if (isEncrypted) EXOPLAYER_VAULT_MAX_BUFFER_MS else EXOPLAYER_MAX_BUFFER_MS
        val targetBufferBytes = if (isEncrypted) {
            EXOPLAYER_VAULT_TARGET_BUFFER_BYTES
        } else {
            EXOPLAYER_TARGET_BUFFER_BYTES
        }
        val playbackMs = if (fastStart) EXOPLAYER_PLAYBACK_BUFFER_MS else EXOPLAYER_MIN_BUFFER_MS
        val rebufferMs = if (fastStart) EXOPLAYER_REBUFFER_BUFFER_MS else EXOPLAYER_MIN_BUFFER_MS

        val control = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                EXOPLAYER_MIN_BUFFER_MS,
                maxBufferMs,
                playbackMs,
                rebufferMs,
            )
            .setTargetBufferBytes(targetBufferBytes)
            .setPrioritizeTimeOverSizeThresholds(false)
            .build()

        return if (isEncrypted) ZeroizingLoadControl(control) else control
    }
}
