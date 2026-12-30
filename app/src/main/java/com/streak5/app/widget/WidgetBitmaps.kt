package com.streak5.app.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import kotlin.math.roundToInt

data class SizedBitmap(
    val bitmap: Bitmap,
    val widthDp: Float,
    val heightDp: Float
)

object WidgetBitmaps {

    private const val COLOR_WHITE = 0xFFFFFFFF.toInt()
    private const val COLOR_BLACK = 0xFF0A0A0A.toInt()
    private const val COLOR_SOFT_WHITE = 0xFFE5E5E5.toInt()
    private const val COLOR_DARK_TRACK = 0xFF2E2E2E.toInt()
    private const val COLOR_LIGHT_TRACK = 0xFFD2D2D2.toInt()
    private const val COLOR_PENDING_RING = 0xFF6B6B6B.toInt()

    /**
     * Renders a crisp vertical stack of 7 horizontal capsule micro-bars
     * representing the last 7 days (`oldest` at top → `today` at bottom).
     * Exact dp dimensions are returned so Glance reserves the exact box and never clips.
     */
    fun renderVerticalDayStack(
        states: List<Boolean>,
        inverted: Boolean,
        density: Float,
        barWidthDp: Float,
        barHeightDp: Float,
        gapDp: Float
    ): SizedBitmap {
        val count = 7
        val safeStates = if (states.size == count) states else List(count) { i ->
            states.getOrNull(i) ?: false
        }
        val d = density.coerceAtLeast(1f)
        val safeWidthDp = barWidthDp.coerceAtLeast(16f)
        val safeBarHDp = barHeightDp.coerceAtLeast(1.6f)
        val safeGapDp = gapDp.coerceAtLeast(1.2f)
        val padYDp = 2.0f
        val exactHeightDp = padYDp * 2f + count * safeBarHDp + (count - 1) * safeGapDp

        val wPx = (safeWidthDp * d).roundToInt().coerceAtLeast(1)
        val hPx = (exactHeightDp * d).roundToInt().coerceAtLeast(1)
        val barH = safeBarHDp * d
        val gap = safeGapDp * d
        val padY = padYDp * d

        val bitmap = Bitmap.createBitmap(wPx, hPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rect = RectF()
        val radius = barH / 2f

        for (i in 0 until count) {
            val isToday = i == count - 1
            val done = safeStates[i]
            val top = padY + i * (barH + gap)
            val horizontalInset = if (isToday) 1.5f * d else 3.5f * d
            val left = horizontalInset.coerceAtMost(wPx * 0.25f)
            val right = (wPx - horizontalInset).coerceAtLeast(left + 2f * d)
            rect.set(left, top, right, top + barH)

            if (isToday && !done) {
                val strokeW = (0.95f * d).coerceAtMost(barH * 0.45f)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = strokeW
                paint.color = if (inverted) COLOR_BLACK else COLOR_WHITE
                val strokeRect = RectF(
                    rect.left + strokeW / 2f,
                    rect.top + strokeW / 2f,
                    rect.right - strokeW / 2f,
                    rect.bottom - strokeW / 2f
                )
                canvas.drawRoundRect(strokeRect, radius, radius, paint)
            } else {
                paint.style = Paint.Style.FILL
                paint.color = when {
                    inverted && done -> COLOR_BLACK
                    inverted && !done -> COLOR_LIGHT_TRACK
                    !inverted && done -> if (isToday) COLOR_WHITE else COLOR_SOFT_WHITE
                    else -> COLOR_DARK_TRACK
                }
                canvas.drawRoundRect(rect, radius, radius, paint)
            }
        }

        return SizedBitmap(bitmap = bitmap, widthDp = safeWidthDp, heightDp = exactHeightDp)
    }

    /**
     * Renders a crisp large streak counter inside a pillar (`14` with small muted `d` suffix).
     * Exact dp dimensions are returned so Glance reserves the exact box and never clips.
     */
    fun renderStreakCounter(
        streak: Int,
        inverted: Boolean,
        density: Float,
        compact: Boolean = false
    ): SizedBitmap {
        val d = density.coerceAtLeast(1f)
        val numText = "$streak"
        val unitText = "d"

        val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = when {
                inverted -> COLOR_BLACK
                streak > 0 -> COLOR_WHITE
                else -> 0xFF666666.toInt()
            }
            textSize = (if (compact) 14.5f else 18f) * d
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            fontFeatureSettings = "tnum"
        }
        val unitPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = when {
                inverted -> 0xFF555555.toInt()
                streak > 0 -> 0xFF8E8E8E.toInt()
                else -> 0xFF4A4A4A.toInt()
            }
            textSize = (if (compact) 9.0f else 10.0f) * d
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        val numW = numPaint.measureText(numText)
        val unitW = unitPaint.measureText(unitText)
        val totalW = numW + unitW + 1.0f * d
        val wPx = (totalW + 6f * d).roundToInt().coerceAtLeast(1)
        val heightDp = if (compact) 19f else 23f
        val hPx = (heightDp * d).roundToInt().coerceAtLeast(1)

        val bitmap = Bitmap.createBitmap(wPx, hPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val fm = numPaint.fontMetrics
        val baseline = hPx / 2f - (fm.ascent + fm.descent) / 2f
        val startX = (wPx - totalW) / 2f

        canvas.drawText(numText, startX, baseline, numPaint)
        canvas.drawText(unitText, startX + numW + 1.0f * d, baseline, unitPaint)
        return SizedBitmap(bitmap = bitmap, widthDp = wPx / d, heightDp = heightDp)
    }

    /**
     * Renders the tactile circular hardware toggle button at the base of each pillar:
     * - Pending: sleek hollow ring (`○`)
     * - Completed: solid `#0A0A0A` circle with bold white checkmark (`✓`)
     */
    fun renderPillarButton(
        done: Boolean,
        density: Float,
        sizeDp: Float = 20f
    ): SizedBitmap {
        val d = density.coerceAtLeast(1f)
        val safeSizeDp = sizeDp.coerceAtLeast(14f)
        val sizePx = (safeSizeDp * d).roundToInt().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val cx = sizePx / 2f
        val cy = sizePx / 2f

        if (done) {
            val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = COLOR_BLACK
            }
            canvas.drawCircle(cx, cy, sizePx * 0.44f, fill)

            val check = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                color = COLOR_WHITE
                strokeWidth = 1.9f * d
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            val path = Path().apply {
                moveTo(sizePx * 0.28f, sizePx * 0.52f)
                lineTo(sizePx * 0.43f, sizePx * 0.67f)
                lineTo(sizePx * 0.72f, sizePx * 0.35f)
            }
            canvas.drawPath(path, check)
        } else {
            val strokeW = 1.35f * d
            val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = strokeW
                color = COLOR_PENDING_RING
            }
            canvas.drawCircle(cx, cy, sizePx * 0.40f - strokeW * 0.2f, ring)

            val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = 0xFF3A3A3A.toInt()
            }
            canvas.drawCircle(cx, cy, 1.4f * d, dot)
        }

        return SizedBitmap(bitmap = bitmap, widthDp = safeSizeDp, heightDp = safeSizeDp)
    }
}
