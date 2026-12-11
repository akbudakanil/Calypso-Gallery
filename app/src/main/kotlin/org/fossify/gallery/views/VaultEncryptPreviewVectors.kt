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
private const val VIEW_W = 80f
private const val VIEW_H = 56f

private const val ALPHA_FILL_DOC = 20
private const val ALPHA_FILL_PORTRAIT_BODY = 31
private const val ALPHA_FILL_SOFT = 36
private const val ALPHA_FILL_HORIZON_SUN = 46

private const val ALPHA_STROKE_DOC_LINE3 = 89
private const val ALPHA_STROKE_WAVE2 = 82
private const val ALPHA_STROKE_DOC_LINE2 = 115
private const val ALPHA_STROKE_WAVE1 = 122
private const val ALPHA_STROKE_DOC_LINE1 = 140
private const val ALPHA_STROKE_MTN_SUN = 153
private const val ALPHA_STROKE_DOC_BOX = 158
private const val ALPHA_STROKE_PORTRAIT = 166
private const val ALPHA_STROKE_MTN_RIDGE = 173
private const val ALPHA_STROKE_HORIZON_LINE = 191
private const val ALPHA_STROKE_HORIZON_SUN = 199

private const val MTN_SUN_X = 56f
private const val MTN_SUN_Y = 11f
private const val MTN_SUN_R = 4.5f
private const val MTN_BASE_Y = 46f
private const val MTN_LEFT_X = 12f
private const val MTN_PEAK1_X = 30f
private const val MTN_PEAK1_Y = 24f
private const val MTN_VALLEY_X = 43f
private const val MTN_VALLEY_Y = 38f
private const val MTN_PEAK2_X = 54f
private const val MTN_PEAK2_Y = 27f
private const val MTN_RIGHT_X = 68f

private const val DOC_LEFT = 24f
private const val DOC_TOP = 11f
private const val DOC_RIGHT = 56f
private const val DOC_BOTTOM = 45f
private const val DOC_CORNER_R = 4f
private const val DOC_LINE_LEFT = 31f
private const val DOC_LINE1_Y = 22f
private const val DOC_LINE1_RIGHT = 49f
private const val DOC_LINE2_Y = 28f
private const val DOC_LINE2_RIGHT = 46f
private const val DOC_LINE3_Y = 34f
private const val DOC_LINE3_RIGHT = 41f

private const val HOR_CENTER_X = 40f
private const val HOR_Y = 33f
private const val HOR_SUN_R = 11f
private const val HOR_LINE_START = 16f
private const val HOR_LINE_END = 64f
private const val HOR_ARC_START_DEG = 180f
private const val HOR_ARC_SWEEP_DEG = 180f
private const val HOR_WAVE1_START = 20f
private const val HOR_WAVE1_END = 60f
private const val HOR_WAVE1_Y = 40f
private const val HOR_WAVE1_AMP = 3f
private const val HOR_WAVE2_START = 26f
private const val HOR_WAVE2_END = 54f
private const val HOR_WAVE2_Y = 45f
private const val HOR_WAVE2_AMP = 2f

private const val PRT_HEAD_X = 40f
private const val PRT_HEAD_Y = 21f
private const val PRT_HEAD_R = 6.5f
private const val PRT_BODY_LEFT_X = 25f
private const val PRT_BODY_RIGHT_X = 55f
private const val PRT_BODY_BASE_Y = 45f
private const val PRT_BODY_CTRL_Y = 35f

private class IconViewport(rect: RectF) {
    private val scale = minOf(rect.width() / VIEW_W, rect.height() / VIEW_H)
    private val ox = rect.left + (rect.width() - VIEW_W * scale) * HALF
    private val oy = rect.top + (rect.height() - VIEW_H * scale) * HALF

