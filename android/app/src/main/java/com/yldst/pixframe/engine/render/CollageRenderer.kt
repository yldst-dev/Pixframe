package com.yldst.pixframe.engine.render

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import com.yldst.pixframe.domain.CollageSettings
import kotlin.math.min
import kotlin.math.roundToInt

object CollageRenderer {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)

    fun render(bitmaps: List<Bitmap>, settings: CollageSettings, outputScale: Float = 1f): Bitmap {
        val parts = settings.ratio.split(":").mapNotNull { it.trim().toFloatOrNull() }
        val rW = parts.getOrNull(0)?.takeIf { it > 0f } ?: 4f
        val rH = parts.getOrNull(1)?.takeIf { it > 0f } ?: 5f
        val virtualW = if (rW > rH) VIRTUAL_MAX_SIZE else VIRTUAL_MAX_SIZE * (rW / rH)
        val virtualH = if (rW > rH) VIRTUAL_MAX_SIZE * (rH / rW) else VIRTUAL_MAX_SIZE

        val surface = CanvasSandbox.allocateSurface(virtualW, virtualH, outputScale)
        val c = surface.canvas
        c.drawColor(CanvasSandbox.parseHexColor(settings.backgroundColor, Color.WHITE))

        val rows = settings.rows.coerceIn(1, 6)
        val cols = settings.columns.coerceIn(1, 6)
        val padTop = settings.paddingTop.coerceAtLeast(0).toFloat()
        val padBottom = settings.paddingBottom.coerceAtLeast(0).toFloat()
        val padLeft = settings.paddingLeft.coerceAtLeast(0).toFloat()
        val padRight = settings.paddingRight.coerceAtLeast(0).toFloat()
        val spacing = settings.spacing.coerceAtLeast(0).toFloat()

        val cellW = ((virtualW - padLeft - padRight - spacing * (cols - 1)) / cols).coerceAtLeast(1f)
        val cellH = ((virtualH - padTop - padBottom - spacing * (rows - 1)) / rows).coerceAtLeast(1f)

        val count = min(bitmaps.size, rows * cols)
        for (i in 0 until count) {
            val img = bitmaps[i]
            val col = i % cols
            val row = i / cols
            val x = padLeft + col * (cellW + spacing)
            val y = padTop + row * (cellH + spacing)

            val imgRatio = img.width.toFloat() / img.height.toFloat().coerceAtLeast(1f)
            val cellRatio = cellW / cellH
            val srcRect = if (imgRatio > cellRatio) {
                val cropW = (img.height * cellRatio).roundToInt().coerceIn(1, img.width)
                val left = ((img.width - cropW) / 2).coerceAtLeast(0)
                Rect(left, 0, left + cropW, img.height)
            } else {
                val cropH = (img.width / cellRatio).roundToInt().coerceIn(1, img.height)
                val top = ((img.height - cropH) / 2).coerceAtLeast(0)
                Rect(0, top, img.width, top + cropH)
            }
            c.drawBitmap(img, srcRect, RectF(x, y, x + cellW, y + cellH), paint)
        }
        return surface.bitmap
    }
}
