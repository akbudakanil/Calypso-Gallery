package org.fossify.gallery.views

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.View
import androidx.core.graphics.ColorUtils
import org.fossify.gallery.helpers.AppearancePalette

private const val HALF = 0.5f
private const val BASELINE_WIDTH_DP = 286f
private const val BASELINE_HEIGHT_DP = 236f
private const val CARD_GAP_DP = 10f
private const val CARD_RADIUS_DP = 15f
private const val CARD_PAD_H_DP = 10f
private const val CARD_PAD_V_DP = 11f
private const val STROKE_NORMAL_DP = 1f
private const val STROKE_ACTIVE_DP = 1.5f

private const val HEADER_H_DP = 16f
private const val HEADER_BAR_H_DP = 6f
private const val HEADER_BAR_W_FRAC = 0.56f
private const val HEADER_GAP_DP = 8f

private const val SEARCH_H_DP = 16f
private const val SEARCH_GAP_DP = 7f
private const val SEARCH_ICON_R_DP = 2.6f
private const val SEARCH_BAR_W_FRAC = 0.44f
private const val SEARCH_BAR_H_DP = 4f
private const val SEARCH_ICON_OFFSET_DP = 9f
private const val SEARCH_ICON_TAIL_DP = 2f
private const val SEARCH_BAR_OFFSET_DP = 17f

private const val LIST_ITEMS = 4
private const val FOOTER_H_DP = 16f

// Right card reserves a taller bottom strip so its "+" footer row sits centered in
// that strip, slightly below the left card's row, instead of being pinned to the
// left row's height right under the thumbnail tiles.
private const val RIGHT_FOOTER_H_DP = 28f
private const val ROW_LABEL_H_DP = 5.5f
private const val ROW_COUNT_TEXT_SP = 8.5f
private const val ROW_TEXT_OFFSET_DP = 4f
private const val ROW_COUNT_INSET_DP = 5.5f
private const val PLUS_ICON_SIZE_DP = 6.5f
private const val PLUS_STROKE_DP = 1.3f

private const val GRID_COLS = 2
private const val GRID_GAP_DP = 6f
private const val TILE_RADIUS_DP = 8f
private const val TILE_PAD_DP = 3f
private const val TILE_META_H_DP = 14f
private const val TILE_META_PAD_H_DP = 6f
private const val TILE_LABEL_H_DP = 4f
private const val TILE_LABEL_W_FRAC = 0.48f
private const val TILE_COUNT_TEXT_SP = 7.5f
private const val ART_RADIUS_DP = 5.5f

private const val BLEND_CARD_LIGHT = 0.045f
private const val BLEND_CARD_DARK = 0.06f
private const val ALPHA_DIVIDER = 30
private const val ALPHA_SKELETON_PRIMARY = 150
private const val ALPHA_SKELETON_MUTED = 82
private const val ALPHA_SECONDARY_TEXT = 185

private const val ROW_WIDTH_FRAC_0 = 0.56f
private const val ROW_WIDTH_FRAC_1 = 0.44f
private const val ROW_WIDTH_FRAC_2 = 0.50f
private const val ROW_WIDTH_FRAC_3 = 0.38f

private val ALBUM_COUNTS = listOf("12", "8", "24", "5")
private val LIST_WIDTH_FRACS = listOf(
    ROW_WIDTH_FRAC_0,
    ROW_WIDTH_FRAC_1,
    ROW_WIDTH_FRAC_2,
    ROW_WIDTH_FRAC_3,
)
private val THUMB_KINDS = listOf(
    MonochromeThumbKind.MOUNTAIN,
    MonochromeThumbKind.DOCUMENT,
    MonochromeThumbKind.HORIZON,
    MonochromeThumbKind.PORTRAIT,
)

/**
 * Side-by-side static monochrome comparison preview shown when enabling album thumbnails during
 * encryption: text-only album list (left, default OFF) vs. search + 2x2 cover grid (right, ON).
 */
