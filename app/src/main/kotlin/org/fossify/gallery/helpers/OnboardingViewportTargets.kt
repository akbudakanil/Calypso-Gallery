package org.fossify.gallery.helpers

import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import org.fossify.gallery.helpers.OnboardingViewportFitter.FitPlan
import kotlin.math.abs
import kotlin.math.roundToInt

private const val MIN_FONT_SCALE_FACTOR = 0.90f
private const val MIN_READABLE_TEXT_SP = 11.5f
private const val TEXT_SIZE_EPSILON_PX = 0.5f
private const val LINE_SPACING_EPSILON = 0.005f

private const val MIN_CONTAINER_PAD_TOP_DP = 8f
private const val MIN_CONTAINER_PAD_BOTTOM_DP = 6f
private const val MIN_CONTAINER_PAD_H_DP = 16f

private const val MIN_ICON_BOX_SIZE_DP = 34f
private const val MIN_ICON_SIZE_DP = 17f
private const val MIN_ICON_END_MARGIN_DP = 10f

private const val MIN_EMBLEM_SIZE_DP = 62f
private const val MIN_EMBLEM_CORE_DP = 50f
private const val MIN_EMBLEM_ICON_DP = 22f
private const val MIN_BADGE_DOT_DP = 20f
private const val MIN_BADGE_ICON_DP = 10f
private const val MIN_BADGE_MARGIN_DP = 2f

internal fun onboardingDpToPx(dp: Float, density: Float): Int = (dp * density).roundToInt()

internal fun onboardingLerpInt(start: Int, end: Int, t: Float): Int = (start + (end - start) * t).roundToInt()

internal fun onboardingLerpFloat(start: Float, end: Float, t: Float): Float = start + (end - start) * t

internal fun onboardingTakeStageFraction(remainingPx: Int, budgetPx: Int): Float {
    if (remainingPx <= 0 || budgetPx <= 0) return 0f
    return (remainingPx.toFloat() / budgetPx).coerceIn(0f, 1f)
}

internal fun onboardingCreateBudgetsPx(
    density: Float,
    spacingDp: Float,
    heroDp: Float,
    horizontalDp: Float,
    typographyDp: Float,
): OnboardingViewportFitter.FitBudgetsPx {
    return OnboardingViewportFitter.FitBudgetsPx(
        onboardingDpToPx(spacingDp, density),
        onboardingDpToPx(heroDp, density),
        onboardingDpToPx(horizontalDp, density),
        onboardingDpToPx(typographyDp, density),
    )
}

internal interface OnboardingHeroTarget {
    fun apply(heroCompression: Float)
}

internal class OnboardingSpacingTargets(
    val verticalMargins: List<OnboardingVerticalMarginTarget>,
    val verticalPaddings: List<OnboardingVerticalPaddingTarget>,
    val horizontalPaddings: List<OnboardingHorizontalPaddingTarget>,
)

