package org.fossify.gallery.helpers

import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.fossify.gallery.databinding.LayoutOnboardingAllFilesBinding
import org.fossify.gallery.databinding.LayoutOnboardingMediaPermissionBinding
import org.fossify.gallery.databinding.LayoutOnboardingWelcomeBinding
import java.util.WeakHashMap

/**
 * Elastic, staged portrait viewport fitter for the 3 Calypso onboarding screens.
 *
 * Screens that already fit within the available ScrollView viewport keep their exact
 * baseline dimensions (zero unnecessary shrinkage). Only when content genuinely overflows
 * does the fitter compress in 4 ordered stages, stopping as soon as the content fits:
 *  1. Vertical whitespace (container, card, and section gaps)
 *  2. Hero graphic (animated logo or emblem)
 *  3. Horizontal text width recovery (outer/card horizontal padding & icon box size)
 *  4. Line spacing and bounded font scaling down to the readability floor
 */
object OnboardingViewportFitter {

    private const val TABLET_MIN_SMALLEST_WIDTH_DP = 600
    private const val TALL_EXPANSION_START_SPARE_RATIO = 0.18f
    private const val TALL_EXPANSION_FULL_SPARE_RATIO = 0.34f
    private const val TALL_EXTRA_GAP_DP = 4f
    private const val STAGE_HORIZONTAL_INITIAL_STEP = 0.5f

    private const val WELCOME_MIN_LINE_SPACING_MULT = 1.12f
    private const val OTHER_MIN_LINE_SPACING_MULT = 1.14f

    private const val MIN_LOGO_WIDTH_DP = 154f
    private const val MIN_LOGO_HEIGHT_DP = 80f
    private const val MIN_LOGO_BOTTOM_MARGIN_DP = 4f
    private const val MIN_MOTTO_TOP_MARGIN_DP = 2f
    private const val MIN_MOTTO_BOTTOM_MARGIN_DP = 8f

    private const val MIN_CARD_PAD_V_DP = 8f
    private const val MIN_CARD_PAD_H_DP = 12f
    private const val MIN_CARD_GAP_DP = 6f
    private const val MIN_EMBLEM_BOTTOM_MARGIN_DP = 6f

    private const val MIN_AF_DESC_TOP_MARGIN_DP = 2f
    private const val MIN_AF_DESC_BOTTOM_MARGIN_DP = 8f

    private const val MIN_MEDIA_DESC_TOP_MARGIN_DP = 2f
    private const val MIN_MEDIA_DESC_BOTTOM_MARGIN_DP = 10f
    private const val MIN_STEPS_CARD_PAD_TOP_DP = 10f
    private const val MIN_STEPS_CARD_PAD_BOTTOM_DP = 6f
    private const val MIN_STEPS_CARD_PAD_H_DP = 14f
    private const val MIN_STEPS_HEADER_BOTTOM_MARGIN_DP = 4f
    private const val MIN_STEP_ROW_PAD_V_DP = 6f
    private const val MIN_MEDIA_HINT_TOP_MARGIN_DP = 8f

    private const val WELCOME_SPACING_BUDGET_DP = 74f
    private const val WELCOME_HERO_BUDGET_DP = 30f
    private const val WELCOME_HORIZONTAL_BUDGET_DP = 32f
    private const val WELCOME_TYPOGRAPHY_BUDGET_DP = 48f

    private const val ALL_FILES_SPACING_BUDGET_DP = 98f
    private const val ALL_FILES_HERO_BUDGET_DP = 24f
    private const val ALL_FILES_HORIZONTAL_BUDGET_DP = 32f
    private const val ALL_FILES_TYPOGRAPHY_BUDGET_DP = 48f

    private const val MEDIA_SPACING_BUDGET_DP = 106f
    private const val MEDIA_HERO_BUDGET_DP = 24f
    private const val MEDIA_HORIZONTAL_BUDGET_DP = 24f
    private const val MEDIA_TYPOGRAPHY_BUDGET_DP = 40f

    private val attachedControllers = WeakHashMap<ScrollView, AttachedController>()

    internal data class FitBudgetsPx(
        val spacingBudgetPx: Int,
        val heroBudgetPx: Int,
        val horizontalBudgetPx: Int,
        val typographyBudgetPx: Int,
    )

    internal data class FitPlan(
        val spacingCompression: Float = 0f,
        val heroCompression: Float = 0f,
        val horizontalCompression: Float = 0f,
        val typographyCompression: Float = 0f,
        val tallViewportExpansion: Float = 0f,
    ) {
        val isCompressed: Boolean
            get() = spacingCompression > 0f ||
                heroCompression > 0f ||
                horizontalCompression > 0f ||
                typographyCompression > 0f
    }