class VaultEncryptThumbnailsPreviewView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    private var palette: AppearancePalette = AppearancePalette.DARK
    private var cardBgColor = Color.DKGRAY
    private var tileArtBgColor = Color.BLACK
    private var dividerColor = Color.GRAY

    private val cardRect = RectF()
    private val workRect = RectF()
    private val artRect = RectF()
    private val vectorPath = Path()

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }

    fun applyPalette(newPalette: AppearancePalette) {
        palette = newPalette
        val isLight = AppearancePalette.isLightBackground(newPalette.background)
        cardBgColor = ColorUtils.blendARGB(
            newPalette.surface,
            newPalette.text,
            if (isLight) BLEND_CARD_LIGHT else BLEND_CARD_DARK,
        )
        tileArtBgColor = newPalette.background
        dividerColor = ColorUtils.setAlphaComponent(newPalette.text, ALPHA_DIVIDER)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val density = resources.displayMetrics.density
        val scale = minOf(
            w / (BASELINE_WIDTH_DP * density),
            h / (BASELINE_HEIGHT_DP * density),
        ).coerceAtLeast(1f)
        fun dp(v: Float) = v * density * scale

        val gap = dp(CARD_GAP_DP)
        val cardW = (w - gap) * HALF

        drawCardFrame(0f, cardW, h, isActive = false, ::dp, canvas)
        drawLeftTextListCard(0f, cardW, h, ::dp, canvas)

        val rightLeft = cardW + gap
        drawCardFrame(rightLeft, cardW, h, isActive = true, ::dp, canvas)
        drawRightThumbGridCard(rightLeft, cardW, h, ::dp, canvas)
    }

    private fun drawCardFrame(
        left: Float,
        cardW: Float,
        cardH: Float,
        isActive: Boolean,
        dp: (Float) -> Float,
        canvas: Canvas,
    ) {
        val strokePx = dp(if (isActive) STROKE_ACTIVE_DP else STROKE_NORMAL_DP).coerceAtLeast(1f)
        val halfStroke = strokePx * HALF
        val radius = dp(CARD_RADIUS_DP)
        cardRect.set(left + halfStroke, halfStroke, left + cardW - halfStroke, cardH - halfStroke)
        fillPaint.color = cardBgColor
        canvas.drawRoundRect(cardRect, radius, radius, fillPaint)
        strokePaint.strokeWidth = strokePx
        strokePaint.color = if (isActive) palette.primary else palette.border
        canvas.drawRoundRect(cardRect, radius, radius, strokePaint)
    }

    private fun drawCardHeader(
        contentLeft: Float,
        contentRight: Float,
        top: Float,
        dp: (Float) -> Float,
        canvas: Canvas,
    ) {
        val headerH = dp(HEADER_H_DP)
        val centerY = top + headerH * HALF
        val barH = dp(HEADER_BAR_H_DP)
        val barW = (contentRight - contentLeft) * HEADER_BAR_W_FRAC
        workRect.set(contentLeft, centerY - barH * HALF, contentLeft + barW, centerY + barH * HALF)
        fillPaint.color = ColorUtils.setAlphaComponent(palette.text, ALPHA_SKELETON_PRIMARY)
        canvas.drawRoundRect(workRect, barH * HALF, barH * HALF, fillPaint)
    }

    private fun drawLeftTextListCard(
        left: Float,
        cardW: Float,
        cardH: Float,
        dp: (Float) -> Float,
        canvas: Canvas,
    ) {
        val padH = dp(CARD_PAD_H_DP)
        val padV = dp(CARD_PAD_V_DP)
        val cLeft = left + padH
        val cRight = left + cardW - padH
        drawCardHeader(cLeft, cRight, padV, dp, canvas)

        val listTop = padV + dp(HEADER_H_DP) + dp(HEADER_GAP_DP)
        val footerH = dp(FOOTER_H_DP)
        val rowH = (cardH - padV - footerH - listTop) / LIST_ITEMS
        val contentW = cRight - cLeft
        val strokePx = dp(STROKE_NORMAL_DP).coerceAtLeast(1f)

        textPaint.textSize = dp(ROW_COUNT_TEXT_SP)
        textPaint.textAlign = Paint.Align.RIGHT

        for (index in 0 until LIST_ITEMS) {
            val rowTop = listTop + index * rowH
            val rowBottom = rowTop + rowH
            val rowCenterY = (rowTop + rowBottom) * HALF

            val barH = dp(ROW_LABEL_H_DP)
            val barW = contentW * LIST_WIDTH_FRACS[index]
            val barLeft = cLeft + dp(ROW_TEXT_OFFSET_DP)
            workRect.set(barLeft, rowCenterY - barH * HALF, barLeft + barW, rowCenterY + barH * HALF)
            fillPaint.color = ColorUtils.setAlphaComponent(palette.text, ALPHA_SKELETON_PRIMARY)
            canvas.drawRoundRect(workRect, barH * HALF, barH * HALF, fillPaint)

            textPaint.color = ColorUtils.setAlphaComponent(palette.secondary, ALPHA_SECONDARY_TEXT)
            val countY = rowCenterY - (textPaint.descent() + textPaint.ascent()) * HALF
            canvas.drawText("(${ALBUM_COUNTS[index]})", cRight - dp(ROW_COUNT_INSET_DP), countY, textPaint)

            if (index < LIST_ITEMS - 1) {
                strokePaint.strokeWidth = strokePx
                strokePaint.color = dividerColor
                canvas.drawLine(cLeft, rowBottom, cRight, rowBottom, strokePaint)
            }
        }
        workRect.set(cLeft, cardH - padV - footerH, cRight, cardH - padV)
        drawPreviewFooterPlusRow(
            bounds = workRect,
            primaryColor = palette.primary,
            fillPaint = fillPaint,
            strokePaint = strokePaint,
            dp = dp,
            canvas = canvas,
        )
    }

    private fun drawRightThumbGridCard(
        left: Float,
        cardW: Float,
        cardH: Float,
        dp: (Float) -> Float,
        canvas: Canvas,
    ) {
        val padH = dp(CARD_PAD_H_DP)
        val padV = dp(CARD_PAD_V_DP)
        val cLeft = left + padH
        val cRight = left + cardW - padH
        drawCardHeader(cLeft, cRight, padV, dp, canvas)

        val searchTop = padV + dp(HEADER_H_DP) + dp(SEARCH_GAP_DP)
        val searchH = dp(SEARCH_H_DP)
        workRect.set(cLeft, searchTop, cRight, searchTop + searchH)
        fillPaint.color = palette.surface
        canvas.drawRoundRect(workRect, searchH * HALF, searchH * HALF, fillPaint)
        strokePaint.strokeWidth = dp(STROKE_NORMAL_DP).coerceAtLeast(1f)
        strokePaint.color = palette.border
        canvas.drawRoundRect(workRect, searchH * HALF, searchH * HALF, strokePaint)

        val searchCy = searchTop + searchH * HALF
        val iconR = dp(SEARCH_ICON_R_DP)
        val iconCx = cLeft + dp(SEARCH_ICON_OFFSET_DP)
        val tail = dp(SEARCH_ICON_TAIL_DP)
        strokePaint.color = palette.secondary
        canvas.drawCircle(iconCx, searchCy, iconR, strokePaint)
        canvas.drawLine(iconCx + iconR, searchCy + iconR, iconCx + iconR + tail, searchCy + iconR + tail, strokePaint)

        val searchBarH = dp(SEARCH_BAR_H_DP)
        val searchBarLeft = cLeft + dp(SEARCH_BAR_OFFSET_DP)
        val searchBarRight = searchBarLeft + (cRight - cLeft) * SEARCH_BAR_W_FRAC
        workRect.set(searchBarLeft, searchCy - searchBarH * HALF, searchBarRight, searchCy + searchBarH * HALF)
        fillPaint.color = ColorUtils.setAlphaComponent(palette.text, ALPHA_SKELETON_MUTED)
        canvas.drawRoundRect(workRect, searchBarH * HALF, searchBarH * HALF, fillPaint)

        val gridTop = searchTop + searchH + dp(SEARCH_GAP_DP)
        val footerH = dp(RIGHT_FOOTER_H_DP)
        val gridGap = dp(GRID_GAP_DP)
        val tileW = (cRight - cLeft - gridGap) * HALF
        val tileH = (cardH - padV - footerH - gridTop - gridGap) * HALF

        for (index in 0 until LIST_ITEMS) {
            val col = index % GRID_COLS
            val row = index / GRID_COLS
            val tLeft = cLeft + col * (tileW + gridGap)
            val tTop = gridTop + row * (tileH + gridGap)
            drawAlbumThumbTile(tLeft, tTop, tileW, tileH, index, dp, canvas)
        }
        workRect.set(cLeft, cardH - padV - footerH, cRight, cardH - padV)
        drawPreviewFooterPlusRow(
            bounds = workRect,
            primaryColor = palette.primary,
            fillPaint = fillPaint,
            strokePaint = strokePaint,
            dp = dp,
            canvas = canvas,
        )
    }

    private fun drawAlbumThumbTile(
        left: Float,
        top: Float,
        tileW: Float,
        tileH: Float,
        index: Int,
        dp: (Float) -> Float,
        canvas: Canvas,
    ) {
        val strokePx = dp(STROKE_NORMAL_DP).coerceAtLeast(1f)
        val radius = dp(TILE_RADIUS_DP)
        val pad = dp(TILE_PAD_DP)

        workRect.set(left, top, left + tileW, top + tileH)
        fillPaint.color = palette.surface
        canvas.drawRoundRect(workRect, radius, radius, fillPaint)
        strokePaint.strokeWidth = strokePx
        strokePaint.color = palette.border
        canvas.drawRoundRect(workRect, radius, radius, strokePaint)

        val metaH = dp(TILE_META_H_DP)
        artRect.set(left + pad, top + pad, left + tileW - pad, top + tileH - metaH)
        val artRadius = dp(ART_RADIUS_DP)
        fillPaint.color = tileArtBgColor
        canvas.drawRoundRect(artRect, artRadius, artRadius, fillPaint)
        strokePaint.strokeWidth = strokePx
        strokePaint.color = dividerColor
        canvas.drawRoundRect(artRect, artRadius, artRadius, strokePaint)

        drawMonochromeVectorThumb(
            canvas = canvas,
            rect = artRect,
            kind = THUMB_KINDS[index],
            tintColor = palette.text,
            strokePx = strokePx,
            fillPaint = fillPaint,
            strokePaint = strokePaint,
            path = vectorPath,
        )

        val metaCy = top + tileH - metaH * HALF
        val metaPad = dp(TILE_META_PAD_H_DP)
        val lblH = dp(TILE_LABEL_H_DP)
        val lblRight = left + metaPad + (tileW - metaPad * 2) * TILE_LABEL_W_FRAC
        workRect.set(left + metaPad, metaCy - lblH * HALF, lblRight, metaCy + lblH * HALF)
        fillPaint.color = ColorUtils.setAlphaComponent(palette.text, ALPHA_SKELETON_PRIMARY)
        canvas.drawRoundRect(workRect, lblH * HALF, lblH * HALF, fillPaint)

        textPaint.textSize = dp(TILE_COUNT_TEXT_SP)
        textPaint.textAlign = Paint.Align.RIGHT
        textPaint.color = palette.secondary
        val countY = metaCy - (textPaint.descent() + textPaint.ascent()) * HALF
        canvas.drawText(ALBUM_COUNTS[index], left + tileW - metaPad, countY, textPaint)
    }
}

