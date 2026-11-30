package org.fossify.gallery

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Source-text contracts for recovering fullscreen animated playback after the isolated decoder
 * connection (and therefore every session in that process) is released in the background.
 */
class IsolatedGifSessionRecoveryTest {

    private fun locateRepoFile(relativePath: String): File {
        val candidates = listOf(
            File(relativePath),
            File("app/$relativePath"),
            File("../$relativePath"),
        )
        return candidates.first { it.exists() }
    }

    @Test
    fun decoderConnectionExposesEpochThatChangesOnReset() {
        val bridgeText = locateRepoFile(
            "app/src/main/kotlin/org/fossify/gallery/helpers/media/IsolatedServiceBridge.kt",
        ).readText()
        assertTrue(bridgeText.contains("internal fun connectionEpoch(channel: IsolatedDecoderChannel): Long"))
        assertTrue(bridgeText.contains("fun connectionEpoch(): Long = connectionGen.get()"))
        assertTrue(bridgeText.contains("connectionGen.incrementAndGet()"))
    }

    @Test
    fun gifDrawableTracksEpochOfTheSessionItWasOpenedIn() {
        val drawableText = locateRepoFile(
            "app/src/main/kotlin/org/fossify/gallery/helpers/media/IsolatedGifDrawable.kt",
        ).readText()
        assertTrue(drawableText.contains("val sessionEpoch: Long"))
        assertTrue(drawableText.contains("internal val meta: GifMetadata"))

        val policyText = locateRepoFile(
            "app/src/main/kotlin/org/fossify/gallery/helpers/media/IsolatedGifSessionPolicy.kt",
        ).readText()
        assertTrue(
            policyText.contains(
                "meta.sessionEpoch == IsolatedServiceBridge.connectionEpoch(meta.channel)",
            ),
        )

        val clientText = locateRepoFile(
            "app/src/main/kotlin/org/fossify/gallery/helpers/media/IsolatedGifClient.kt",
        ).readText()
        assertTrue(clientText.contains("sessionEpoch = IsolatedServiceBridge.connectionEpoch(channel)"))
    }

    @Test
    fun viewerReopensStaleGifSessionsOnEveryResumePath() {
        val fragmentText = locateRepoFile(
            "app/src/main/kotlin/org/fossify/gallery/fragments/PhotoFragment.kt",
        ).readText()
        assertTrue(fragmentText.contains("if (!existing.isSessionCurrent())"))
        assertTrue(fragmentText.contains("loadGif(forceReload = true)"))

        val resumePaths = fragmentText.lines().count { "resumeGifPlayback()" in it }
        assertTrue("expected onResume, setMenuVisibility and pager start paths", resumePaths >= 4)
    }
}
