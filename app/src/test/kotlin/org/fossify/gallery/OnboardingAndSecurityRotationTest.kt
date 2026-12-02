package org.fossify.gallery

import android.content.pm.ActivityInfo
import org.fossify.gallery.activities.OnboardingActivity
import org.fossify.gallery.dialogs.AppSecurityDialog
import org.fossify.gallery.helpers.OnboardingUiHelper
import org.fossify.gallery.helpers.OnboardingViewportFitter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element

class OnboardingAndSecurityRotationTest {

    private fun locateAppFile(relativePath: String): File {
        val candidates = listOf(
            File(relativePath),
            File("app/$relativePath"),
            File("../app/$relativePath")
        )
        return candidates.first { it.exists() }
    }

    @Test
    fun onboardingLocksPortraitOnCompactPhonesAndUnlocksOnTabletsAndUnfoldedFoldables() {
        // Standard phones and folded dual-screen outer displays (< 600dp smallest width)
        assertEquals(
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,
            OnboardingActivity.resolveRequestedOrientation(320)
        )
        assertEquals(
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,
            OnboardingActivity.resolveRequestedOrientation(392)
        )
        assertEquals(
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,
            OnboardingActivity.resolveRequestedOrientation(411)
        )
        assertEquals(
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,
            OnboardingActivity.resolveRequestedOrientation(599)
        )

        // Unfolded dual-screen foldables (~673dp) and tablets (600dp+)
        assertEquals(
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED,
            OnboardingActivity.resolveRequestedOrientation(600)
        )
        assertEquals(
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED,
            OnboardingActivity.resolveRequestedOrientation(673)
        )
        assertEquals(
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED,
            OnboardingActivity.resolveRequestedOrientation(800)
        )
    }

    @Test
    fun onboardingManifestHandlesFoldableScreenSizeTransitionsAndAvoidsStaticOrientationLock() {
        val manifestFile = locateAppFile("src/main/AndroidManifest.xml")
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(manifestFile)
        val activities = doc.getElementsByTagName("activity")
        var onboardingElement: Element? = null
        for (i in 0 until activities.length) {
            val el = activities.item(i) as Element
            if (el.getAttribute("android:name") == ".activities.OnboardingActivity") {
                onboardingElement = el
                break
            }
        }
        val onboarding = requireNotNull(onboardingElement) { "OnboardingActivity not found in AndroidManifest.xml" }

        // Must not hardcode android:screenOrientation="portrait" in manifest
        assertEquals("", onboarding.getAttribute("android:screenOrientation"))

        val configChanges = onboarding.getAttribute("android:configChanges")
            .split("|")
            .map { it.trim() }
            .toSet()
        assertTrue(configChanges.contains("orientation"))
        assertTrue(configChanges.contains("screenSize"))
        assertTrue(configChanges.contains("smallestScreenSize"))
        assertTrue(configChanges.contains("screenLayout"))
    }

    @Test
    fun bothOnboardingScreensProvideTwoColumnTabletLandscapeLayoutsWithMatchingViewIds() {
        val welcomePortraitIds = collectViewIds(locateAppFile("src/main/res/layout/layout_onboarding_welcome.xml"))
        val welcomeTabletLandIds = collectViewIds(locateAppFile("src/main/res/layout-sw600dp-land/layout_onboarding_welcome.xml"))
        assertEquals(welcomePortraitIds, welcomeTabletLandIds)

        val allFilesPortraitIds = collectViewIds(locateAppFile("src/main/res/layout/layout_onboarding_all_files.xml"))
        val allFilesTabletLandIds = collectViewIds(locateAppFile("src/main/res/layout-sw600dp-land/layout_onboarding_all_files.xml"))
        assertEquals(allFilesPortraitIds, allFilesTabletLandIds)
    }

    @Test
    fun appSecurityDialogRecomputesFullScrollHeightWhenRotatedFromLandscapeToPortrait() {
        val density = 3f // 411dp x 891dp phone at 3x density (1233 x 2673 px)
        val shortEdgePx = (411f * density).toInt()
        val longEdgePx = (891f * density).toInt()

        // Opened while phone is in landscape (width = 891dp, height = 411dp)
        val (landWidth, landHeight) = AppSecurityDialog.computeDialogDimensions(
            widthPixels = longEdgePx,
            heightPixels = shortEdgePx,
            density = density
        )
        assertEquals((440f * density).toInt(), landWidth)
        assertEquals(((411f - 196f) * density).toInt(), landHeight)

        // Rotated to portrait (width = 411dp, height = 891dp): height must expand to full 480dp
        // so the PIN keypad / pattern lock and its confirm button are never clipped.
        val (portWidth, portHeight) = AppSecurityDialog.computeDialogDimensions(
            widthPixels = shortEdgePx,
            heightPixels = longEdgePx,
            density = density
        )
        assertEquals(((411f - 32f) * density).toInt(), portWidth)
        assertEquals((480f * density).toInt(), portHeight)
        assertTrue("Portrait content height ($portHeight) must exceed landscape height ($landHeight)", portHeight > landHeight)

        // Tablet portrait & landscape (800dp x 1280dp): both orientations get the full 440dp x 480dp card
        val (tabPortW, tabPortH) = AppSecurityDialog.computeDialogDimensions(
            widthPixels = (800f * 2f).toInt(),
            heightPixels = (1280f * 2f).toInt(),
            density = 2f
        )
        val (tabLandW, tabLandH) = AppSecurityDialog.computeDialogDimensions(
            widthPixels = (1280f * 2f).toInt(),
            heightPixels = (800f * 2f).toInt(),
            density = 2f
        )
        assertEquals((440f * 2f).toInt(), tabPortW)
        assertEquals((480f * 2f).toInt(), tabPortH)
        assertEquals((440f * 2f).toInt(), tabLandW)
        assertEquals((480f * 2f).toInt(), tabLandH)
    }

