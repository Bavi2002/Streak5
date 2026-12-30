package com.streak5.app.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import kotlin.math.roundToInt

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
     * Gives each vertical pillar a precision hardware / instrument readout feel.
     */
    fun renderVerticalDayStack(
        states: List<Boolean>,
        inverted: Boolean,
        density: Float,
        barWidthDp: Float = 26f,
        barHeightDp: Float = 3.2f,
        gapDp: Float = 3.0f
    ): Bitmap {
        val count = 7
        val safeStates = if (states.size == count) states else List(count) { i ->
            states.getOrNull(i) ?: false
        }
        val d = density.coerceAtLeast(1f)
        val wPx = (barWidthDp * d).roundToInt().coerceAtLeast(1)
        val barH = barHeightDp * d
        val gap = gapDp * d
        val padY = 1.5f * d
        val hPx = (padY * 2f + count * barH + (count - 1) * gap).roundToInt().coerceAtLeast(1)

        val bitmap = Bitmap.createBitmap(wPx, hPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rect = RectF()
        val radius = barH / 2f

        for (i in 0 until count) {
            val isToday = i == count - 1
            val done = safeStates[i]
            val top = padY + i * (barH + gap)
            val horizontalInset = if (isToday) 0.6f * d else 3.0f * d
            rect.set(horizontalInset, top, wPx - horizontalInset, top + barH)

            if (isToday && !done) {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 1.0f * d
                paint.color = if (inverted) COLOR_BLACK else COLOR_WHITE
                val strokeRect = RectF(
                    rect.left + 0.5f * d,
                    rect.top + 0.3f * d,
                    rect.right - 0.5f * d,
                    rect.bottom - 0.3f * d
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

        return bitmap
    }

    /**
     * Renders a crisp large streak counter inside a pillar (`14` with small muted `d` suffix).
     */
    fun renderStreakCounter(
        streak: Int,
        inverted: Boolean,
        density: Float,
        compact: Boolean = false
    ): Bitmap {
        val d = density.coerceAtLeast(1f)
        val numText = "$streak"
        val unitText = "d"

        val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = when {
                inverted -> COLOR_BLACK
                streak > 0 -> COLOR_WHITE
                else -> 0xFF666666.toInt()
            }
            textSize = (if (compact) 15.5f else 19f) * d
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            fontFeatureSettings = "tnum"
        }
        val unitPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = when {
                inverted -> 0xFF555555.toInt()
                streak > 0 -> 0xFF8E8E8E.toInt()
                else -> 0xFF4A4A4A.toInt()
            }
            textSize = (if (compact) 9.5f else 10.5f) * d
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        val numW = numPaint.measureText(numText)
        val unitW = unitPaint.measureText(unitText)
        val totalW = numW + unitW + 1.0f * d
        val wPx = (totalW + 4f * d).roundToInt().coerceAtLeast(1)
        val hPx = ((if (compact) 20f else 24f) * d).roundToInt().coerceAtLeast(1)

        val bitmap = Bitmap.createBitmap(wPx, hPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val fm = numPaint.fontMetrics
        val baseline = hPx / 2f - (fm.ascent + fm.descent) / 2f
        val startX = (wPx - totalW) / 2f

        canvas.drawText(numText, startX, baseline, numPaint)
        canvas.drawText(unitText, startX + numW + 1.0f * d, baseline, unitPaint)
        return bitmap
    }

    /**
     * Renders the tactile circular hardware toggle button at the base of each pillar:
     * - Pending: sleek hollow ring (`○`)
     * - Completed: solid `#0A0A0A` circle with bold white checkmark (`✓`)
     */
    fun renderPillarButton(
        done: Boolean,
        density: Float,
        sizeDp: Float = 22f
    ): Bitmap {
        val d = density.coerceAtLeast(1f)
        val sizePx = (sizeDp * d).roundToInt().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val cx = sizePx / 2f
        val cy = sizePx / 2f

        if (done) {
            val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = COLOR_BLACK
            }
            canvas.drawCircle(cx, cy, sizePx * 0.46f, fill)

            val check = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                color = COLOR_WHITE
                strokeWidth = 2.0f * d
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
            val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1.4f * d
                color = COLOR_PENDING_RING
            }
            canvas.drawCircle(cx, cy, sizePx * 0.40f, ring)

            // Subtle inner center dot on pending button
            val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = 0xFF3A3A3A.toInt()
            }
            canvas.drawCircle(cx, cy, 1.5f * d, dot)
        }

        return bitmap
    }
}
