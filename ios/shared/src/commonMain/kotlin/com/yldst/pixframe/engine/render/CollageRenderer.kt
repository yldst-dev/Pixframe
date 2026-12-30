package com.yldst.pixframe.engine.render

import com.yldst.pixframe.domain.CollageSettings
import org.jetbrains.skia.Image
import org.jetbrains.skia.Rect
import kotlin.math.min
import kotlin.math.roundToInt

object CollageRenderer {
    fun render(images: List<Image>, settings: CollageSettings, outputScale: Float = 1f): Image {
        val parts = settings.ratio.split(":").mapNotNull { it.trim().toFloatOrNull() }
        val rW = parts.getOrNull(0)?.takeIf { it > 0f } ?: 4f
        val rH = parts.getOrNull(1)?.takeIf { it > 0f } ?: 5f
        val virtualW = if (rW > rH) VIRTUAL_MAX_SIZE else VIRTUAL_MAX_SIZE * (rW / rH)
        val virtualH = if (rW > rH) VIRTUAL_MAX_SIZE * (rH / rW) else VIRTUAL_MAX_SIZE

        val surface = CanvasSandbox.allocateSurface(virtualW, virtualH, outputScale)
        val c = surface.canvas
        c.clear(CanvasSandbox.parseHexColor(settings.backgroundColor, COLOR_WHITE))

        val rows = settings.rows.coerceIn(1, 6)
        val cols = settings.columns.coerceIn(1, 6)
        val padTop = settings.paddingTop.coerceAtLeast(0).toFloat()
        val padBottom = settings.paddingBottom.coerceAtLeast(0).toFloat()
        val padLeft = settings.paddingLeft.coerceAtLeast(0).toFloat()
        val padRight = settings.paddingRight.coerceAtLeast(0).toFloat()
        val spacing = settings.spacing.coerceAtLeast(0).toFloat()

        val cellW = ((virtualW - padLeft - padRight - spacing * (cols - 1)) / cols).coerceAtLeast(1f)
        val cellH = ((virtualH - padTop - padBottom - spacing * (rows - 1)) / rows).coerceAtLeast(1f)

        val count = min(images.size, rows * cols)
        for (i in 0 until count) {
            val img = images[i]
            val col = i % cols
            val row = i / cols
            val x = padLeft + col * (cellW + spacing)
            val y = padTop + row * (cellH + spacing)

            val imgRatio = img.width.toFloat() / img.height.toFloat().coerceAtLeast(1f)
            val cellRatio = cellW / cellH
            val srcRect = if (imgRatio > cellRatio) {
                val cropW = (img.height * cellRatio).roundToInt().coerceIn(1, img.width).toFloat()
                val left = ((img.width - cropW) / 2f).coerceAtLeast(0f)
                Rect.makeLTRB(left, 0f, left + cropW, img.height.toFloat())
            } else {
                val cropH = (img.width / cellRatio).roundToInt().coerceIn(1, img.height).toFloat()
                val top = ((img.height - cropH) / 2f).coerceAtLeast(0f)
                Rect.makeLTRB(0f, top, img.width.toFloat(), top + cropH)
            }
            c.drawImageRect(img, srcRect, Rect.makeLTRB(x, y, x + cellW, y + cellH), CanvasSandbox.highQualitySampling, null, true)
        }
        return surface.snapshotAndClose()
    }
}
