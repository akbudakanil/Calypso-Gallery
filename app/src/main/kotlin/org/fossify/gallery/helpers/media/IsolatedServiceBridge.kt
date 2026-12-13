package org.fossify.gallery.helpers.media

import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Build
import android.os.DeadObjectException
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.RemoteException
import android.util.Log
import java.util.concurrent.Callable
import java.util.concurrent.CountDownLatch
import java.util.concurrent.ExecutionException
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.FutureTask
import java.util.concurrent.PriorityBlockingQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

private const val TAG = "IsolatedMediaDecoder"
private const val CONNECT_TIMEOUT_MS = 5_000L
private const val REQUEST_TIMEOUT_MS = 20_000L
private const val GIF_REQUEST_TIMEOUT_MS = 12_000L
private const val BACKGROUND_UNBIND_DELAY_MS = 15_000L
private const val DECODE_POOL_THREADS = 4
private const val IMMEDIATE_DECODE_POOL_THREADS = 2
private const val MAINTENANCE_POOL_THREADS = 2
private const val GIF_POOL_THREADS = 2
private const val QUEUE_INITIAL_CAPACITY = 16

internal enum class IsolatedDecoderChannel {
    PUBLIC,
    VAULT,
}

// StaticFieldLeak: the singleton channels only ever retain
// applicationContext (see ChannelConnection.scheduleUnbind), never an Activity.
@SuppressLint("StaticFieldLeak")
internal object IsolatedServiceBridge {
    const val PRIORITY_IMMEDIATE = 0
    const val PRIORITY_NORMAL = 1
    const val PRIORITY_LOW = 2

    private val taskSeq = AtomicLong(0L)
    private val priorityComparator = Comparator<Runnable> { a, b ->
        val pa = (a as? PrioritizedCallableTask<*>)?.priority ?: PRIORITY_NORMAL
        val pb = (b as? PrioritizedCallableTask<*>)?.priority ?: PRIORITY_NORMAL
        val byPrio = pa.compareTo(pb)
        if (byPrio != 0) {
            byPrio
        } else {
            val sa = (a as? PrioritizedCallableTask<*>)?.seq ?: 0L
            val sb = (b as? PrioritizedCallableTask<*>)?.seq ?: 0L
            sa.compareTo(sb)
        }
    }