internal class OnboardingPaneSpec(
    private val density: Float,
    private val container: OnboardingViewBaseline,
    private val hero: OnboardingHeroTarget,
    private val spacing: OnboardingSpacingTargets,
    private val iconBoxes: List<OnboardingIconBoxTarget>,
    private val textBaselines: List<OnboardingTextBaseline>,
    private val minLineSpacingMultiplier: Float,
) {
    private val minContainerTopPx = onboardingDpToPx(MIN_CONTAINER_PAD_TOP_DP, density)
    private val minContainerBottomPx = onboardingDpToPx(MIN_CONTAINER_PAD_BOTTOM_DP, density)
    private val minContainerHorizontalPx = onboardingDpToPx(MIN_CONTAINER_PAD_H_DP, density)
    private val minIconBoxPx = onboardingDpToPx(MIN_ICON_BOX_SIZE_DP, density)
    private val minIconPx = onboardingDpToPx(MIN_ICON_SIZE_DP, density)
    private val minIconEndMarginPx = onboardingDpToPx(MIN_ICON_END_MARGIN_DP, density)

    fun applyPlan(plan: FitPlan) {
        val basePad = container.padding
        val start = onboardingLerpInt(
            basePad.start,
            minOf(basePad.start, minContainerHorizontalPx),
            plan.horizontalCompression,
        )
        val top = onboardingLerpInt(basePad.top, minOf(basePad.top, minContainerTopPx), plan.spacingCompression)
        val end = onboardingLerpInt(
            basePad.end,
            minOf(basePad.end, minContainerHorizontalPx),
            plan.horizontalCompression,
        )
        val bottom = onboardingLerpInt(
            basePad.bottom,
            minOf(basePad.bottom, minContainerBottomPx),
            plan.spacingCompression,
        )
        container.setPaddingIfChanged(start, top, end, bottom)

        hero.apply(plan.heroCompression)
        spacing.verticalMargins.forEach { it.apply(plan) }
        applyPaddings(plan)
        applyIconBoxes(plan.horizontalCompression)
        applyTypography(plan.typographyCompression)
    }

    private fun applyPaddings(plan: FitPlan) {
        val hPadByView = HashMap<View, Pair<Int, Int>>(spacing.horizontalPaddings.size)
        spacing.horizontalPaddings.forEach { t ->
            val p = t.baseline.padding
            val start = onboardingLerpInt(p.start, minOf(p.start, t.minStartPx), plan.horizontalCompression)
            val end = onboardingLerpInt(p.end, minOf(p.end, t.minEndPx), plan.horizontalCompression)
            hPadByView[t.baseline.view] = start to end
        }
        val handled = HashSet<View>(spacing.verticalPaddings.size)
        spacing.verticalPaddings.forEach { t ->
            val b = t.baseline
            val p = b.padding
            val top = onboardingLerpInt(p.top, minOf(p.top, t.minTopPx), plan.spacingCompression)
            val bottom = onboardingLerpInt(p.bottom, minOf(p.bottom, t.minBottomPx), plan.spacingCompression)
            val (start, end) = hPadByView[b.view] ?: (p.start to p.end)
            b.setPaddingIfChanged(start, top, end, bottom)
            handled.add(b.view)
        }
        spacing.horizontalPaddings.forEach { t ->
            val b = t.baseline
            if (!handled.contains(b.view)) {
                val (start, end) = hPadByView[b.view] ?: return@forEach
                b.setPaddingIfChanged(start, b.padding.top, end, b.padding.bottom)
            }
        }
    }

    private fun applyIconBoxes(horizontalCompression: Float) {
        iconBoxes.forEach { t ->
            val boxSize = onboardingLerpInt(t.box.width, minOf(t.box.width, minIconBoxPx), horizontalCompression)
            val endMargin = onboardingLerpInt(
                t.box.margins.end,
                minOf(t.box.margins.end, minIconEndMarginPx),
                horizontalCompression,
            )
            t.box.setSizeAndMarginsIfChanged(width = boxSize, height = boxSize, marginEnd = endMargin)

            val iconSize = onboardingLerpInt(t.icon.width, minOf(t.icon.width, minIconPx), horizontalCompression)
            t.icon.setSizeAndMarginsIfChanged(width = iconSize, height = iconSize)
        }
    }

    private fun applyTypography(typographyCompression: Float) {
        val scaleFactor = onboardingLerpFloat(1f, MIN_FONT_SCALE_FACTOR, typographyCompression)
        textBaselines.forEach { base ->
            val tv = base.view
            val fontScale = tv.resources.configuration.fontScale.let { if (it > 0f) it else 1f }
            val minReadablePx = MIN_READABLE_TEXT_SP * density * fontScale
            val targetPx = if (typographyCompression <= 0f) {
                base.textSizePx
            } else {
                minOf(base.textSizePx, maxOf(base.textSizePx * scaleFactor, minReadablePx))
            }
            if (abs(tv.textSize - targetPx) > TEXT_SIZE_EPSILON_PX) {
                tv.setTextSize(TypedValue.COMPLEX_UNIT_PX, targetPx)
            }

            val targetMult = onboardingLerpFloat(
                base.lineSpacingMultiplier,
                minOf(base.lineSpacingMultiplier, minLineSpacingMultiplier),
                typographyCompression,
            )
            if (abs(tv.lineSpacingMultiplier - targetMult) > LINE_SPACING_EPSILON) {
                tv.setLineSpacing(base.lineSpacingExtra, targetMult)
            }
        }
    }
}

