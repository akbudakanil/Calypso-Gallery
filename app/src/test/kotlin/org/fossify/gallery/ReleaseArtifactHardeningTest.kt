package org.fossify.gallery

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipFile

/**
 * Release-artifact contract for the shipped `fossRelease` build.
 *
 * The app relies on build-time removal, not runtime detection: `BuildConfig.DEBUG` guards are
 * constant-folded away by R8, `android.util.Log` calls are stripped by `-assumenosideeffects`,
 * and the manifest is never `debuggable`. Runtime debugger/hooking detection is deliberately
 * absent (see `SECURITY.md` non-goals); this test keeps both halves of that decision true.
 *
 * The source/config half always runs. The artifact half runs only when a `fossRelease` APK/AAB
 * is present (or `-Dcalypso.releaseArtifact=<path>` is set), so plain `testFossDebugUnitTest`
 * stays fast and independent of the release pipeline.
 */
class ReleaseArtifactHardeningTest {

    private fun locate(relPath: String): File {
        val fromModule = File("app", relPath)
        if (fromModule.exists()) return fromModule
        val direct = File(relPath)
        assertTrue("Missing $relPath", direct.exists())
        return direct
    }

    private fun appDir(): File = if (File("src/main").exists()) File(".") else File("app")

    private fun mainKotlinSources(): List<File> {
        val root = locate("src/main/kotlin")
        return root.walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()
    }

    @Test
    fun releaseBuildStripsLogsAndKeepsShrinkingOn() {
        val gradle = locate("build.gradle.kts").readText()
        val releaseBlock = gradle.substringAfter("buildTypes {").substringAfter("release {")
            .substringBefore("productFlavors")
        assertTrue(
            "Release must keep R8 shrinking enabled or BuildConfig.DEBUG guards survive",
            releaseBlock.contains("isMinifyEnabled = true")
        )
        assertTrue(
            "Release must keep resource shrinking enabled",
            releaseBlock.contains("isShrinkResources = true")
        )
        assertTrue(
            "Release must apply the fork ProGuard rules",
            releaseBlock.contains("proguard-rules.pro")
        )

        val rules = locate("proguard-rules.pro").readText()
        assertTrue(
            "Log stripping must stay declared, otherwise debug tags ship in release",
            rules.contains("-assumenosideeffects class android.util.Log")
        )
        listOf("isLoggable", " v(", " i(", " w(", " d(", " e(", " wtf(").forEach { call ->
            assertTrue("Log.$call must stay in the -assumenosideeffects block", rules.contains(call))
        }
        assertTrue(
            "Source file names must be normalised in stack traces",
            rules.contains("-renamesourcefileattribute")
        )
    }

    @Test
    fun manifestIsNeverDebuggable() {
        val manifest = locate("src/main/AndroidManifest.xml").readText()
        assertFalse("android:debuggable must never be declared", manifest.contains("android:debuggable"))
        assertTrue("Backups must stay disabled", manifest.contains("android:allowBackup=\"false\""))
        assertTrue(
            "Legacy backup content must stay disabled",
            manifest.contains("android:fullBackupContent=\"false\"")
        )
    }

