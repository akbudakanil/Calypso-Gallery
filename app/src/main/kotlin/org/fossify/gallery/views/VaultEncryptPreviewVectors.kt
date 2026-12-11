@file:Suppress("MatchingDeclarationName")

package org.fossify.gallery.views

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import androidx.core.graphics.ColorUtils

internal enum class MonochromeThumbKind {
    MOUNTAIN,
    DOCUMENT,
    HORIZON,
    PORTRAIT,
}

private const val HALF = 0.5f
private const val ALPHA_FILL_SUBTLE = 20
private const val ALPHA_FILL_SOFT = 34
private const val ALPHA_FILL_MEDIUM = 46
private const val ALPHA_STROKE_LIGHT = 85
private const val ALPHA_STROKE_MEDIUM = 135
private const val ALPHA_STROKE_STRONG = 175
private const val ALPHA_STROKE_PEAK = 198

private const val MTN_SUN_X_RATIO = 0.70f
private const val MTN_SUN_Y_RATIO = 0.30f
private const val MTN_SUN_R_RATIO = 0.085f
private const val MTN_BASE_Y_RATIO = 0.82f
private const val MTN_LEFT_X_RATIO = 0.15f
private const val MTN_PEAK1_X_RATIO = 0.38f
private const val MTN_PEAK1_Y_RATIO = 0.43f
private const val MTN_VALLEY_X_RATIO = 0.54f
private const val MTN_VALLEY_Y_RATIO = 0.68f
private const val MTN_PEAK2_X_RATIO = 0.68f
private const val MTN_PEAK2_Y_RATIO = 0.48f
private const val MTN_RIGHT_X_RATIO = 0.85f

private const val DOC_MARGIN_X_RATIO = 0.30f
private const val DOC_MARGIN_Y_RATIO = 0.20f
private const val DOC_CORNER_RATIO = 0.07f
private const val DOC_LINE_LEFT_RATIO = 0.39f
private const val DOC_LINE1_Y_RATIO = 0.39f
private const val DOC_LINE1_RIGHT_RATIO = 0.61f
private const val DOC_LINE2_Y_RATIO = 0.50f
private const val DOC_LINE2_RIGHT_RATIO = 0.57f
private const val DOC_LINE3_Y_RATIO = 0.61f
private const val DOC_LINE3_RIGHT_RATIO = 0.51f

private const val HOR_SUN_R_RATIO = 0.14f
private const val HOR_Y_RATIO = 0.59f
private const val HOR_LINE_START_RATIO = 0.20f
private const val HOR_LINE_END_RATIO = 0.80f
private const val HOR_ARC_START_DEG = 180f
private const val HOR_ARC_SWEEP_DEG = 180f
private const val HOR_WAVE1_Y_RATIO = 0.71f
private const val HOR_WAVE1_AMP_RATIO = 0.055f
private const val HOR_WAVE1_START_RATIO = 0.25f
private const val HOR_WAVE1_END_RATIO = 0.75f
private const val HOR_WAVE2_Y_RATIO = 0.80f
private const val HOR_WAVE2_AMP_RATIO = 0.04f
private const val HOR_WAVE2_START_RATIO = 0.33f
private const val HOR_WAVE2_END_RATIO = 0.67f

private const val PRT_HEAD_Y_RATIO = 0.38f
private const val PRT_HEAD_R_RATIO = 0.115f
private const val PRT_SHOULDER_LEFT_RATIO = 0.31f
private const val PRT_SHOULDER_RIGHT_RATIO = 0.69f
private const val PRT_SHOULDER_BASE_Y_RATIO = 0.80f
private const val PRT_SHOULDER_CTRL_Y_RATIO = 0.62f

internal fun drawMonochromeVectorThumb(
    canvas: Canvas,
    rect: RectF,
    kind: MonochromeThumbKind,
    tintColor: Int,
    strokePx: Float,
    fillPaint: Paint,
    strokePaint: Paint,
    path: Path,
) {
    strokePaint.strokeWidth = strokePx
    when (kind) {
        MonochromeThumbKind.MOUNTAIN -> drawMountainThumb(canvas, rect, tintColor, fillPaint, strokePaint, path)
        MonochromeThumbKind.DOCUMENT -> drawDocumentThumb(canvas, rect, tintColor, fillPaint, strokePaint)
        MonochromeThumbKind.HORIZON -> drawHorizonThumb(canvas, rect, tintColor, fillPaint, strokePaint, path)
        MonochromeThumbKind.PORTRAIT -> drawPortraitThumb(canvas, rect, tintColor, fillPaint, strokePaint, path)
    }
}