internal data class OnboardingPaddingSnapshot(val start: Int, val top: Int, val end: Int, val bottom: Int)
internal data class OnboardingMarginSnapshot(val top: Int, val end: Int, val bottom: Int)

internal class OnboardingViewBaseline(
    val view: View,
    val padding: OnboardingPaddingSnapshot,
    val margins: OnboardingMarginSnapshot,
    val width: Int,
    val height: Int,
) {
    fun setPaddingIfChanged(start: Int, top: Int, end: Int, bottom: Int) {
        val horizontalChanged = view.paddingStart != start || view.paddingEnd != end
        val verticalChanged = view.paddingTop != top || view.paddingBottom != bottom
        if (horizontalChanged || verticalChanged) {
            view.setPaddingRelative(start, top, end, bottom)
        }
    }

    fun setSizeAndMarginsIfChanged(
        width: Int = this.width,
        height: Int = this.height,
        marginEnd: Int = margins.end,
        marginBottom: Int = margins.bottom,
    ) {
        val lp = view.layoutParams ?: return
        var changed = false
        if (lp.width != width) {
            lp.width = width
            changed = true
        }
        if (lp.height != height) {
            lp.height = height
            changed = true
        }
        if (lp is ViewGroup.MarginLayoutParams) {
            if (lp.marginEnd != marginEnd) {
                lp.marginEnd = marginEnd
                changed = true
            }
            if (lp.bottomMargin != marginBottom) {
                lp.bottomMargin = marginBottom
                changed = true
            }
        }
        if (changed) view.layoutParams = lp
    }

    fun setVerticalMarginsIfChanged(topMargin: Int, bottomMargin: Int) {
        val lp = view.layoutParams as? ViewGroup.MarginLayoutParams ?: return
        if (lp.topMargin != topMargin || lp.bottomMargin != bottomMargin) {
            lp.topMargin = topMargin
            lp.bottomMargin = bottomMargin
            view.layoutParams = lp
        }
    }

    companion object {
        fun capture(view: View): OnboardingViewBaseline {
            val lp = view.layoutParams
            val mlp = lp as? ViewGroup.MarginLayoutParams
            return OnboardingViewBaseline(
                view = view,
                padding = OnboardingPaddingSnapshot(
                    view.paddingStart,
                    view.paddingTop,
                    view.paddingEnd,
                    view.paddingBottom,
                ),
                margins = OnboardingMarginSnapshot(mlp?.topMargin ?: 0, mlp?.marginEnd ?: 0, mlp?.bottomMargin ?: 0),
                width = lp?.width ?: ViewGroup.LayoutParams.WRAP_CONTENT,
                height = lp?.height ?: ViewGroup.LayoutParams.WRAP_CONTENT,
            )
        }
    }
}

internal class OnboardingTextBaseline(
    val view: TextView,
    val textSizePx: Float,
    val lineSpacingExtra: Float,
    val lineSpacingMultiplier: Float,
) {
    companion object {
        fun capture(tv: TextView) = OnboardingTextBaseline(
            tv,
            tv.textSize,
            tv.lineSpacingExtra,
            tv.lineSpacingMultiplier,
        )
    }
}

internal class OnboardingHeroLogoTarget(
    private val baseline: OnboardingViewBaseline,
    private val minWidthPx: Int,
    private val minHeightPx: Int,
) : OnboardingHeroTarget {
    override fun apply(heroCompression: Float) {
        val w = onboardingLerpInt(baseline.width, minOf(baseline.width, minWidthPx), heroCompression)
        val h = onboardingLerpInt(baseline.height, minOf(baseline.height, minHeightPx), heroCompression)
        baseline.setSizeAndMarginsIfChanged(width = w, height = h)
    }
}

internal class OnboardingEmblemViews(
    val container: OnboardingViewBaseline,
    val halo: OnboardingViewBaseline,
    val core: OnboardingViewBaseline,
    val icon: OnboardingViewBaseline,
    val badgeDot: OnboardingViewBaseline,
    val badgeIcon: OnboardingViewBaseline,
)

