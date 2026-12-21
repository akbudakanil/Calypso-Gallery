package org.fossify.gallery

import org.fossify.gallery.helpers.toOpaqueRecentsColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class RecentsTaskDescriptionTest {

    private fun locateAppFile(relPath: String): File {
        val direct = File(relPath)
        if (direct.exists()) return direct
        val fromRoot = File("app", relPath)
        assertTrue("Missing $relPath", fromRoot.exists())
        return fromRoot
    }

    @Test
    fun toOpaqueRecentsColorForcesFullAlphaPreservingRgb() {
        assertEquals(0xFF000000.toInt(), toOpaqueRecentsColor(0x00000000))
        assertEquals(0xFFFAFAFA.toInt(), toOpaqueRecentsColor(0x80FAFAFA.toInt()))
        assertEquals(0xFF0C111B.toInt(), toOpaqueRecentsColor(0xFF0C111B.toInt()))
    }

    @Test
    fun allThemeOverlaysOverrideCommonsGreenPrimaryDark() {
        val styles = locateAppFile("src/main/res/values/styles.xml").readText()
        val styleNames = listOf(
            "CalypsoThemeOverrides",
            "CalypsoThemeOverrides.Light",
            "CalypsoThemeOverrides.Dark",
            "CalypsoThemeOverrides.Navy",
            "CalypsoThemeOverrides.Paper",
            "CalypsoThemeOverrides.Forest",
            "CalypsoThemeOverrides.Violet",
            "CalypsoThemeOverrides.Coral",
            "AppTheme",
        )
        for (name in styleNames) {
            val block = styles.substringAfter("name=\"$name\"")
                .substringBefore("</style>")
            assertTrue(
                "$name must override colorPrimaryDark to avoid Commons' #113E15 green fallback",
                block.contains("name=\"colorPrimaryDark\""),
            )
            assertTrue(
                "$name must override android:colorPrimaryDark for framework Recents chrome",
                block.contains("name=\"android:colorPrimaryDark\""),
            )
            assertTrue(
                "$name must override android:colorPrimary for framework TaskDescription fallback",
                block.contains("name=\"android:colorPrimary\""),
            )
        }
    }

    @Test
    fun simpleActivityAppliesRecentsTaskDescriptionAfterSuperHooks() {
        val simpleActivity = locateAppFile(
            "src/main/kotlin/org/fossify/gallery/activities/SimpleActivity.kt",
        ).readText()
        val onCreateBlock = simpleActivity.substringAfter("override fun onCreate(")
            .substringBefore("\n    private var storedUiMode")
        assertTrue(
            "SimpleActivity.onCreate must call applyRecentsTaskDescription()",
            onCreateBlock.contains("super.onCreate(") &&
                onCreateBlock.contains("applyRecentsTaskDescription()") &&
                onCreateBlock.indexOf("applyRecentsTaskDescription()") > onCreateBlock.indexOf("super.onCreate("),
        )
        val onResumeBlock = simpleActivity.substringAfter("override fun onResume(")
            .substringBefore("\n    override fun onTopResumedActivityChanged(")
        assertTrue(
            "SimpleActivity.onResume must call applyRecentsTaskDescription() after super.onResume()",
            onResumeBlock.contains("super.onResume()") &&
                onResumeBlock.contains("applyRecentsTaskDescription()") &&
                onResumeBlock.indexOf("applyRecentsTaskDescription()") > onResumeBlock.indexOf("super.onResume()"),
        )
    }
}
