package org.fossify.gallery

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class VideoDurationCustomFontTest {

    private fun locateAppFile(relativePath: String): File {
        val direct = File(relativePath)
        if (direct.exists()) return direct
        val underApp = File("app", relativePath)
        if (underApp.exists()) return underApp
        error("Could not locate $relativePath from working directory ${File(".").absolutePath}")
    }

    @Test
    fun videoDurationLayoutsBoundCustomFontMetrics() {
        for (layoutName in listOf("video_item_grid.xml", "video_item_list.xml")) {
            val layout = locateAppFile("src/main/res/layout/$layoutName").readText()
            assertTrue(
                "$layoutName video_duration must drop font padding and clamp line height",
                layout.contains("android:id=\"@+id/video_duration\"") &&
                    layout.contains("android:includeFontPadding=\"false\"") &&
                    layout.contains("android:lineHeight=\"17.5sp\""),
            )
        }
    }

    @Test
    fun mediaAdapterNormalizesVideoDurationOnEveryBind() {
        val adapter = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/adapters/MediaAdapter.kt",
        ).readText()
        val textIndex = adapter.indexOf("medium.videoDuration.getFormattedDuration()")
        val normalizeIndex = adapter.indexOf("videoDuration?.normalizeCustomFontLineHeight()")
        assertTrue(
            "setupThumbnailMetadata must normalize the duration label on every bind, " +
                "not rely on the activity-level font refresh reaching attached holders",
            textIndex >= 0 && normalizeIndex > textIndex,
        )
    }

    @Test
    fun singleViewNormalizerExistsForFreshlyInflatedHolders() {
        val viewExtensions = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/extensions/View.kt",
        ).readText()
        assertTrue(
            "View.kt must expose the per-bind single-TextView normalizer",
            viewExtensions.contains("fun TextView.normalizeCustomFontLineHeight()"),
        )
    }
}