    @Test
    fun debugOnlyHooksStayBehindBuildConfigGuards() {
        val faults = locate("src/main/kotlin/org/fossify/gallery/helpers/operations/OperationFaults.kt")
            .readText()
        assertTrue(
            "Fault injection must short-circuit before reading any system property",
            faults.contains("if (!BuildConfig.DEBUG) return false")
        )
        assertTrue(
            "Simulated-abort classification must stay DEBUG-guarded",
            faults.contains("BuildConfig.DEBUG && error.message?.startsWith(\"Fault injection")
        )

        val probe = locate("src/main/kotlin/org/fossify/gallery/helpers/MediaReadPatternProbe.kt").readText()
        assertTrue(
            "The read-pattern probe must stay disabled in release",
            probe.contains("private val enabled = BuildConfig.DEBUG")
        )
        assertTrue(
            "Probe output must be gated by a constant-foldable DEBUG guard so R8 drops its strings",
            probe.contains("if (!BuildConfig.DEBUG || !enabled) return")
        )

        val leakyFaultLiterals = mainKotlinSources()
            .filter { it.name != "OperationFaults.kt" }
            .filter { it.readText().contains("\"Fault injection") }
            .map { it.name }
        assertTrue(
            "Fault-injection messages must stay inside OperationFaults behind its DEBUG guard, " +
                "otherwise R8 keeps them in kept classes: $leakyFaultLiterals",
            leakyFaultLiterals.isEmpty()
        )

        val service = locate("src/main/kotlin/org/fossify/gallery/helpers/operations/FileOperationService.kt")
            .readText()
        assertTrue(
            "Debug-only service branches must stay guarded",
            service.contains("if (BuildConfig.DEBUG) {")
        )
    }

    @Test
    fun noRuntimeDebuggerOrHookingDetectionTheater() {
        val offenders = mainKotlinSources().filter { file ->
            val text = file.readText()
            text.contains("isDebuggerConnected") || text.contains("waitForDebugger")
        }.map { it.path }
        assertTrue(
            "Runtime debugger detection is not a control in a non-debuggable release; " +
                "remove it instead of shipping a check that always returns false: $offenders",
            offenders.isEmpty()
        )
    }

    @Test
    fun releaseArtifactCarriesNoDebugSurface() {
        val artifact = findReleaseArtifact()
        if (artifact == null) {
            assumeTrue(
                "No fossRelease artifact found; run :app:assembleFossRelease or pass " +
                    "-Dcalypso.releaseArtifact=<apk|aab>",
                false
            )
            return
        }

        val hits = scanForDebugSurface(artifact)
        assertTrue("Release artifact still exposes debug-only surface: $hits", hits.isEmpty())
    }

    private fun scanForDebugSurface(artifact: File): List<String> = ZipFile(artifact).use { zip ->
        zip.entries().asSequence()
            .filter { !it.isDirectory && isScannableEntry(it.name) }
            .flatMap { entry -> debugSurfaceHits(entry.name, readEntryText(zip, entry)) }
            .toList()
    }

    private fun isScannableEntry(name: String): Boolean =
        name.endsWith(".dex") || name.endsWith(".xml") || name == "resources.arsc"

    private fun readEntryText(zip: ZipFile, entry: ZipEntry): String =
        zip.getInputStream(entry).use { it.readBytes() }.toString(Charsets.ISO_8859_1)

    private fun debugSurfaceHits(entryName: String, text: String): List<String> =
        DEBUG_SURFACE_TOKENS.filter { text.contains(it) }.map { token -> "$entryName -> $token" }

    private fun findReleaseArtifact(): File? {
        System.getProperty("calypso.releaseArtifact")?.let { configured ->
            val file = File(configured)
            assertTrue("calypso.releaseArtifact does not exist: $configured", file.exists())
            return file
        }
        val roots = listOf(
            File(appDir(), "build/outputs/apk/foss/release"),
            File(appDir(), "build/outputs/apk/fossRelease"),
            File(appDir(), "build/outputs/bundle/foss/release"),
            File(appDir(), "build/outputs/bundle/fossRelease"),
        )
        return roots.filter { it.isDirectory }
            .flatMap { dir -> dir.listFiles()?.toList().orEmpty() }
            .filter { it.isFile && (it.extension == "apk" || it.extension == "aab") }
            .maxByOrNull { it.lastModified() }
    }

    private companion object {
        /**
         * Tokens that only exist in debug-only code paths. They must not survive R8.
         * Class names are intentionally excluded: `-keep class org.fossify.**` keeps app
         * classes addressable, so only *behavioural* strings are asserted here.
         */
        val DEBUG_SURFACE_TOKENS = listOf(
            "Fault injection",
            "cipher.failAfterItem",
            "CipherReadProbe",
        )
    }
}
