package org.fossify.gallery

import org.fossify.gallery.helpers.ShareMetadataCleanup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

@Suppress("MagicNumber")
class ShareMetadataCleanupTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun planPendingCleanupSplitsExpiredAndActiveEntriesByTtl() {
        val ttlMs = 30L * 60L * 1000L
        val nowMs = 1_000_000_000L

        val entries = setOf(
            "content://media/external/images/media/1|${nowMs - ttlMs - 1L}",
            "content://media/external/images/media/2|${nowMs - ttlMs}",
            "content://media/external/images/media/3|${nowMs - 10L * 60L * 1000L}",
            "content://media/external/images/media/4|${nowMs - 25L * 60L * 1000L}",
            "content://media/external/images/media/5"
        )

        val plan = ShareMetadataCleanup.planPendingCleanup(entries, nowMs, ttlMs)

        assertEquals(3, plan.expiredEntries.size)
        assertTrue(plan.expiredEntries.any { it.startsWith("content://media/external/images/media/1|") })
        assertTrue(plan.expiredEntries.any { it.startsWith("content://media/external/images/media/2|") })
        assertTrue(plan.expiredEntries.contains("content://media/external/images/media/5"))

        assertEquals(2, plan.activeEntries.size)
        assertTrue(plan.activeEntries.any { it.startsWith("content://media/external/images/media/3|") })
        assertTrue(plan.activeEntries.any { it.startsWith("content://media/external/images/media/4|") })
        assertEquals(5L * 60L * 1000L, plan.earliestRemainingDelayMs)
    }

    @Test
    fun planPendingCleanupReturnsNullDelayWhenNoActiveEntriesRemain() {
        val ttlMs = 30L * 60L * 1000L
        val nowMs = 1_000_000_000L

        val plan = ShareMetadataCleanup.planPendingCleanup(
            setOf("content://media/external/images/media/10|${nowMs - ttlMs - 5000L}"),
            nowMs,
            ttlMs
        )

        assertEquals(1, plan.expiredEntries.size)
        assertTrue(plan.activeEntries.isEmpty())
        assertNull(plan.earliestRemainingDelayMs)
    }

    @Test
    fun sweepExpiredFilesInDirectoryDeletesOnlyExpiredFilesAndKeepsNoMedia() {
        val shareDir = tempFolder.newFolder("Shared")
        val ttlMs = 30L * 60L * 1000L
        val nowMs = 2_000_000_000L

        val noMedia = File(shareDir, ".nomedia").apply {
            writeBytes(ByteArray(0))
            setLastModified(nowMs - ttlMs * 10L)
        }
        val expiredFile = File(shareDir, "old_copy.jpg").apply {
            writeText("old")
            setLastModified(nowMs - ttlMs - 1000L)
        }
        val freshFile = File(shareDir, "fresh_copy.jpg").apply {
            writeText("fresh")
            setLastModified(nowMs - 5L * 60L * 1000L)
        }

        val deleted = ShareMetadataCleanup.sweepExpiredFilesInDirectory(shareDir, nowMs, ttlMs)

        assertEquals(1, deleted)
        assertTrue(".nomedia must never be deleted", noMedia.exists())
        assertFalse("Expired share copy must be deleted", expiredFile.exists())
        assertTrue("Fresh share copy within TTL must be preserved", freshFile.exists())
    }
}