    private val bindExecutor: ExecutorService = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "calypso-iso-bind").apply { isDaemon = true }
    }
    private val decodeExecutor: ExecutorService = ThreadPoolExecutor(
        DECODE_POOL_THREADS,
        DECODE_POOL_THREADS,
        0L,
        TimeUnit.MILLISECONDS,
        PriorityBlockingQueue(QUEUE_INITIAL_CAPACITY, priorityComparator),
        { runnable -> Thread(runnable, "calypso-iso-decode").apply { isDaemon = true } },
    )
    private val immediateDecodeExecutor: ExecutorService = ThreadPoolExecutor(
        IMMEDIATE_DECODE_POOL_THREADS,
        IMMEDIATE_DECODE_POOL_THREADS,
        0L,
        TimeUnit.MILLISECONDS,
        PriorityBlockingQueue(QUEUE_INITIAL_CAPACITY, priorityComparator),
        { runnable -> Thread(runnable, "calypso-iso-imm").apply { isDaemon = true } },
    )
    private val maintenanceExecutor: ExecutorService = Executors.newFixedThreadPool(MAINTENANCE_POOL_THREADS) { r ->
        Thread(r, "calypso-iso-maint").apply { isDaemon = true }
    }
    private val gifExecutor: ExecutorService = Executors.newFixedThreadPool(GIF_POOL_THREADS) { runnable ->
        Thread(runnable, "calypso-iso-gif").apply { isDaemon = true }
    }
    private val mainHandler = runCatching { Handler(Looper.getMainLooper()) }.getOrNull()

    private val publicChannel = ChannelConnection(IsolatedMediaDecoderService::class.java)
    private val vaultChannel = ChannelConnection(VaultIsolatedMediaDecoderService::class.java)

    private class PrioritizedCallableTask<T>(
        val priority: Int,
        val seq: Long,
        callable: Callable<T>,
    ) : FutureTask<T>(callable)

    private fun channelFor(channel: IsolatedDecoderChannel): ChannelConnection {
        return if (channel == IsolatedDecoderChannel.VAULT) vaultChannel else publicChannel
    }

    /**
     * Monotonic generation of the current decoder connection. A GIF session belongs to the
     * generation it was opened in: when the isolated process is unbound (or restarted) all of its
     * sessions die with it, so a previously opened drawable must be reopened instead of restarted.
     */
    internal fun connectionEpoch(channel: IsolatedDecoderChannel): Long = channelFor(channel).connectionEpoch()

    fun cancelPendingUnbind() {
        publicChannel.cancelPendingUnbind()
        vaultChannel.cancelPendingUnbind()
    }

    fun scheduleUnbind(context: Context) {
        publicChannel.scheduleUnbind(context)
        vaultChannel.scheduleUnbind(context)
    }

    fun unbindVaultImmediately(context: Context?) {
        val appCtx = context?.applicationContext ?: return
        vaultChannel.cancelPendingUnbind()
        vaultChannel.resetConnection(appCtx)
    }

    fun runFireAndForget(
        context: Context,
        channel: IsolatedDecoderChannel = IsolatedDecoderChannel.PUBLIC,
        block: (IIsolatedMediaDecoder) -> Unit,
    ) {
        val conn = channelFor(channel)
        maintenanceExecutor.execute {
            val decoder = conn.ensureConnected(context) ?: return@execute
            runCatching { block(decoder) }
        }
    }

    fun <T> runWatchdogCall(
        context: Context,
        quarantineKey: String,
        quarantine: IsolatedFailureQuarantine,
        channel: IsolatedDecoderChannel = IsolatedDecoderChannel.PUBLIC,
        priority: Int = PRIORITY_NORMAL,
        cancelFlag: AtomicBoolean? = null,
        block: (IIsolatedMediaDecoder) -> T?,
    ): T? {
        if (cancelFlag?.get() == true) return null
        val targetExecutor = if (priority == PRIORITY_IMMEDIATE) immediateDecodeExecutor else decodeExecutor
        return channelFor(channel).runWatchdogOnExecutor(
            executor = targetExecutor,
            timeoutMs = REQUEST_TIMEOUT_MS,
            context = context,
            quarantineKey = quarantineKey,
            quarantine = quarantine,
            priority = priority,
            cancelFlag = cancelFlag,
            block = block,
        )
    }

    fun <T> runGifWatchdogCall(
        context: Context,
        quarantineKey: String,
        quarantine: IsolatedFailureQuarantine,
        channel: IsolatedDecoderChannel = IsolatedDecoderChannel.PUBLIC,
        block: (IIsolatedMediaDecoder) -> T?,
    ): T? {
        return channelFor(channel).runWatchdogOnExecutor(
            executor = gifExecutor,
            timeoutMs = GIF_REQUEST_TIMEOUT_MS,
            context = context,
            quarantineKey = quarantineKey,
            quarantine = quarantine,
            priority = PRIORITY_IMMEDIATE,
            cancelFlag = null,
            block = block,
        )
    }

    private class ChannelConnection(
        private val serviceClass: Class<out IsolatedMediaDecoderService>,
    ) {
        private val lock = Any()
        private val connectionGen = AtomicLong(0L)

        @Volatile
        private var scheduledContext: Context? = null

        @Volatile
        private var service: IIsolatedMediaDecoder? = null

        @Volatile
        private var isBound = false

        private var activeConnection: ServiceConnection? = null
        private var connectLatch: CountDownLatch? = null
        private val pendingUnbind = Runnable {
            scheduledContext?.let { resetConnection(it) }
        }

        fun connectionEpoch(): Long = connectionGen.get()

        fun cancelPendingUnbind() {
            mainHandler?.removeCallbacks(pendingUnbind)
        }

        fun scheduleUnbind(context: Context) {
            scheduledContext = context.applicationContext
            mainHandler?.removeCallbacks(pendingUnbind)
            mainHandler?.postDelayed(pendingUnbind, BACKGROUND_UNBIND_DELAY_MS)
        }

        @Suppress("LongParameterList")
        fun <T> runWatchdogOnExecutor(
            executor: ExecutorService,
            timeoutMs: Long,
            context: Context,
            quarantineKey: String,
            quarantine: IsolatedFailureQuarantine,
            priority: Int,
            cancelFlag: AtomicBoolean?,
            block: (IIsolatedMediaDecoder) -> T?,
            allowRetry: Boolean = true,
        ): T? {
            if (cancelFlag?.get() == true) return null
            val genBefore = connectionGen.get()
            val decoder = ensureConnected(context) ?: run {
                Log.e(TAG, "ensureConnected returned null (bind/connect failed)")
                return null
            }
            if (cancelFlag?.get() == true) return null
            val started = AtomicBoolean(false)
            val task = PrioritizedCallableTask(priority, taskSeq.getAndIncrement()) {
                if (cancelFlag?.get() == true) {
                    null
                } else {
                    started.set(true)
                    block(decoder)
                }
            }
            executor.execute(task)
            var outcome: T? = null
            var shouldRetry = false
            try {
                outcome = task.get(timeoutMs, TimeUnit.MILLISECONDS)
            } catch (_: TimeoutException) {
                Log.e(TAG, "Watchdog timeout after ${timeoutMs}ms started=${started.get()}")
                task.cancel(true)
                if (started.get()) {
                    if (quarantineKey.isNotEmpty()) quarantine.recordFailure(quarantineKey)
                    resetConnection(context)
                }
            } catch (err: ExecutionException) {
                shouldRetry = handleWatchdogExecutionError(
                    err = err,
                    genBefore = genBefore,
                    context = context,
                    quarantineKey = quarantineKey,
                    quarantine = quarantine,
                    allowRetry = allowRetry,
                )
            } catch (_: InterruptedException) {
                task.cancel(true)
                Thread.currentThread().interrupt()
            }
            if (shouldRetry && cancelFlag?.get() != true) {
                return runWatchdogOnExecutor(
                    executor = executor,
                    timeoutMs = timeoutMs,
                    context = context,
                    quarantineKey = quarantineKey,
                    quarantine = quarantine,
                    priority = priority,
                    cancelFlag = cancelFlag,
                    block = block,
                    allowRetry = false,
                )
            }
            return outcome
        }

        private fun handleWatchdogExecutionError(
            err: ExecutionException,
            genBefore: Long,
            context: Context,
            quarantineKey: String,
            quarantine: IsolatedFailureQuarantine,
            allowRetry: Boolean,
        ): Boolean {
            val cause = err.cause
            Log.e(TAG, "Watchdog execution error cause=${cause?.javaClass?.simpleName}")
            if (cause !is DeadObjectException && cause !is RemoteException) {
                return false
            }
            val genChanged = connectionGen.get() != genBefore
            if (!genChanged) {
                if (quarantineKey.isNotEmpty()) quarantine.recordFailure(quarantineKey)
                resetConnection(context)
            }
            return allowRetry && (genChanged || quarantineKey.isEmpty())
        }

        fun ensureConnected(context: Context): IIsolatedMediaDecoder? {
            val alive = service?.takeIf { it.asBinder().isBinderAlive }
            if (alive != null) return alive
            val appCtx = context.applicationContext
            val latch = bindIfNeeded(appCtx)
            val connected = latch != null && runCatching { latch.await(CONNECT_TIMEOUT_MS, TimeUnit.MILLISECONDS) }
                .getOrDefault(false)
            var result = service?.takeIf { it.asBinder().isBinderAlive }
            if (result == null && latch != null && !connected) {
                // A timed-out bind leaves isBound=true with a spent latch:
                // every later call would await the same dead latch forever
                // and the whole isolated channel stays wedged (all thumbnails
                // black) until process restart. Reset and bind once more.
                Log.e(TAG, "Isolated bind timed out; resetting connection for fresh bind")
                resetConnection(appCtx)
                bindIfNeeded(appCtx)?.let { retryLatch ->
                    runCatching { retryLatch.await(CONNECT_TIMEOUT_MS, TimeUnit.MILLISECONDS) }
                    result = service?.takeIf { it.asBinder().isBinderAlive }
                }
            }
            return result
        }

        private fun bindIfNeeded(appCtx: Context): CountDownLatch? {
            synchronized(lock) {
                if (isBound) return connectLatch
                val newLatch = CountDownLatch(1)
                val conn = object : ServiceConnection {
                    override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
                        service = IIsolatedMediaDecoder.Stub.asInterface(binder)
                        connectLatch?.countDown()
                    }

                    override fun onServiceDisconnected(name: ComponentName?) {
                        service = null
                    }

                    override fun onBindingDied(name: ComponentName?) {
                        service = null
                        isBound = false
                        connectionGen.incrementAndGet()
                        connectLatch?.countDown()
                    }
                }
                connectLatch = newLatch
                activeConnection = conn
                val bound = runCatching {
                    val intent = Intent(appCtx, serviceClass)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        appCtx.bindService(intent, Context.BIND_AUTO_CREATE, bindExecutor, conn)
                    } else {
                        appCtx.bindService(intent, conn, Context.BIND_AUTO_CREATE)
                    }
                }.getOrDefault(false)
                if (!bound) {
                    activeConnection = null
                    connectLatch = null
                    return null
                }
                isBound = true
                return newLatch
            }
        }

        fun resetConnection(context: Context) {
            val conn: ServiceConnection?
            synchronized(lock) {
                service = null
                isBound = false
                connectionGen.incrementAndGet()
                connectLatch?.countDown()
                connectLatch = null
                conn = activeConnection
                activeConnection = null
            }
            if (conn != null) {
                runCatching { context.applicationContext.unbindService(conn) }
            }
        }
    }
}
