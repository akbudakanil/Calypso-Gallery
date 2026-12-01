package org.fossify.gallery.helpers.vault

import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.LoadControl
import androidx.media3.exoplayer.analytics.PlayerId
import androidx.media3.exoplayer.upstream.Allocation
import androidx.media3.exoplayer.upstream.Allocator
import org.fossify.gallery.helpers.EXOPLAYER_MAX_BUFFER_MS
import org.fossify.gallery.helpers.EXOPLAYER_MIN_BUFFER_MS
import org.fossify.gallery.helpers.EXOPLAYER_PLAYBACK_BUFFER_MS
import org.fossify.gallery.helpers.EXOPLAYER_REBUFFER_BUFFER_MS
import org.fossify.gallery.helpers.EXOPLAYER_TARGET_BUFFER_BYTES
import org.fossify.gallery.helpers.EXOPLAYER_VAULT_MAX_BUFFER_MS
import org.fossify.gallery.helpers.EXOPLAYER_VAULT_TARGET_BUFFER_BYTES
import java.util.Collections
import java.util.IdentityHashMap

/**
 * [Allocator] wrapper for encrypted vault playback that deterministically zeroes every
 * [Allocation.data] array on [release] and tracks in-flight allocations so [zeroizeAllTracked]
 * can scrub buffered plaintext bytes when playback stops or the vault locks.
 */
@UnstableApi
internal class ZeroizingExoAllocator(
    private val delegate: Allocator,
) : Allocator {

    private val lock = Any()
    private val inFlight: MutableSet<Allocation> =
        Collections.newSetFromMap(IdentityHashMap())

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
        allocation.data.fill(0)
        delegate.release(allocation)
    }

    override fun release(allocationNode: Allocator.AllocationNode) {
        synchronized(lock) {
            var node: Allocator.AllocationNode? = allocationNode
            while (node != null) {
                val allocation = node.allocation
                inFlight.remove(allocation)
                allocation.data.fill(0)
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
        val snapshot: List<Allocation>
        synchronized(lock) {
            snapshot = inFlight.toList()
            inFlight.clear()
        }
        for (allocation in snapshot) {
            allocation.data.fill(0)
        }
        delegate.trim()
    }
}

/**
 * [LoadControl] wrapper that exposes [ZeroizingExoAllocator] for encrypted vault playback and
 * zeroes any remaining tracked allocations on [onStopped] / [onReleased].
 */
@UnstableApi
internal class ZeroizingLoadControl(
    private val delegate: DefaultLoadControl,
) : LoadControl by delegate {

    private val allocatorLock = Any()
    private var lastDelegateAllocator: Allocator? = null
    private var wrappedAllocator: ZeroizingExoAllocator? = null

    override fun onStopped(playerId: PlayerId) {
        delegate.onStopped(playerId)
        zeroizeCurrentAllocator()
    }

    override fun onReleased(playerId: PlayerId) {
        delegate.onReleased(playerId)
        zeroizeCurrentAllocator()
    }

    override fun getAllocator(playerId: PlayerId): Allocator {
        val underlying = delegate.getAllocator(playerId)
        synchronized(allocatorLock) {
            val current = wrappedAllocator
            if (current != null && lastDelegateAllocator === underlying) {
                return current
            }
            val created = ZeroizingExoAllocator(underlying)
            lastDelegateAllocator = underlying
            wrappedAllocator = created
            return created
        }
    }

    private fun zeroizeCurrentAllocator() {
        val current = synchronized(allocatorLock) { wrappedAllocator }
        current?.zeroizeAllTracked()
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