    @Test
    fun onboardingViewportCompactHelperOnlyTriggersOnGenuineOverflow() {
        assertTrue(
            OnboardingUiHelper.shouldCompactOnboardingViewport(contentHeightPx = 1850, availableHeightPx = 1720),
        )
        assertTrue(
            OnboardingUiHelper.shouldCompactOnboardingViewport(contentHeightPx = 1721, availableHeightPx = 1720),
        )
        assertFalse(
            OnboardingUiHelper.shouldCompactOnboardingViewport(contentHeightPx = 1720, availableHeightPx = 1720),
        )
        assertFalse(
            OnboardingUiHelper.shouldCompactOnboardingViewport(contentHeightPx = 1634, availableHeightPx = 1720),
        )
        assertFalse(
            OnboardingUiHelper.shouldCompactOnboardingViewport(contentHeightPx = 1462, availableHeightPx = 1720),
        )
        assertFalse(
            OnboardingUiHelper.shouldCompactOnboardingViewport(contentHeightPx = 1400, availableHeightPx = 0),
        )
    }

    @Test
    fun onboardingElasticFitPlanLeavesFittingPhonesUntouchedAndCompressesStagedOverflow() {
        val budgets = OnboardingViewportFitter.FitBudgetsPx(
            spacingBudgetPx = 220,
            heroBudgetPx = 90,
            horizontalBudgetPx = 96,
            typographyBudgetPx = 144,
        )

        // Normal phone (~90% fill, like 1a/2a): untouched baseline
        val normalPlan = OnboardingViewportFitter.computeFitPlan(1550, 1720, budgets)
        assertFalse(normalPlan.isCompressed)
        assertEquals(0f, normalPlan.tallViewportExpansion, 0.0001f)

        // Ultra-tall phone (~68% fill): gentle gap expansion, zero compression
        val tallPlan = OnboardingViewportFitter.computeFitPlan(1360, 2000, budgets)
        assertFalse(tallPlan.isCompressed)
        assertTrue(tallPlan.tallViewportExpansion > 0f && tallPlan.tallViewportExpansion <= 1f)

        // Mild overflow (110px): absorbed completely in Stage 1 vertical whitespace
        val mildPlan = OnboardingViewportFitter.computeFitPlan(1830, 1720, budgets)
        assertEquals(0.5f, mildPlan.spacingCompression, 0.001f)
        assertEquals(0f, mildPlan.heroCompression, 0.0001f)
        assertEquals(0f, mildPlan.horizontalCompression, 0.0001f)
        assertEquals(0f, mildPlan.typographyCompression, 0.0001f)

        // Moderate overflow (265px): Stage 1 maxed, Stage 2 absorbs remaining 45px
        val moderatePlan = OnboardingViewportFitter.computeFitPlan(1985, 1720, budgets)
        assertEquals(1f, moderatePlan.spacingCompression, 0.0001f)
        assertEquals(0.5f, moderatePlan.heroCompression, 0.001f)
        assertEquals(0f, moderatePlan.horizontalCompression, 0.0001f)
        assertEquals(0f, moderatePlan.typographyCompression, 0.0001f)

        // Heavy overflow (358px, e.g. sw360dp / fontScale 1.25): engages Stage 3 before Stage 4
        val heavyPlan = OnboardingViewportFitter.computeFitPlan(2078, 1720, budgets)
        assertEquals(1f, heavyPlan.spacingCompression, 0.0001f)
        assertEquals(1f, heavyPlan.heroCompression, 0.0001f)
        assertEquals(0.5f, heavyPlan.horizontalCompression, 0.001f)
        assertEquals(0f, heavyPlan.typographyCompression, 0.0001f)

        // Extreme overflow (700px, e.g. fontScale 1.5+): clamps cleanly at 1f
        val extremePlan = OnboardingViewportFitter.computeFitPlan(2420, 1720, budgets)
        assertEquals(1f, extremePlan.spacingCompression, 0.0001f)
        assertEquals(1f, extremePlan.heroCompression, 0.0001f)
        assertEquals(1f, extremePlan.horizontalCompression, 0.0001f)
        assertEquals(1f, extremePlan.typographyCompression, 0.0001f)
    }

    @Test
    fun portraitOnboardingScrollViewsDeclareVerticalFadingEdges() {
        val layouts = listOf(
            "src/main/res/layout/layout_onboarding_welcome.xml",
            "src/main/res/layout/layout_onboarding_all_files.xml",
            "src/main/res/layout/layout_onboarding_media_permission.xml",
        )
        layouts.forEach { path ->
            val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(locateAppFile(path))
            val scrollViews = doc.getElementsByTagName("ScrollView")
            assertEquals("Expected one ScrollView in $path", 1, scrollViews.length)
            val scrollEl = scrollViews.item(0) as Element
            assertEquals("vertical", scrollEl.getAttribute("android:requiresFadingEdge"))
        }
    }

    private fun collectViewIds(xmlFile: File): Set<String> {
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(xmlFile)
        val allNodes = doc.getElementsByTagName("*")
        val ids = LinkedHashSet<String>()
        for (i in 0 until allNodes.length) {
            val el = allNodes.item(i) as? Element ?: continue
            val rawId = el.getAttribute("android:id")
            if (rawId.isNotEmpty()) {
                ids.add(rawId.substringAfterLast("/"))
            }
        }
        return ids
    }
}