    internal fun shouldCompactOnboardingViewport(contentHeightPx: Int, availableHeightPx: Int): Boolean {
        return availableHeightPx > 0 && contentHeightPx > availableHeightPx
    }

    internal fun computeFitPlan(naturalHeightPx: Int, availableHeightPx: Int, budgets: FitBudgetsPx): FitPlan {
        if (availableHeightPx <= 0 || naturalHeightPx <= 0) return FitPlan()
        if (naturalHeightPx <= availableHeightPx) {
            val spareRatio = (availableHeightPx - naturalHeightPx).toFloat() / availableHeightPx
            val tallRange = TALL_EXPANSION_FULL_SPARE_RATIO - TALL_EXPANSION_START_SPARE_RATIO
            val tallExpansion = if (spareRatio > TALL_EXPANSION_START_SPARE_RATIO && tallRange > 0f) {
                ((spareRatio - TALL_EXPANSION_START_SPARE_RATIO) / tallRange).coerceIn(0f, 1f)
            } else {
                0f
            }
            return FitPlan(tallViewportExpansion = tallExpansion)
        }

        var remaining = naturalHeightPx - availableHeightPx
        val stage1 = onboardingTakeStageFraction(remaining, budgets.spacingBudgetPx)
        remaining = (remaining - budgets.spacingBudgetPx.coerceAtLeast(0)).coerceAtLeast(0)

        val stage2 = onboardingTakeStageFraction(remaining, budgets.heroBudgetPx)
        remaining = (remaining - budgets.heroBudgetPx.coerceAtLeast(0)).coerceAtLeast(0)

        val stage3 = onboardingTakeStageFraction(remaining, budgets.horizontalBudgetPx)
        remaining = (remaining - budgets.horizontalBudgetPx.coerceAtLeast(0)).coerceAtLeast(0)

        val stage4 = onboardingTakeStageFraction(remaining, budgets.typographyBudgetPx)
        return FitPlan(stage1, stage2, stage3, stage4)
    }

    fun attachWelcome(binding: LayoutOnboardingWelcomeBinding) {
        attachController(binding.onboardingWelcomeScroll) { contentChild, density ->
            val budgets = onboardingCreateBudgetsPx(
                density,
                WELCOME_SPACING_BUDGET_DP,
                WELCOME_HERO_BUDGET_DP,
                WELCOME_HORIZONTAL_BUDGET_DP,
                WELCOME_TYPOGRAPHY_BUDGET_DP,
            )
            val spec = buildWelcomeSpec(binding, contentChild, density)
            AttachedController(binding.onboardingWelcomeScroll, contentChild, budgets, spec)
        }
    }

    fun attachAllFiles(binding: LayoutOnboardingAllFilesBinding) {
        attachController(binding.onboardingAllFilesScroll) { contentChild, density ->
            val budgets = onboardingCreateBudgetsPx(
                density,
                ALL_FILES_SPACING_BUDGET_DP,
                ALL_FILES_HERO_BUDGET_DP,
                ALL_FILES_HORIZONTAL_BUDGET_DP,
                ALL_FILES_TYPOGRAPHY_BUDGET_DP,
            )
            val spec = buildAllFilesSpec(binding, contentChild, density)
            AttachedController(binding.onboardingAllFilesScroll, contentChild, budgets, spec)
        }
    }

    fun attachMediaPermission(binding: LayoutOnboardingMediaPermissionBinding) {
        attachController(binding.onboardingMediaScroll) { contentChild, density ->
            val budgets = onboardingCreateBudgetsPx(
                density,
                MEDIA_SPACING_BUDGET_DP,
                MEDIA_HERO_BUDGET_DP,
                MEDIA_HORIZONTAL_BUDGET_DP,
                MEDIA_TYPOGRAPHY_BUDGET_DP,
            )
            val spec = buildMediaSpec(binding, contentChild, density)
            AttachedController(binding.onboardingMediaScroll, contentChild, budgets, spec)
        }
    }