    fun x(vx: Float): Float = ox + vx * scale
    fun y(vy: Float): Float = oy + vy * scale
    fun r(vr: Float): Float = vr * scale
}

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
    val vp = IconViewport(rect)
    strokePaint.strokeWidth = strokePx
    when (kind) {
        MonochromeThumbKind.MOUNTAIN -> drawMountainThumb(canvas, vp, tintColor, fillPaint, strokePaint, path)
        MonochromeThumbKind.DOCUMENT -> drawDocumentThumb(canvas, vp, tintColor, fillPaint, strokePaint)
        MonochromeThumbKind.HORIZON -> drawHorizonThumb(canvas, vp, tintColor, fillPaint, strokePaint, path)
        MonochromeThumbKind.PORTRAIT -> drawPortraitThumb(canvas, vp, tintColor, fillPaint, strokePaint, path)
    }
}

private fun drawMountainThumb(
    canvas: Canvas,
    vp: IconViewport,
    tintColor: Int,
    fillPaint: Paint,
    strokePaint: Paint,
    path: Path,
) {
    strokePaint.color = ColorUtils.setAlphaComponent(tintColor, ALPHA_STROKE_MTN_SUN)
    canvas.drawCircle(vp.x(MTN_SUN_X), vp.y(MTN_SUN_Y), vp.r(MTN_SUN_R), strokePaint)

    val baseY = vp.y(MTN_BASE_Y)
    path.reset()
    path.moveTo(vp.x(MTN_LEFT_X), baseY)
    path.lineTo(vp.x(MTN_PEAK1_X), vp.y(MTN_PEAK1_Y))
    path.lineTo(vp.x(MTN_VALLEY_X), vp.y(MTN_VALLEY_Y))
    path.lineTo(vp.x(MTN_PEAK2_X), vp.y(MTN_PEAK2_Y))
    path.lineTo(vp.x(MTN_RIGHT_X), baseY)
    path.close()
    fillPaint.color = ColorUtils.setAlphaComponent(tintColor, ALPHA_FILL_SOFT)
    canvas.drawPath(path, fillPaint)

    path.reset()
    path.moveTo(vp.x(MTN_LEFT_X), baseY)
    path.lineTo(vp.x(MTN_PEAK1_X), vp.y(MTN_PEAK1_Y))
    path.lineTo(vp.x(MTN_VALLEY_X), vp.y(MTN_VALLEY_Y))
    path.lineTo(vp.x(MTN_PEAK2_X), vp.y(MTN_PEAK2_Y))
    path.lineTo(vp.x(MTN_RIGHT_X), baseY)
    strokePaint.color = ColorUtils.setAlphaComponent(tintColor, ALPHA_STROKE_MTN_RIDGE)
    canvas.drawPath(path, strokePaint)
}

private fun drawDocumentThumb(
    canvas: Canvas,
    vp: IconViewport,
    tintColor: Int,
    fillPaint: Paint,
    strokePaint: Paint,
) {
    val docRect = RectF(vp.x(DOC_LEFT), vp.y(DOC_TOP), vp.x(DOC_RIGHT), vp.y(DOC_BOTTOM))
    val radius = vp.r(DOC_CORNER_R)
    fillPaint.color = ColorUtils.setAlphaComponent(tintColor, ALPHA_FILL_DOC)
    canvas.drawRoundRect(docRect, radius, radius, fillPaint)
    strokePaint.color = ColorUtils.setAlphaComponent(tintColor, ALPHA_STROKE_DOC_BOX)
    canvas.drawRoundRect(docRect, radius, radius, strokePaint)

    val lineLeft = vp.x(DOC_LINE_LEFT)
    val line1Y = vp.y(DOC_LINE1_Y)
    val line2Y = vp.y(DOC_LINE2_Y)
    val line3Y = vp.y(DOC_LINE3_Y)
    strokePaint.color = ColorUtils.setAlphaComponent(tintColor, ALPHA_STROKE_DOC_LINE1)
    canvas.drawLine(lineLeft, line1Y, vp.x(DOC_LINE1_RIGHT), line1Y, strokePaint)
    strokePaint.color = ColorUtils.setAlphaComponent(tintColor, ALPHA_STROKE_DOC_LINE2)
    canvas.drawLine(lineLeft, line2Y, vp.x(DOC_LINE2_RIGHT), line2Y, strokePaint)
    strokePaint.color = ColorUtils.setAlphaComponent(tintColor, ALPHA_STROKE_DOC_LINE3)
    canvas.drawLine(lineLeft, line3Y, vp.x(DOC_LINE3_RIGHT), line3Y, strokePaint)
}