private fun drawMountainThumb(
    canvas: Canvas,
    rect: RectF,
    tintColor: Int,
    fillPaint: Paint,
    strokePaint: Paint,
    path: Path,
) {
    val w = rect.width()
    val h = rect.height()
    strokePaint.color = ColorUtils.setAlphaComponent(tintColor, ALPHA_STROKE_MEDIUM)
    canvas.drawCircle(
        rect.left + w * MTN_SUN_X_RATIO,
        rect.top + h * MTN_SUN_Y_RATIO,
        h * MTN_SUN_R_RATIO,
        strokePaint,
    )

    val baseY = rect.top + h * MTN_BASE_Y_RATIO
    path.reset()
    path.moveTo(rect.left + w * MTN_LEFT_X_RATIO, baseY)
    path.lineTo(rect.left + w * MTN_PEAK1_X_RATIO, rect.top + h * MTN_PEAK1_Y_RATIO)
    path.lineTo(rect.left + w * MTN_VALLEY_X_RATIO, rect.top + h * MTN_VALLEY_Y_RATIO)
    path.lineTo(rect.left + w * MTN_PEAK2_X_RATIO, rect.top + h * MTN_PEAK2_Y_RATIO)
    path.lineTo(rect.left + w * MTN_RIGHT_X_RATIO, baseY)
    path.close()
    fillPaint.color = ColorUtils.setAlphaComponent(tintColor, ALPHA_FILL_SOFT)
    canvas.drawPath(path, fillPaint)

    path.reset()
    path.moveTo(rect.left + w * MTN_LEFT_X_RATIO, baseY)
    path.lineTo(rect.left + w * MTN_PEAK1_X_RATIO, rect.top + h * MTN_PEAK1_Y_RATIO)
    path.lineTo(rect.left + w * MTN_VALLEY_X_RATIO, rect.top + h * MTN_VALLEY_Y_RATIO)
    path.lineTo(rect.left + w * MTN_PEAK2_X_RATIO, rect.top + h * MTN_PEAK2_Y_RATIO)
    path.lineTo(rect.left + w * MTN_RIGHT_X_RATIO, baseY)
    strokePaint.color = ColorUtils.setAlphaComponent(tintColor, ALPHA_STROKE_STRONG)
    canvas.drawPath(path, strokePaint)
}

private fun drawDocumentThumb(
    canvas: Canvas,
    rect: RectF,
    tintColor: Int,
    fillPaint: Paint,
    strokePaint: Paint,
) {
    val w = rect.width()
    val h = rect.height()
    val docRect = RectF(
        rect.left + w * DOC_MARGIN_X_RATIO,
        rect.top + h * DOC_MARGIN_Y_RATIO,
        rect.right - w * DOC_MARGIN_X_RATIO,
        rect.bottom - h * DOC_MARGIN_Y_RATIO,
    )
    val radius = h * DOC_CORNER_RATIO
    fillPaint.color = ColorUtils.setAlphaComponent(tintColor, ALPHA_FILL_SUBTLE)
    canvas.drawRoundRect(docRect, radius, radius, fillPaint)
    strokePaint.color = ColorUtils.setAlphaComponent(tintColor, ALPHA_STROKE_STRONG)
    canvas.drawRoundRect(docRect, radius, radius, strokePaint)

    val lineLeft = rect.left + w * DOC_LINE_LEFT_RATIO
    val line1Y = rect.top + h * DOC_LINE1_Y_RATIO
    val line2Y = rect.top + h * DOC_LINE2_Y_RATIO
    val line3Y = rect.top + h * DOC_LINE3_Y_RATIO
    strokePaint.color = ColorUtils.setAlphaComponent(tintColor, ALPHA_STROKE_MEDIUM)
    canvas.drawLine(lineLeft, line1Y, rect.left + w * DOC_LINE1_RIGHT_RATIO, line1Y, strokePaint)
    canvas.drawLine(lineLeft, line2Y, rect.left + w * DOC_LINE2_RIGHT_RATIO, line2Y, strokePaint)
    strokePaint.color = ColorUtils.setAlphaComponent(tintColor, ALPHA_STROKE_LIGHT)
    canvas.drawLine(lineLeft, line3Y, rect.left + w * DOC_LINE3_RIGHT_RATIO, line3Y, strokePaint)
}