private fun drawPreviewFooterPlusRow(
    bounds: RectF,
    primaryColor: Int,
    fillPaint: Paint,
    strokePaint: Paint,
    dp: (Float) -> Float,
    canvas: Canvas,
) {
    val cy = bounds.centerY()
    val plusHalf = dp(PLUS_ICON_SIZE_DP) * HALF
    val plusCx = bounds.left + dp(ROW_TEXT_OFFSET_DP) + plusHalf
    strokePaint.strokeWidth = dp(PLUS_STROKE_DP).coerceAtLeast(1f)
    strokePaint.color = primaryColor
    canvas.drawLine(plusCx - plusHalf, cy, plusCx + plusHalf, cy, strokePaint)
    canvas.drawLine(plusCx, cy - plusHalf, plusCx, cy + plusHalf, strokePaint)

    val barH = dp(TILE_LABEL_H_DP)
    val barLeft = plusCx + plusHalf + dp(ROW_TEXT_OFFSET_DP * 2)
    val barRect = RectF(barLeft, cy - barH * HALF, barLeft + bounds.width() * SEARCH_BAR_W_FRAC, cy + barH * HALF)
    fillPaint.color = ColorUtils.setAlphaComponent(primaryColor, ALPHA_SKELETON_PRIMARY)
    canvas.drawRoundRect(barRect, barH * HALF, barH * HALF, fillPaint)
}