private fun drawHorizonThumb(
    canvas: Canvas,
    vp: IconViewport,
    tintColor: Int,
    fillPaint: Paint,
    strokePaint: Paint,
    path: Path,
) {
    val cx = vp.x(HOR_CENTER_X)
    val horizonY = vp.y(HOR_Y)
    val sunR = vp.r(HOR_SUN_R)
    val arcBounds = RectF(cx - sunR, horizonY - sunR, cx + sunR, horizonY + sunR)

    fillPaint.color = ColorUtils.setAlphaComponent(tintColor, ALPHA_FILL_HORIZON_SUN)
    canvas.drawArc(arcBounds, HOR_ARC_START_DEG, HOR_ARC_SWEEP_DEG, true, fillPaint)

    strokePaint.color = ColorUtils.setAlphaComponent(tintColor, ALPHA_STROKE_HORIZON_SUN)
    canvas.drawArc(arcBounds, HOR_ARC_START_DEG, HOR_ARC_SWEEP_DEG, false, strokePaint)

    strokePaint.color = ColorUtils.setAlphaComponent(tintColor, ALPHA_STROKE_HORIZON_LINE)
    canvas.drawLine(vp.x(HOR_LINE_START), horizonY, vp.x(HOR_LINE_END), horizonY, strokePaint)

    drawWave(
        canvas = canvas,
        path = path,
        startX = vp.x(HOR_WAVE1_START),
        endX = vp.x(HOR_WAVE1_END),
        y = vp.y(HOR_WAVE1_Y),
        amp = vp.r(HOR_WAVE1_AMP),
        paint = strokePaint.apply { color = ColorUtils.setAlphaComponent(tintColor, ALPHA_STROKE_WAVE1) },
    )
    drawWave(
        canvas = canvas,
        path = path,
        startX = vp.x(HOR_WAVE2_START),
        endX = vp.x(HOR_WAVE2_END),
        y = vp.y(HOR_WAVE2_Y),
        amp = vp.r(HOR_WAVE2_AMP),
        paint = strokePaint.apply { color = ColorUtils.setAlphaComponent(tintColor, ALPHA_STROKE_WAVE2) },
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
    vp: IconViewport,
    tintColor: Int,
    fillPaint: Paint,
    strokePaint: Paint,
    path: Path,
) {
    val headX = vp.x(PRT_HEAD_X)
    val headY = vp.y(PRT_HEAD_Y)
    val headR = vp.r(PRT_HEAD_R)
    fillPaint.color = ColorUtils.setAlphaComponent(tintColor, ALPHA_FILL_SOFT)
    canvas.drawCircle(headX, headY, headR, fillPaint)
    strokePaint.color = ColorUtils.setAlphaComponent(tintColor, ALPHA_STROKE_PORTRAIT)
    canvas.drawCircle(headX, headY, headR, strokePaint)

    val leftX = vp.x(PRT_BODY_LEFT_X)
    val rightX = vp.x(PRT_BODY_RIGHT_X)
    val baseY = vp.y(PRT_BODY_BASE_Y)
    val ctrlY = vp.y(PRT_BODY_CTRL_Y)
    path.reset()
    path.moveTo(leftX, baseY)
    path.cubicTo(leftX, ctrlY, rightX, ctrlY, rightX, baseY)
    fillPaint.color = ColorUtils.setAlphaComponent(tintColor, ALPHA_FILL_PORTRAIT_BODY)
    canvas.drawPath(path, fillPaint)
    canvas.drawPath(path, strokePaint)
}