    private fun attachController(scrollView: ScrollView, factory: (LinearLayout, Float) -> AttachedController) {
        if (scrollView.resources.configuration.smallestScreenWidthDp >= TABLET_MIN_SMALLEST_WIDTH_DP) return
        val contentChild = scrollView.getChildAt(0) as? LinearLayout ?: return
        if (contentChild.orientation != LinearLayout.VERTICAL) return

        val existing = attachedControllers[scrollView]
        if (existing != null) {
            existing.fitIfLaidOut()
            return
        }

        val controller = factory(contentChild, scrollView.resources.displayMetrics.density)
        attachedControllers[scrollView] = controller
        scrollView.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> controller.fitIfLaidOut() }
        controller.fitIfLaidOut()
    }

    private fun buildWelcomeSpec(
        binding: LayoutOnboardingWelcomeBinding,
        contentChild: View,
        density: Float,
    ): OnboardingPaneSpec {
        val tallGapPx = onboardingDpToPx(TALL_EXTRA_GAP_DP, density)
        val cards = listOf(
            binding.onboardingCardOffline,
            binding.onboardingCardVault,
            binding.onboardingCardAlbums,
        ).map { OnboardingViewBaseline.capture(it) }
        val heroLogoBaseline = OnboardingViewBaseline.capture(binding.onboardingHeroLogo)
        val headerMargins = listOf(
            OnboardingVerticalMarginTarget(
                heroLogoBaseline,
                minBottomPx = onboardingDpToPx(MIN_LOGO_BOTTOM_MARGIN_DP, density),
                tallExtraBottomPx = tallGapPx,
            ),
            OnboardingVerticalMarginTarget(
                OnboardingViewBaseline.capture(binding.onboardingWelcomeMotto),
                minTopPx = onboardingDpToPx(MIN_MOTTO_TOP_MARGIN_DP, density),
                minBottomPx = onboardingDpToPx(MIN_MOTTO_BOTTOM_MARGIN_DP, density),
                tallExtraBottomPx = tallGapPx,
            ),
        )
        val iconBoxes = listOf(
            OnboardingIconBoxTarget(
                OnboardingViewBaseline.capture(binding.onboardingIconBoxOffline),
                OnboardingViewBaseline.capture(binding.onboardingIconOffline),
            ),
            OnboardingIconBoxTarget(
                OnboardingViewBaseline.capture(binding.onboardingIconBoxVault),
                OnboardingViewBaseline.capture(binding.onboardingIconVault),
            ),
            OnboardingIconBoxTarget(
                OnboardingViewBaseline.capture(binding.onboardingIconBoxAlbums),
                OnboardingViewBaseline.capture(binding.onboardingIconAlbums),
            ),
        )
        val texts = listOf(
            binding.onboardingWelcomeTitle,
            binding.onboardingWelcomeMotto,
            binding.onboardingOfflineTitle,
            binding.onboardingOfflineDesc,
            binding.onboardingVaultTitle,
            binding.onboardingVaultDesc,
            binding.onboardingAlbumsTitle,
            binding.onboardingAlbumsDesc,
        )
        val hero = OnboardingHeroLogoTarget(
            heroLogoBaseline,
            onboardingDpToPx(MIN_LOGO_WIDTH_DP, density),
            onboardingDpToPx(MIN_LOGO_HEIGHT_DP, density),
        )
        return buildCardPaneSpec(
            density = density,
            container = OnboardingViewBaseline.capture(contentChild),
            hero = hero,
            headerMargins = headerMargins,
            cards = cards,
            iconBoxes = iconBoxes,
            textViews = texts,
            minLineSpacingMultiplier = WELCOME_MIN_LINE_SPACING_MULT,
        )
    }

    private fun buildAllFilesSpec(
        binding: LayoutOnboardingAllFilesBinding,
        contentChild: View,
        density: Float,
    ): OnboardingPaneSpec {
        val tallGapPx = onboardingDpToPx(TALL_EXTRA_GAP_DP, density)
        val cards = listOf(
            binding.onboardingAfCardVault,
            binding.onboardingAfCardBackup,
            binding.onboardingAfCardOffline,
        ).map { OnboardingViewBaseline.capture(it) }
        val emblemBaseline = OnboardingViewBaseline.capture(binding.onboardingAllFilesEmblem)
        val headerMargins = listOf(
            OnboardingVerticalMarginTarget(
                emblemBaseline,
                minBottomPx = onboardingDpToPx(MIN_EMBLEM_BOTTOM_MARGIN_DP, density),
                tallExtraBottomPx = tallGapPx,
            ),
            OnboardingVerticalMarginTarget(
                OnboardingViewBaseline.capture(binding.onboardingAllFilesDesc),
                minTopPx = onboardingDpToPx(MIN_AF_DESC_TOP_MARGIN_DP, density),
                minBottomPx = onboardingDpToPx(MIN_AF_DESC_BOTTOM_MARGIN_DP, density),
                tallExtraBottomPx = tallGapPx,
            ),
        )
        val emblemViews = OnboardingEmblemViews(
            container = emblemBaseline,
            halo = OnboardingViewBaseline.capture(binding.onboardingAllFilesHalo),
            core = OnboardingViewBaseline.capture(binding.onboardingAllFilesEmblemCore),
            icon = OnboardingViewBaseline.capture(binding.onboardingAllFilesEmblemIcon),
            badgeDot = OnboardingViewBaseline.capture(binding.onboardingAllFilesBadgeDot),
            badgeIcon = OnboardingViewBaseline.capture(binding.onboardingAllFilesBadgeIcon),
        )
        val iconBoxes = listOf(
            OnboardingIconBoxTarget(
                OnboardingViewBaseline.capture(binding.onboardingAfIconBoxVault),
                OnboardingViewBaseline.capture(binding.onboardingAfIconVault),
            ),
            OnboardingIconBoxTarget(
                OnboardingViewBaseline.capture(binding.onboardingAfIconBoxBackup),
                OnboardingViewBaseline.capture(binding.onboardingAfIconBackup),
            ),
            OnboardingIconBoxTarget(
                OnboardingViewBaseline.capture(binding.onboardingAfIconBoxOffline),
                OnboardingViewBaseline.capture(binding.onboardingAfIconOffline),
            ),
        )
        val texts = listOf(
            binding.onboardingAllFilesTitle,
            binding.onboardingAllFilesDesc,
            binding.onboardingAfVaultTitle,
            binding.onboardingAfVaultDesc,
            binding.onboardingAfBackupTitle,
            binding.onboardingAfBackupDesc,
            binding.onboardingAfOfflineTitle,
            binding.onboardingAfOfflineDesc,
        )
        return buildCardPaneSpec(
            density = density,
            container = OnboardingViewBaseline.capture(contentChild),
            hero = OnboardingEmblemTarget(emblemViews, density),
            headerMargins = headerMargins,
            cards = cards,
            iconBoxes = iconBoxes,
            textViews = texts,
            minLineSpacingMultiplier = OTHER_MIN_LINE_SPACING_MULT,
        )
    }

    private fun buildCardPaneSpec(
        density: Float,
        container: OnboardingViewBaseline,
        hero: OnboardingHeroTarget,
        headerMargins: List<OnboardingVerticalMarginTarget>,
        cards: List<OnboardingViewBaseline>,
        iconBoxes: List<OnboardingIconBoxTarget>,
        textViews: List<TextView>,
        minLineSpacingMultiplier: Float,
    ): OnboardingPaneSpec {
        val tallGapPx = onboardingDpToPx(TALL_EXTRA_GAP_DP, density)
        val cardGapPx = onboardingDpToPx(MIN_CARD_GAP_DP, density)
        val cardPadVPx = onboardingDpToPx(MIN_CARD_PAD_V_DP, density)
        val cardPadHPx = onboardingDpToPx(MIN_CARD_PAD_H_DP, density)
        val margins = headerMargins + listOf(
            OnboardingVerticalMarginTarget(cards[0], minBottomPx = cardGapPx, tallExtraBottomPx = tallGapPx),
            OnboardingVerticalMarginTarget(cards[1], minBottomPx = cardGapPx, tallExtraBottomPx = tallGapPx),
        )
        val spacing = OnboardingSpacingTargets(
            verticalMargins = margins,
            verticalPaddings = cards.map { OnboardingVerticalPaddingTarget(it, cardPadVPx, cardPadVPx) },
            horizontalPaddings = cards.map { OnboardingHorizontalPaddingTarget(it, cardPadHPx, cardPadHPx) },
        )
        return OnboardingPaneSpec(
            density = density,
            container = container,
            hero = hero,
            spacing = spacing,
            iconBoxes = iconBoxes,
            textBaselines = textViews.map { OnboardingTextBaseline.capture(it) },
            minLineSpacingMultiplier = minLineSpacingMultiplier,
        )
    }

    private fun buildMediaSpec(
        binding: LayoutOnboardingMediaPermissionBinding,
        contentChild: View,
        density: Float,
    ): OnboardingPaneSpec {
        val tallGapPx = onboardingDpToPx(TALL_EXTRA_GAP_DP, density)
        val stepsCardBaseline = OnboardingViewBaseline.capture(binding.onboardingMediaStepsCard)
        val stepRows = mutableListOf<OnboardingVerticalPaddingTarget>()
        for (i in 0 until binding.onboardingMediaStepsCard.childCount) {
            val child = binding.onboardingMediaStepsCard.getChildAt(i)
            if (child is LinearLayout) {
                val padPx = onboardingDpToPx(MIN_STEP_ROW_PAD_V_DP, density)
                stepRows.add(OnboardingVerticalPaddingTarget(OnboardingViewBaseline.capture(child), padPx, padPx))
            }
        }
        val emblemBaseline = OnboardingViewBaseline.capture(binding.onboardingMediaEmblem)
        val emblemViews = OnboardingEmblemViews(
            container = emblemBaseline,
            halo = OnboardingViewBaseline.capture(binding.onboardingMediaHalo),
            core = OnboardingViewBaseline.capture(binding.onboardingMediaEmblemCore),
            icon = OnboardingViewBaseline.capture(binding.onboardingMediaEmblemIcon),
            badgeDot = OnboardingViewBaseline.capture(binding.onboardingMediaBadgeDot),
            badgeIcon = OnboardingViewBaseline.capture(binding.onboardingMediaBadgeIcon),
        )
        val spacing = OnboardingSpacingTargets(
            verticalMargins = listOf(
                OnboardingVerticalMarginTarget(
                    emblemBaseline,
                    minBottomPx = onboardingDpToPx(MIN_EMBLEM_BOTTOM_MARGIN_DP, density),
                    tallExtraBottomPx = tallGapPx,
                ),
                OnboardingVerticalMarginTarget(
                    OnboardingViewBaseline.capture(binding.onboardingMediaDesc),
                    minTopPx = onboardingDpToPx(MIN_MEDIA_DESC_TOP_MARGIN_DP, density),
                    minBottomPx = onboardingDpToPx(MIN_MEDIA_DESC_BOTTOM_MARGIN_DP, density),
                    tallExtraBottomPx = tallGapPx,
                ),
                OnboardingVerticalMarginTarget(
                    OnboardingViewBaseline.capture(binding.onboardingMediaStepsHeader),
                    minBottomPx = onboardingDpToPx(MIN_STEPS_HEADER_BOTTOM_MARGIN_DP, density),
                ),
                OnboardingVerticalMarginTarget(
                    OnboardingViewBaseline.capture(binding.onboardingMediaHint),
                    minTopPx = onboardingDpToPx(MIN_MEDIA_HINT_TOP_MARGIN_DP, density),
                    tallExtraTopPx = tallGapPx,
                ),
            ),
            verticalPaddings = listOf(
                OnboardingVerticalPaddingTarget(
                    stepsCardBaseline,
                    onboardingDpToPx(MIN_STEPS_CARD_PAD_TOP_DP, density),
                    onboardingDpToPx(MIN_STEPS_CARD_PAD_BOTTOM_DP, density),
                ),
            ) + stepRows,
            horizontalPaddings = listOf(
                OnboardingHorizontalPaddingTarget(
                    stepsCardBaseline,
                    onboardingDpToPx(MIN_STEPS_CARD_PAD_H_DP, density),
                    onboardingDpToPx(MIN_STEPS_CARD_PAD_H_DP, density),
                ),
            ),
        )
        val texts = listOf(
            binding.onboardingMediaTitle,
            binding.onboardingMediaDesc,
            binding.onboardingStepLabel1,
            binding.onboardingStepLabel2,
            binding.onboardingStepLabel3,
            binding.onboardingStepLabel4,
            binding.onboardingMediaHint,
        ).map { OnboardingTextBaseline.capture(it) }
        return OnboardingPaneSpec(
            density = density,
            container = OnboardingViewBaseline.capture(contentChild),
            hero = OnboardingEmblemTarget(emblemViews, density),
            spacing = spacing,
            iconBoxes = emptyList(),
            textBaselines = texts,
            minLineSpacingMultiplier = OTHER_MIN_LINE_SPACING_MULT,
        )
    }

    private class AttachedController(
        private val scrollView: ScrollView,
        private val contentChild: LinearLayout,
        private val budgets: FitBudgetsPx,
        private val paneSpec: OnboardingPaneSpec,
    ) {
        private var lastAvailableWidth = -1
        private var lastAvailableHeight = -1
        private var lastAppliedPlan: FitPlan? = null

        fun fitIfLaidOut() {
            val availableWidth = scrollView.width - scrollView.paddingLeft - scrollView.paddingRight
            val availableHeight = scrollView.height - scrollView.paddingTop - scrollView.paddingBottom
            if (availableWidth <= 0 || availableHeight <= 0) return
            if (availableWidth == lastAvailableWidth && availableHeight == lastAvailableHeight) return

            lastAvailableWidth = availableWidth
            lastAvailableHeight = availableHeight

            val targetPlan = solveBestFitPlan(availableWidth, availableHeight)
            val changed = lastAppliedPlan != targetPlan
            paneSpec.applyPlan(targetPlan)
            lastAppliedPlan = targetPlan
            if (changed) contentChild.requestLayout()
        }

        private fun solveBestFitPlan(availableWidth: Int, availableHeight: Int): FitPlan {
            val baselineHeight = measurePlanHeight(FitPlan(), availableWidth)
            if (baselineHeight <= availableHeight) {
                val tallCandidate = computeFitPlan(baselineHeight, availableHeight, budgets)
                val fitsTall = tallCandidate.tallViewportExpansion > 0f &&
                    measurePlanHeight(tallCandidate, availableWidth) <= availableHeight
                return if (fitsTall) tallCandidate else FitPlan()
            }

            val s1 = onboardingTakeStageFraction(baselineHeight - availableHeight, budgets.spacingBudgetPx)
            val s1Plan = FitPlan(spacingCompression = s1)
            val afterS1 = measurePlanHeight(s1Plan, availableWidth)
            var resolvedPlan: FitPlan? = if (afterS1 <= availableHeight) s1Plan else null
            var heightForStage2 = afterS1
            if (resolvedPlan == null && s1 < 1f) {
                val s1Full = FitPlan(spacingCompression = 1f)
                heightForStage2 = measurePlanHeight(s1Full, availableWidth)
                if (heightForStage2 <= availableHeight) {
                    resolvedPlan = s1Full
                }
            }
            return resolvedPlan ?: continueFromStage2(heightForStage2, availableWidth, availableHeight)
        }

        private fun continueFromStage2(heightAfterS1: Int, availableWidth: Int, availableHeight: Int): FitPlan {
            val s2 = onboardingTakeStageFraction(heightAfterS1 - availableHeight, budgets.heroBudgetPx)
            val s2Plan = FitPlan(spacingCompression = 1f, heroCompression = s2)
            val afterS2 = measurePlanHeight(s2Plan, availableWidth)
            if (afterS2 <= availableHeight) return s2Plan
            val s2Full = FitPlan(spacingCompression = 1f, heroCompression = 1f)
            if (s2 < 1f && measurePlanHeight(s2Full, availableWidth) <= availableHeight) return s2Full
            return continueFromStage3(availableWidth, availableHeight)
        }

        private fun continueFromStage3(availableWidth: Int, availableHeight: Int): FitPlan {
            val halfHPlan = FitPlan(
                spacingCompression = 1f,
                heroCompression = 1f,
                horizontalCompression = STAGE_HORIZONTAL_INITIAL_STEP,
            )
            if (measurePlanHeight(halfHPlan, availableWidth) <= availableHeight) return halfHPlan

            val fullHPlan = FitPlan(spacingCompression = 1f, heroCompression = 1f, horizontalCompression = 1f)
            val afterFullH = measurePlanHeight(fullHPlan, availableWidth)
            if (afterFullH <= availableHeight) return fullHPlan

            val s4 = onboardingTakeStageFraction(afterFullH - availableHeight, budgets.typographyBudgetPx)
            val s4Plan = FitPlan(
                spacingCompression = 1f,
                heroCompression = 1f,
                horizontalCompression = 1f,
                typographyCompression = s4,
            )
            if (measurePlanHeight(s4Plan, availableWidth) <= availableHeight || s4 >= 1f) return s4Plan
            return FitPlan(
                spacingCompression = 1f,
                heroCompression = 1f,
                horizontalCompression = 1f,
                typographyCompression = 1f,
            )
        }

        private fun measurePlanHeight(plan: FitPlan, availableWidth: Int): Int {
            paneSpec.applyPlan(plan)
            val previousWidth = contentChild.measuredWidth
            val previousHeight = contentChild.measuredHeight
            contentChild.measure(
                View.MeasureSpec.makeMeasureSpec(availableWidth, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
            )
            val measured = contentChild.measuredHeight
            if (previousWidth > 0 && previousHeight > 0) {
                contentChild.measure(
                    View.MeasureSpec.makeMeasureSpec(previousWidth, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(previousHeight, View.MeasureSpec.EXACTLY),
                )
            }
            return measured
        }
    }
}
