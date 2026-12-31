package org.fossify.gallery

import org.fossify.gallery.helpers.ShareMetadataSanitizer
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ShareMetadataPolicyTest {

    private fun locate(relPath: String): File {
        val direct = File(relPath)
        if (direct.exists()) return direct
        val fromRoot = File("app", relPath)
        assertTrue("Missing $relPath", fromRoot.exists())
        return fromRoot
    }

    @Test
    fun shareMetadataHasThreeModesAndDefaultsToOff() {
        val config = locate("src/main/kotlin/org/fossify/gallery/helpers/Config.kt").readText()
        assertTrue(
            config.contains("prefs.getInt(SHARE_METADATA_MODE, SHARE_METADATA_MODE_OFF)")
        )
        val constants = locate("src/main/kotlin/org/fossify/gallery/helpers/Constants.kt").readText()
        assertTrue(
            constants.contains("const val SHARE_METADATA_MODE_OFF = 0") &&
                constants.contains("const val SHARE_METADATA_MODE_LOCATION = 1") &&
                constants.contains("const val SHARE_METADATA_MODE_ALL = 2")
        )
    }

    @Test
    fun persistedShareCleanupJobAndManifestAreWired() {
        val sanitizer = locate(
            "src/main/kotlin/org/fossify/gallery/helpers/ShareMetadataSanitizer.kt"
        ).readText()
        val jobService = locate(
            "src/main/kotlin/org/fossify/gallery/jobs/ShareCleanupJobService.kt"
        ).readText()
        val manifest = locate("src/main/AndroidManifest.xml").readText()
        val app = locate("src/main/kotlin/org/fossify/gallery/App.kt").readText()

        assertTrue(sanitizer.contains("ShareCleanupJobService.scheduleNext("))
        assertTrue(sanitizer.contains("ShareMetadataCleanup.sweepOrphanMediaStoreEntries("))
        assertTrue(jobService.contains("setPersisted(true)"))
        assertTrue(jobService.contains("ShareMetadataSanitizer.cleanupExpiredCopies("))
        assertTrue(manifest.contains("android:name=\".jobs.ShareCleanupJobService\""))
        assertTrue(manifest.contains("android.permission.RECEIVE_BOOT_COMPLETED"))
        assertTrue(app.contains("ShareMetadataSanitizer.cleanupExpiredOnForegroundIfNeeded("))
    }

    @Test
    fun everyShareEntryPointUsesTheSanitizer() {
        val activity = locate("src/main/kotlin/org/fossify/gallery/extensions/Activity.kt").readText()
        val sharePath = activity.substringAfter("fun Activity.sharePath")
            .substringBefore("fun Activity.shareMediumPath")
        val sharePaths = activity.substringAfter("fun Activity.sharePaths")
            .substringBefore("fun Activity.shareMediumPath")
        assertTrue("Single share must sanitize a copy", sharePath.contains("sanitizeForSharing"))
        assertTrue("Multiple share must sanitize every copy", sharePaths.contains("sanitizeForSharing"))

        val fallback = activity.substringAfter("private fun Activity.sanitizeForSharing")
            .substringBefore("fun Activity.shareMediumPath")
        assertTrue(
            "Sanitizer must be used",
            fallback.contains("ShareMetadataSanitizer.sanitizedPaths")
        )
        assertTrue(
            "A failed sanitization must abort sharing instead of leaking metadata",
            fallback.contains("ShareMetadataSanitizationException") &&
                fallback.contains("R.string.share_metadata_failed") &&
                fallback.contains("null")
        )
        val catchAll = fallback.substringAfter("catch (_: Throwable)")
        assertTrue(
            "Unexpected Throwable during share sanitization must also fail closed",
            catchAll.contains("R.string.share_metadata_failed") &&
                catchAll.contains("null") &&
                !catchAll.contains("paths")
        )

        val sanitizer = locate(
            "src/main/kotlin/org/fossify/gallery/helpers/ShareMetadataSanitizer.kt"
        ).readText()
        assertTrue(
            "ShareMetadataSanitizer must delegate to MediaMetadataSanitizer",
            sanitizer.contains("MetadataRemovalScope.LOCATION_ONLY") &&
                sanitizer.contains("MetadataRemovalScope.ALL_METADATA") &&
                sanitizer.contains("MediaMetadataSanitizer.copyImageContainer") &&
                sanitizer.contains("MediaMetadataSanitizer.needsExifPass")
        )
        val core = locate(
            "src/main/kotlin/org/fossify/gallery/helpers/MediaMetadataSanitizer.kt"
        ).readText()
        assertTrue(
            core.contains("AllNonDimensionExifAttributes.filter { it.startsWith(\"GPS\") }") &&
                core.contains("MetadataRemovalScope.ALL_METADATA -> AllNonDimensionExifAttributes")
        )
    }

    @Test
    fun sanitizedCopiesArePublishedToPublicMediaStore() {
        val sanitizer = locate(
            "src/main/kotlin/org/fossify/gallery/helpers/ShareMetadataSanitizer.kt"
        ).readText()
        val core = locate(
            "src/main/kotlin/org/fossify/gallery/helpers/MediaMetadataSanitizer.kt"
        ).readText()
        val stripper = locate(
            "src/main/kotlin/org/fossify/gallery/helpers/ImageContainerMetadataStripper.kt"
        ).readText()
        assertTrue(
            "Bytes must be streamed directly into the published MediaStore entry",
            sanitizer.contains("resolver.openOutputStream(uri)")
        )
        assertTrue(
            "Share sanitizer must copy via MediaMetadataSanitizer and streaming stripper",
            sanitizer.contains("MediaMetadataSanitizer.copyImageContainer") &&
                core.contains("ImageContainerMetadataStripper.copyStrippedFile") &&
                core.contains("fun copyImageContainer(\n        openInput: () -> InputStream") &&
                stripper.contains("copyStrippedFile({ source.inputStream() }") &&
                stripper.contains("openInput().use")
        )
        assertTrue(
            "No intermediate cache copy may be created",
            !sanitizer.contains("workingDirs") && !sanitizer.contains("source.copyTo(target")
        )
        assertTrue(
            "Cleaned copies must be published to MediaStore",
            sanitizer.contains("MediaStore.Images.Media.EXTERNAL_CONTENT_URI") &&
                sanitizer.contains("MEDIA_RELATIVE_PATH")
        )
        assertTrue(
            "The share folder must be hidden from the gallery before copies appear",
            sanitizer.contains("ensureNoMediaMarker(context)") &&
                sanitizer.contains("\".nomedia\"") &&
                sanitizer.contains("noMediaFile.createNewFile()")
        )
        assertTrue(
            "Existing share folders missing .nomedia must be repaired on clearTemp",
            sanitizer.substringAfter("fun clearTemp(").contains("ensureNoMediaMarker(context)")
        )
        assertTrue(
            "Published copies must be cleaned up shortly after sharing and on app start",
            sanitizer.contains("scheduleCleanup(context.applicationContext, published.second)") &&
                sanitizer.contains("Uri.parse(entry.substringBefore('|'))") &&
                sanitizer.contains("CLEANUP_DELAY_MS = 30 * 60 * 1000L")
        )
        assertTrue(
            "A bare public MediaStore content URI must be returned instead of a file path",
            sanitizer.contains("published.second.toString()") &&
                !sanitizer.contains("appendQueryParameter(")
        )
        assertTrue(
            "Pending MediaStore entries must be published before sharing",
            sanitizer.contains("finalizeOrDelete(context, published.second)") &&
                sanitizer.contains("finalizeMediaStoreEntry(context, uri)") &&
                sanitizer.contains("put(MediaStore.Images.Media.IS_PENDING, 0)")
        )
        assertTrue(
            "The cleanup record must be persisted synchronously",
            sanitizer.contains("PENDING_MEDIA_URIS, updated).commit()")
        )
    }

    @Test
    fun shareSourceFallsBackToMediaStoreAndFailuresKeepRealCause() {
        val sanitizer = locate(
            "src/main/kotlin/org/fossify/gallery/helpers/ShareMetadataSanitizer.kt"
        ).readText()
        val core = locate(
            "src/main/kotlin/org/fossify/gallery/helpers/MediaMetadataSanitizer.kt"
        ).readText()
        assertTrue(
            "EXIF must be stripped in place on the published copy",
            sanitizer.contains("openFileDescriptor(uri, \"rw\")") &&
                sanitizer.contains("MediaMetadataSanitizer.stripExif(pfd, scope)") &&
                core.contains("ExifInterface(pfd.fileDescriptor)")
        )
        val videoPublisher = locate(
            "src/main/kotlin/org/fossify/gallery/helpers/ShareVideoPublisher.kt"
        ).readText()
        assertTrue(
            "Share source must fall back to MediaStore/SAF streams when direct path access is denied",
            sanitizer.contains("shareSourceInput(context, source, isVideo = false)") &&
                sanitizer.contains("context.getFileInputStreamSync(source.absolutePath)") &&
                sanitizer.contains("context.contentResolver.openInputStream(uri)") &&
                sanitizer.contains("internal fun shareSourcePfd(context: Context, source: File)") &&
                videoPublisher.contains("ShareMetadataSanitizer.shareSourcePfd(context, source)") &&
                sanitizer.contains("MediaStore.MediaColumns.DATA")
        )
        assertTrue(
            "Sanitization failures must preserve and log the real cause instead of blaming storage",
            sanitizer.contains("Log.e(TAG") &&
                sanitizer.contains("throw ShareMetadataSanitizationException(e)")
        )
        assertTrue(
            "Actual container bytes, not the filename extension, must decide the stripper for images",
            sanitizer.contains("sniffImageExtensionOf(shareSourceInput(context, source, isVideo = false))")
        )
    }

    @Test
    fun newStringsExistInEnglishTurkishAndAllBlindTestLocales() {
        val keys = listOf(
            "settings_group_secure_sharing",
            "settings_share_metadata_title",
            "share_metadata_off",
            "share_metadata_location_only",
            "share_metadata_all",
            "share_metadata_failed",
            "share_preparing_title",
            "share_preparing_single",
            "share_preparing_progress",
            "faq_metadata_removal_title",
            "faq_metadata_removal_text",
            "remove_metadata",
            "remove_gps_metadata",
            "remove_all_metadata",
            "remove_gps_metadata_desc",
            "remove_all_metadata_desc",
            "remove_metadata_video_all_note",
            "remove_metadata_mixed_gps_note",
            "remove_metadata_confirm_title",
            "remove_metadata_confirm_message",
            "remove_metadata_progress",
            "remove_metadata_success",
            "remove_metadata_partial",
            "remove_metadata_failed"
        )
        val locales = listOf(
            "", "-tr", "-az", "-de", "-es", "-b+es+419", "-es-rUS", "-ja", "-nb-rNO", "-nn", "-zh-rTW"
        )
        for (locale in locales) {
            val xml = locate("src/main/res/values$locale/strings.xml").readText()
            for (key in keys) {
                assertTrue(
                    "Missing $key in values$locale",
                    xml.contains("name=\"$key\"")
                )
            }
        }
    }

    @Test
    fun isShareTempPathMatchesPublicShareDirectoryAndRejectsOthers() {
        assertTrue(ShareMetadataSanitizer.isShareTempPath("/storage/emulated/0/Pictures/Calypso/Shared"))
        assertTrue(ShareMetadataSanitizer.isShareTempPath("/storage/emulated/0/pictures/calypso/shared/"))
        assertTrue(ShareMetadataSanitizer.isShareTempPath("/storage/emulated/0/Pictures/Calypso/Shared/calypso_shared_1.jpg"))
        assertTrue(ShareMetadataSanitizer.isShareTempPath("/storage/emulated/0/Movies/Calypso/Shared"))
        assertTrue(ShareMetadataSanitizer.isShareTempPath("/storage/emulated/0/Movies/Calypso/Shared/a1b2c3d4.mp4"))

        assertFalse(ShareMetadataSanitizer.isShareTempPath(""))
        assertFalse(ShareMetadataSanitizer.isShareTempPath("/storage/emulated/0/Pictures/Shared"))
        assertFalse(ShareMetadataSanitizer.isShareTempPath("/storage/emulated/0/DCIM/Camera"))
    }

    @Test
    fun plaintextPropertiesCallSitesUseMediaPropertiesDialog() {
        val viewPager = locate("src/main/kotlin/org/fossify/gallery/activities/ViewPagerActivity.kt").readText()
        val mediaAdapter = locate("src/main/kotlin/org/fossify/gallery/adapters/MediaAdapter.kt").readText()
        val photoVideo = locate("src/main/kotlin/org/fossify/gallery/activities/PhotoVideoActivity.kt").readText()

        assertTrue(viewPager.contains("MediaPropertiesDialog(this, currentPath)"))
        assertTrue(mediaAdapter.contains("MediaPropertiesDialog(activity, path)"))
        assertTrue(mediaAdapter.contains("MediaPropertiesDialog(activity, paths)"))
        assertTrue(photoVideo.contains("MediaPropertiesDialog(this, mUri!!.path!!)"))
    }

    @Test
    fun metadataRemovalAndEncryptedPropertiesDialogsUseThemePaletteWithoutRawShow() {
        val mediaProps = locate("src/main/kotlin/org/fossify/gallery/dialogs/MediaPropertiesDialog.kt").readText()
        val removalDialogs = locate("src/main/kotlin/org/fossify/gallery/dialogs/MetadataRemovalDialogs.kt").readText()
        val encryptedProps = locate(
            "src/main/kotlin/org/fossify/gallery/dialogs/EncryptedPropertiesDialog.kt"
        ).readText()

        assertFalse("MediaPropertiesDialog must not call raw .show()", mediaProps.contains(".show()"))
        assertFalse("MetadataRemovalDialogs must not call raw .show()", removalDialogs.contains(".show()"))
        assertFalse("EncryptedPropertiesDialog must not call raw .show()", encryptedProps.contains(".show()"))

        assertTrue(removalDialogs.contains("AppearanceManager.resolve("))
        assertTrue(removalDialogs.contains("setupTrackedDialogStuff("))
        assertTrue(removalDialogs.contains("CompactDialogSizing.applyResponsiveWidth("))
        assertTrue(removalDialogs.contains("R.drawable.ic_settings_chevron"))

        assertTrue(encryptedProps.contains("AppearanceManager.resolve("))
        assertTrue(encryptedProps.contains("setupTrackedDialogStuff("))
        assertTrue(encryptedProps.contains("CompactDialogSizing.applyResponsiveWidth("))
        assertTrue(encryptedProps.contains("applyScreenCapturePolicy()"))
    }

    @Test
    fun shareProgressDialogAndCacheContractsHold() {
        val progressDialog = locate("src/main/kotlin/org/fossify/gallery/dialogs/ShareProgressDialog.kt").readText()
        val activityShare = locate("src/main/kotlin/org/fossify/gallery/extensions/ActivityShare.kt").readText()
        val sanitizer = locate("src/main/kotlin/org/fossify/gallery/helpers/ShareMetadataSanitizer.kt").readText()
        val videoSanitizer = locate("src/main/kotlin/org/fossify/gallery/helpers/VideoMetadataSanitizer.kt").readText()

        assertFalse("ShareProgressDialog must not call raw .show()", progressDialog.contains(".show()"))
        assertTrue(progressDialog.contains("AppearanceManager.resolve("))
        assertTrue(progressDialog.contains("setupTrackedDialogStuff("))
        assertTrue(progressDialog.contains("CompactDialogSizing.applyResponsiveWidth("))
        assertTrue(progressDialog.contains("setCanceledOnTouchOutside(false)"))

        assertTrue(activityShare.contains("DIALOG_DEBOUNCE_MS = 250L"))
        assertFalse(activityShare.contains("ShareProgressPolicy.IMMEDIATE"))
        assertTrue(activityShare.contains("ShareProgressPolicy.DEBOUNCED"))
        assertFalse(sanitizer.contains("IMMEDIATE_PROGRESS_SIZE_BYTES"))
        assertTrue(sanitizer.contains("ShareProgressPolicy.NONE"))

        assertTrue(sanitizer.contains("ShareSanitizeCache.getVerifiedReusableUri("))
        assertTrue(sanitizer.contains("ShareSanitizeCache.removeUri("))
        assertTrue(sanitizer.contains("ShareVideoPublisher.publish("))
        assertTrue(videoSanitizer.contains("CancellationException"))
    }
}
