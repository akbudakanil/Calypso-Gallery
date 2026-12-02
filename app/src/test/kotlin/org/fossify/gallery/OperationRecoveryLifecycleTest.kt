package org.fossify.gallery

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import org.fossify.gallery.helpers.operations.OperationRecovery
import org.fossify.gallery.helpers.operations.OperationRecovery.PromptEntryAction
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Verifies lifecycle deferral behavior when crash-recovery checks run during `Activity.onResume()`.
 */
class OperationRecoveryLifecycleTest {

    @Before
    fun setUp() {
        OperationRecovery.resetForTests()
    }

    @After
    fun tearDown() {
        OperationRecovery.resetForTests()
    }

    @Test
    fun resolvePromptEntryActionDefersWhenStartedOrCreatedWithoutLocks() {
        assertEquals(
            PromptEntryAction.DEFER_UNTIL_RESUMED,
            OperationRecovery.resolvePromptEntryAction(
                isFinishing = false,
                isDestroyed = false,
                lifecycleState = Lifecycle.State.STARTED,
                isAppLockGateOpen = false,
                isVaultReauthPending = false,
            ),
        )
        assertEquals(
            PromptEntryAction.DEFER_UNTIL_RESUMED,
            OperationRecovery.resolvePromptEntryAction(
                isFinishing = false,
                isDestroyed = false,
                lifecycleState = Lifecycle.State.CREATED,
                isAppLockGateOpen = false,
                isVaultReauthPending = false,
            ),
        )
    }

    @Test
    fun resolvePromptEntryActionProceedsOnlyWhenResumedWithoutLocks() {
        assertEquals(
            PromptEntryAction.PROCEED,
            OperationRecovery.resolvePromptEntryAction(
                isFinishing = false,
                isDestroyed = false,
                lifecycleState = Lifecycle.State.RESUMED,
                isAppLockGateOpen = false,
                isVaultReauthPending = false,
            ),
        )
    }

    @Test
    fun resolvePromptEntryActionSkipsWhenFinishingDestroyedOrLocked() {
        assertEquals(
            PromptEntryAction.SKIP,
            OperationRecovery.resolvePromptEntryAction(
                isFinishing = true,
                isDestroyed = false,
                lifecycleState = Lifecycle.State.RESUMED,
                isAppLockGateOpen = false,
                isVaultReauthPending = false,
            ),
        )
        assertEquals(
            PromptEntryAction.SKIP,
            OperationRecovery.resolvePromptEntryAction(
                isFinishing = false,
                isDestroyed = true,
                lifecycleState = Lifecycle.State.RESUMED,
                isAppLockGateOpen = false,
                isVaultReauthPending = false,
            ),
        )
        assertEquals(
            PromptEntryAction.SKIP,
            OperationRecovery.resolvePromptEntryAction(
                isFinishing = false,
                isDestroyed = false,
                lifecycleState = Lifecycle.State.DESTROYED,
                isAppLockGateOpen = false,
                isVaultReauthPending = false,
            ),
        )
        assertEquals(
            PromptEntryAction.SKIP,
            OperationRecovery.resolvePromptEntryAction(
                isFinishing = false,
                isDestroyed = false,
                lifecycleState = Lifecycle.State.STARTED,
                isAppLockGateOpen = true,
                isVaultReauthPending = false,
            ),
        )
        assertEquals(
            PromptEntryAction.SKIP,
            OperationRecovery.resolvePromptEntryAction(
                isFinishing = false,
                isDestroyed = false,
                lifecycleState = Lifecycle.State.RESUMED,
                isAppLockGateOpen = false,
                isVaultReauthPending = true,
            ),
        )
    }

    @Test
    fun registerOneShotOnResumeObserverFiresOnceAndDeduplicates() {
        val registry = createTestLifecycleRegistry()
        registry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        registry.handleLifecycleEvent(Lifecycle.Event.ON_START)

        var triggerCount = 0
        assertTrue(OperationRecovery.registerOneShotOnResumeObserver(registry) { triggerCount++ })
        assertFalse(OperationRecovery.registerOneShotOnResumeObserver(registry) { triggerCount++ })
        assertEquals(0, triggerCount)

        registry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        assertEquals(1, triggerCount)

        registry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        registry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        assertEquals(1, triggerCount)
    }

    @Test
    fun registerOneShotOnResumeObserverDetachesOnDestroyAndHandlesImmediateStates() {
        val destroyedFlow = createTestLifecycleRegistry()
        destroyedFlow.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        destroyedFlow.handleLifecycleEvent(Lifecycle.Event.ON_START)

        var destroyedFlowCount = 0
        assertTrue(OperationRecovery.registerOneShotOnResumeObserver(destroyedFlow) { destroyedFlowCount++ })
        destroyedFlow.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        destroyedFlow.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        assertEquals(0, destroyedFlowCount)
        assertFalse(OperationRecovery.registerOneShotOnResumeObserver(destroyedFlow) { destroyedFlowCount++ })
        assertEquals(0, destroyedFlowCount)

        val alreadyResumed = createTestLifecycleRegistry()
        alreadyResumed.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        alreadyResumed.handleLifecycleEvent(Lifecycle.Event.ON_START)
        alreadyResumed.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)

        var immediateCount = 0
        assertFalse(OperationRecovery.registerOneShotOnResumeObserver(alreadyResumed) { immediateCount++ })
        assertEquals(1, immediateCount)
    }

    private fun createTestLifecycleRegistry(): LifecycleRegistry {
        lateinit var registry: LifecycleRegistry
        val owner = object : LifecycleOwner {
            override val lifecycle: Lifecycle get() = registry
        }
        registry = LifecycleRegistry.createUnsafe(owner)
        return registry
    }
}
