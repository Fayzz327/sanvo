package com.sanvo.app.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import com.sanvo.app.data.WordVisual

object VisualBadgeRenderer {
    fun parseHexColor(hex: String, alpha: Int = 255, fallback: Int = Color.parseColor("#0C291E")): Int {
        val clean = hex.trim().removePrefix("#")
        return runCatching {
            val rgb = Color.parseColor("#$clean")
            Color.argb(alpha, Color.red(rgb), Color.green(rgb), Color.blue(rgb))
        }.getOrDefault(fallback)
    }

    fun renderBadge(visual: WordVisual, sizePx: Int = 144): Bitmap {
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val s = sizePx.toFloat()
        val radius = s * 0.26f
        val pad = 3f
        val rect = RectF(pad, pad, s - pad, s - pad)

        val bgStart = parseHexColor(visual.bg, 255, Color.parseColor("#0C291E"))
        val bgEnd = parseHexColor(visual.c, 90, Color.parseColor("#554ADE80"))
        val borderColor = parseHexColor(visual.c, 165, Color.parseColor("#994ADE80"))

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, s, s, bgStart, bgEnd, Shader.TileMode.CLAMP)
        }
        canvas.drawRoundRect(rect, radius, radius, bgPaint)

        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = borderColor
        }
        canvas.drawRoundRect(rect, radius, radius, strokePaint)

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = s * 0.50f
            textAlign = Paint.Align.CENTER
            color = Color.WHITE
        }
        val fm = textPaint.fontMetrics
        val baseline = s / 2f - (fm.ascent + fm.descent) / 2f
        canvas.drawText(visual.e.ifBlank { "\u2728" }, s / 2f, baseline, textPaint)

        return bmp
    }
}
