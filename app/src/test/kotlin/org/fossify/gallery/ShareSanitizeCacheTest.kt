package org.fossify.gallery

import org.fossify.gallery.helpers.SHARE_METADATA_MODE_ALL
import org.fossify.gallery.helpers.SHARE_METADATA_MODE_LOCATION
import org.fossify.gallery.helpers.ShareSanitizeCache
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ShareSanitizeCacheTest {

    @Before
    fun setUp() {
        ShareSanitizeCache.clear()
    }

    @After
    fun tearDown() {
        ShareSanitizeCache.clear()
    }

    @Test
    fun reuseWindowEnforcesTenMinuteMaxAgeAndRejectsNegativeAge() {
        val created = 1_000_000L
        val maxAge = ShareSanitizeCache.MAX_REUSE_AGE_MS
        assertEquals(10 * 60 * 1000L, maxAge)

        assertTrue(ShareSanitizeCache.isReusable(created, created))
        assertTrue(ShareSanitizeCache.isReusable(created, created + maxAge))
        assertFalse(ShareSanitizeCache.isReusable(created, created + maxAge + 1L))
        assertFalse(ShareSanitizeCache.isReusable(created, created - 1L))
    }

    @Test
    fun getFreshExpiresStaleEntriesAndIsolatesKeyFields() {
        val now = 5_000_000L
        val keyLocation = ShareSanitizeCache.Key("/DCIM/clip.mp4", 1024L, 100L, SHARE_METADATA_MODE_LOCATION)
        val keyAll = keyLocation.copy(mode = SHARE_METADATA_MODE_ALL)
        val keyEditedSize = keyLocation.copy(size = 2048L)
        val keyEditedTime = keyLocation.copy(lastModified = 200L)

        ShareSanitizeCache.put(keyLocation, "content://media/external/video/media/10", createdAtMs = now)

        assertEquals(
            "content://media/external/video/media/10",
            ShareSanitizeCache.getFresh(keyLocation, nowMs = now + ShareSanitizeCache.MAX_REUSE_AGE_MS)
        )
        assertNull(ShareSanitizeCache.getFresh(keyAll, nowMs = now))
        assertNull(ShareSanitizeCache.getFresh(keyEditedSize, nowMs = now))
        assertNull(ShareSanitizeCache.getFresh(keyEditedTime, nowMs = now))
        assertNull(
            ShareSanitizeCache.getFresh(
                keyLocation,
                nowMs = now + ShareSanitizeCache.MAX_REUSE_AGE_MS + 1L
            )
        )
    }

    @Test
    fun removeUriRemovesAllEntriesPointingToThatUri() {
        val now = 1_000L
        val k1 = ShareSanitizeCache.Key("/DCIM/a.mp4", 100L, 1L, SHARE_METADATA_MODE_LOCATION)
        val k2 = ShareSanitizeCache.Key("/DCIM/b.mp4", 200L, 2L, SHARE_METADATA_MODE_ALL)
        ShareSanitizeCache.put(k1, "content://media/external/video/media/42", now)
        ShareSanitizeCache.put(k2, "content://media/external/video/media/99", now)

        ShareSanitizeCache.removeUri("content://media/external/video/media/42")

        assertNull(ShareSanitizeCache.getFresh(k1, now))
        assertEquals("content://media/external/video/media/99", ShareSanitizeCache.getFresh(k2, now))
    }

    @Test
    fun lruEvictsOldestBeyondMaxEntries() {
        val now = 10_000L
        val total = ShareSanitizeCache.MAX_ENTRIES + 2
        for (i in 0 until total) {
            val key = ShareSanitizeCache.Key("/DCIM/f$i.jpg", 10L + i, 5L, SHARE_METADATA_MODE_LOCATION)
            ShareSanitizeCache.put(key, "content://media/external/images/media/$i", now)
        }

        val oldest = ShareSanitizeCache.Key("/DCIM/f0.jpg", 10L, 5L, SHARE_METADATA_MODE_LOCATION)
        val second = ShareSanitizeCache.Key("/DCIM/f1.jpg", 11L, 5L, SHARE_METADATA_MODE_LOCATION)
        val newest = ShareSanitizeCache.Key(
            "/DCIM/f${total - 1}.jpg",
            10L + total - 1,
            5L,
            SHARE_METADATA_MODE_LOCATION
        )

        assertNull(ShareSanitizeCache.getFresh(oldest, now))
        assertNull(ShareSanitizeCache.getFresh(second, now))
        assertEquals("content://media/external/images/media/${total - 1}", ShareSanitizeCache.getFresh(newest, now))
    }
}