private fun drawHorizonThumb(
    canvas: Canvas,
    rect: RectF,
    tintColor: Int,
    fillPaint: Paint,
    strokePaint: Paint,
    path: Path,
) {
    val w = rect.width()
    val h = rect.height()
    val cx = rect.left + w * HALF
    val horizonY = rect.top + h * HOR_Y_RATIO
    val sunR = h * HOR_SUN_R_RATIO
    val arcBounds = RectF(cx - sunR, horizonY - sunR, cx + sunR, horizonY + sunR)

    fillPaint.color = ColorUtils.setAlphaComponent(tintColor, ALPHA_FILL_MEDIUM)
    canvas.drawArc(arcBounds, HOR_ARC_START_DEG, HOR_ARC_SWEEP_DEG, true, fillPaint)

    strokePaint.color = ColorUtils.setAlphaComponent(tintColor, ALPHA_STROKE_PEAK)
    canvas.drawArc(arcBounds, HOR_ARC_START_DEG, HOR_ARC_SWEEP_DEG, false, strokePaint)
    canvas.drawLine(
        rect.left + w * HOR_LINE_START_RATIO,
        horizonY,
        rect.left + w * HOR_LINE_END_RATIO,
        horizonY,
        strokePaint,
    )

    drawWave(
        canvas = canvas,
        path = path,
        startX = rect.left + w * HOR_WAVE1_START_RATIO,
        endX = rect.left + w * HOR_WAVE1_END_RATIO,
        y = rect.top + h * HOR_WAVE1_Y_RATIO,
        amp = h * HOR_WAVE1_AMP_RATIO,
        paint = strokePaint.apply { color = ColorUtils.setAlphaComponent(tintColor, ALPHA_STROKE_MEDIUM) },
    )
    drawWave(
        canvas = canvas,
        path = path,
        startX = rect.left + w * HOR_WAVE2_START_RATIO,
        endX = rect.left + w * HOR_WAVE2_END_RATIO,
        y = rect.top + h * HOR_WAVE2_Y_RATIO,
        amp = h * HOR_WAVE2_AMP_RATIO,
        paint = strokePaint.apply { color = ColorUtils.setAlphaComponent(tintColor, ALPHA_STROKE_LIGHT) },
    )
}

private fun drawWave(
    canvas: Canvas,
    path: Path,
    startX: Float,
    endX: Float,
    y: Float,
    amp: Float,
    paint: Paint,
) {
    val midX = (startX + endX) * HALF
    val q1X = (startX + midX) * HALF
    val q2X = (midX + endX) * HALF
    path.reset()
    path.moveTo(startX, y)
    path.quadTo(q1X, y - amp, midX, y)
    path.quadTo(q2X, y + amp, endX, y)
    canvas.drawPath(path, paint)
}

private fun drawPortraitThumb(
    canvas: Canvas,
    rect: RectF,
    tintColor: Int,
    fillPaint: Paint,
    strokePaint: Paint,
    path: Path,
) {
    val w = rect.width()
    val h = rect.height()
    val cx = rect.left + w * HALF
    val cy = rect.top + h * PRT_HEAD_Y_RATIO
    val headR = h * PRT_HEAD_R_RATIO

    fillPaint.color = ColorUtils.setAlphaComponent(tintColor, ALPHA_FILL_SOFT)
    canvas.drawCircle(cx, cy, headR, fillPaint)
    strokePaint.color = ColorUtils.setAlphaComponent(tintColor, ALPHA_STROKE_STRONG)
    canvas.drawCircle(cx, cy, headR, strokePaint)

    val leftX = rect.left + w * PRT_SHOULDER_LEFT_RATIO
    val rightX = rect.left + w * PRT_SHOULDER_RIGHT_RATIO
    val baseY = rect.top + h * PRT_SHOULDER_BASE_Y_RATIO
    val ctrlY = rect.top + h * PRT_SHOULDER_CTRL_Y_RATIO
    path.reset()
    path.moveTo(leftX, baseY)
    path.quadTo(cx, ctrlY, rightX, baseY)
    canvas.drawPath(path, fillPaint)
    canvas.drawPath(path, strokePaint)
}
