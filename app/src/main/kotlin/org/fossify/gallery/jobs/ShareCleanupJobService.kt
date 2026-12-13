package org.fossify.gallery.jobs

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.gallery.helpers.ShareMetadataSanitizer
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Persisted [JobService] that removes expired temporary sanitized share copies even if the app
 * process was killed or the device rebooted after sharing.
 */
class ShareCleanupJobService : JobService() {
    private val cancelled = AtomicBoolean(false)

    @Suppress("TooGenericExceptionCaught")
    override fun onStartJob(params: JobParameters): Boolean {
        cancelled.set(false)
        ensureBackgroundThread {
            val nextDelayMs = try {
                ShareMetadataSanitizer.cleanupExpiredCopies(applicationContext)
            } catch (_: Throwable) {
                RETRY_DELAY_MS
            }
            if (!cancelled.get()) {
                if (nextDelayMs != null) {
                    scheduleNext(applicationContext, nextDelayMs)
                }
                jobFinished(params, false)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        cancelled.set(true)
        return true
    }

    companion object {
        const val SHARE_CLEANUP_JOB_ID = 2
        private const val MIN_SCHEDULE_DELAY_MS = 1000L
        private const val DEADLINE_GRACE_MS = 15L * 60L * 1000L
        internal const val RETRY_DELAY_MS = 5L * 60L * 1000L

        fun scheduleNext(context: Context, delayMs: Long) {
            val scheduler = runCatching {
                context.getSystemService(JobScheduler::class.java)
            }.getOrNull() ?: return
            val component = ComponentName(context, ShareCleanupJobService::class.java)
            val safeDelay = delayMs.coerceAtLeast(MIN_SCHEDULE_DELAY_MS)
            val jobInfo = JobInfo.Builder(SHARE_CLEANUP_JOB_ID, component)
                .setMinimumLatency(safeDelay)
                .setOverrideDeadline(safeDelay + DEADLINE_GRACE_MS)
                .setPersisted(true)
                .build()
            try {
                scheduler.schedule(jobInfo)
            } catch (_: Throwable) {
                // JobScheduler is unavailable or rejected in restricted environments.
            }
        }
    }
}