internal class OnboardingEmblemTarget(
    private val views: OnboardingEmblemViews,
    density: Float,
) : OnboardingHeroTarget {
    private val minEmblemPx = onboardingDpToPx(MIN_EMBLEM_SIZE_DP, density)
    private val minCorePx = onboardingDpToPx(MIN_EMBLEM_CORE_DP, density)
    private val minIconPx = onboardingDpToPx(MIN_EMBLEM_ICON_DP, density)
    private val minBadgeDotPx = onboardingDpToPx(MIN_BADGE_DOT_DP, density)
    private val minBadgeIconPx = onboardingDpToPx(MIN_BADGE_ICON_DP, density)
    private val minBadgeMarginPx = onboardingDpToPx(MIN_BADGE_MARGIN_DP, density)

    override fun apply(heroCompression: Float) {
        val emblemSize = onboardingLerpInt(
            views.container.width,
            minOf(views.container.width, minEmblemPx),
            heroCompression,
        )
        val coreSize = onboardingLerpInt(views.core.width, minOf(views.core.width, minCorePx), heroCompression)
        val iconSize = onboardingLerpInt(views.icon.width, minOf(views.icon.width, minIconPx), heroCompression)
        val dotSize = onboardingLerpInt(
            views.badgeDot.width,
            minOf(views.badgeDot.width, minBadgeDotPx),
            heroCompression,
        )
        val dotIconSize = onboardingLerpInt(
            views.badgeIcon.width,
            minOf(views.badgeIcon.width, minBadgeIconPx),
            heroCompression,
        )
        val badgeEnd = onboardingLerpInt(
            views.badgeDot.margins.end,
            minOf(views.badgeDot.margins.end, minBadgeMarginPx),
            heroCompression,
        )
        val badgeBottom = onboardingLerpInt(
            views.badgeDot.margins.bottom,
            minOf(views.badgeDot.margins.bottom, minBadgeMarginPx),
            heroCompression,
        )

        views.container.setSizeAndMarginsIfChanged(width = emblemSize, height = emblemSize)
        views.halo.setSizeAndMarginsIfChanged(width = emblemSize, height = emblemSize)
        views.core.setSizeAndMarginsIfChanged(width = coreSize, height = coreSize)
        views.icon.setSizeAndMarginsIfChanged(width = iconSize, height = iconSize)
        views.badgeDot.setSizeAndMarginsIfChanged(
            width = dotSize,
            height = dotSize,
            marginEnd = badgeEnd,
            marginBottom = badgeBottom,
        )
        views.badgeIcon.setSizeAndMarginsIfChanged(width = dotIconSize, height = dotIconSize)
    }
}

internal class OnboardingVerticalMarginTarget(
    private val baseline: OnboardingViewBaseline,
    private val minTopPx: Int? = null,
    private val minBottomPx: Int? = null,
    private val tallExtraTopPx: Int = 0,
    private val tallExtraBottomPx: Int = 0,
) {
    fun apply(plan: FitPlan) {
        val top = when {
            plan.tallViewportExpansion > 0f && tallExtraTopPx > 0 ->
                baseline.margins.top + onboardingLerpInt(0, tallExtraTopPx, plan.tallViewportExpansion)
            minTopPx != null ->
                onboardingLerpInt(baseline.margins.top, minOf(baseline.margins.top, minTopPx), plan.spacingCompression)
            else -> baseline.margins.top
        }
        val bottom = when {
            plan.tallViewportExpansion > 0f && tallExtraBottomPx > 0 ->
                baseline.margins.bottom + onboardingLerpInt(0, tallExtraBottomPx, plan.tallViewportExpansion)
            minBottomPx != null ->
                onboardingLerpInt(
                    baseline.margins.bottom,
                    minOf(baseline.margins.bottom, minBottomPx),
                    plan.spacingCompression,
                )
            else -> baseline.margins.bottom
        }
        baseline.setVerticalMarginsIfChanged(top, bottom)
    }
}

internal class OnboardingVerticalPaddingTarget(
    val baseline: OnboardingViewBaseline,
    val minTopPx: Int,
    val minBottomPx: Int,
)

internal class OnboardingHorizontalPaddingTarget(
    val baseline: OnboardingViewBaseline,
    val minStartPx: Int,
    val minEndPx: Int,
)

internal class OnboardingIconBoxTarget(
    val box: OnboardingViewBaseline,
    val icon: OnboardingViewBaseline,
)
