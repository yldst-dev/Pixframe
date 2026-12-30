package com.yldst.pixframe.engine.render

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorSpace
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import androidx.core.graphics.createBitmap
import androidx.core.graphics.toColorInt
import androidx.core.graphics.withClip
import com.yldst.pixframe.domain.AppSettings
import com.yldst.pixframe.domain.PhotoItem
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

const val VIRTUAL_MAX_SIZE = 4096f

data class FramePadding(
    val top: Float,
    val right: Float,
    val bottom: Float,
    val left: Float,
)

class RenderSurface(
    val bitmap: Bitmap,
    val canvas: Canvas,
    val virtualWidth: Float,
    val virtualHeight: Float,
)

object CanvasSandbox {
    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)

    fun create(
        source: Bitmap,
        backgroundColor: String,
        padding: FramePadding,
        targetRatio: String,
        cropToFill: Boolean,
        outputScale: Float = 1f,
    ): RenderSurface {
        val imgW = source.width.toFloat().coerceAtLeast(1f)
        val imgH = source.height.toFloat().coerceAtLeast(1f)
        val bgInt = parseHexColor(backgroundColor, Color.WHITE)
        val clampedScale = outputScale.coerceIn(0.08f, 1f)
        val colorSpace = source.colorSpace?.takeIf { !it.isWideGamut || it == ColorSpace.get(ColorSpace.Named.DISPLAY_P3) }
            ?: ColorSpace.get(ColorSpace.Named.SRGB)

        if (targetRatio == "free") {
            val scale = min(
                (VIRTUAL_MAX_SIZE - padding.left - padding.right).coerceAtLeast(1f) / imgW,
                (VIRTUAL_MAX_SIZE - padding.top - padding.bottom).coerceAtLeast(1f) / imgH,
            )
            val drawW = imgW * scale
            val drawH = imgH * scale
            val virtualW = drawW + padding.left + padding.right
            val virtualH = drawH + padding.top + padding.bottom
            val surface = allocateSurface(virtualW, virtualH, clampedScale, colorSpace)
            surface.canvas.drawColor(bgInt)
            surface.canvas.drawBitmap(
                source,
                Rect(0, 0, source.width, source.height),
                RectF(padding.left, padding.top, padding.left + drawW, padding.top + drawH),
                bitmapPaint,
            )
            return surface
        }

        val parts = targetRatio.split(":").mapNotNull { it.trim().toFloatOrNull() }
        if (parts.size != 2 || parts[0] <= 0f || parts[1] <= 0f) {
            return create(source, backgroundColor, padding, "free", cropToFill, outputScale)
        }
        val virtualW: Float
        val virtualH: Float
        if (parts[0] > parts[1]) {
            virtualW = VIRTUAL_MAX_SIZE
            virtualH = (parts[1] / parts[0]) * VIRTUAL_MAX_SIZE
        } else {
            virtualW = (parts[0] / parts[1]) * VIRTUAL_MAX_SIZE
            virtualH = VIRTUAL_MAX_SIZE
        }

        val surface = allocateSurface(virtualW, virtualH, clampedScale, colorSpace)
        val canvas = surface.canvas
        canvas.drawColor(bgInt)

        val areaW = (virtualW - padding.left - padding.right).coerceAtLeast(1f)
        val areaH = (virtualH - padding.top - padding.bottom).coerceAtLeast(1f)
        val srcRect = Rect(0, 0, source.width, source.height)

        if (cropToFill) {
            val scale = max(areaW / imgW, areaH / imgH)
            val drawW = imgW * scale
            val drawH = imgH * scale
            val dstLeft = padding.left + (areaW - drawW) / 2f
            val dstTop = padding.top + (areaH - drawH) / 2f
            canvas.withClip(padding.left, padding.top, virtualW - padding.right, virtualH - padding.bottom) {
                drawBitmap(source, srcRect, RectF(dstLeft, dstTop, dstLeft + drawW, dstTop + drawH), bitmapPaint)
            }
        } else {
            var drawW = areaW
            var drawH = areaH
            if (imgW / imgH > areaW / areaH) {
                drawH = (imgH / imgW) * drawW
            } else {
                drawW = (imgW / imgH) * drawH
            }
            val dstLeft = padding.left + (areaW - drawW) / 2f
            val dstTop = padding.top + (areaH - drawH) / 2f
            canvas.drawBitmap(source, srcRect, RectF(dstLeft, dstTop, dstLeft + drawW, dstTop + drawH), bitmapPaint)
        }

        return surface
    }

    fun allocateSurface(
        virtualWidth: Float,
        virtualHeight: Float,
        outputScale: Float,
        colorSpace: ColorSpace = ColorSpace.get(ColorSpace.Named.SRGB),
    ): RenderSurface {
        val clampedScale = outputScale.coerceIn(0.08f, 1f)
        val pxW = (virtualWidth * clampedScale).roundToInt().coerceAtLeast(1)
        val pxH = (virtualHeight * clampedScale).roundToInt().coerceAtLeast(1)
        val bitmap = createBitmap(pxW, pxH, Bitmap.Config.ARGB_8888, true, colorSpace)
        val canvas = Canvas(bitmap)
        canvas.scale(pxW / virtualWidth, pxH / virtualHeight)
        return RenderSurface(bitmap, canvas, virtualWidth, virtualHeight)
    }

    fun parseHexColor(value: String, fallback: Int): Int {
        val trimmed = value.trim()
        if (trimmed.isEmpty()) return fallback
        val normalized = if (trimmed.length == 4 && trimmed.startsWith("#")) {
            "#${trimmed[1]}${trimmed[1]}${trimmed[2]}${trimmed[2]}${trimmed[3]}${trimmed[3]}"
        } else {
            trimmed
        }
        return runCatching { normalized.toColorInt() }.getOrDefault(fallback)
    }

    fun makeTextPaint(
        fonts: FontRegistry,
        family: String,
        weight: Int,
        italic: Boolean,
        sizePx: Float,
        color: Int,
        alpha: Float = 1f,
        align: Paint.Align = Paint.Align.CENTER,
        shadowBlur: Float = 0f,
        shadowColor: Int = Color.TRANSPARENT,
    ): Paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
        typeface = fonts.get(family, weight, italic)
        textSize = sizePx
        this.color = color
        this.alpha = (alpha.coerceIn(0f, 1f) * 255f).roundToInt()
        textAlign = align
        if (shadowBlur > 0f && shadowColor != Color.TRANSPARENT) {
            setShadowLayer(shadowBlur, 0f, 0f, shadowColor)
        }
    }

    fun drawTextMiddle(canvas: Canvas, text: String, x: Float, y: Float, paint: Paint) {
        if (text.isEmpty()) return
        val fm = paint.fontMetrics
        val baseline = y - (fm.ascent + fm.descent) / 2f
        canvas.drawText(text, x, baseline, paint)
    }

    fun drawTextBottom(canvas: Canvas, text: String, x: Float, y: Float, paint: Paint) {
        if (text.isEmpty()) return
        val fm = paint.fontMetrics
        val baseline = y - fm.bottom
        canvas.drawText(text, x, baseline, paint)
    }

    fun shrinkToFit(startSize: Float, minSize: Float = 20f, isOverflowing: (Float) -> Boolean): Float {
        var size = startSize
        while (size > minSize && isOverflowing(size)) {
            size -= 2f
        }
        return size
    }

    fun expandTemplate(
        template: String,
        photo: PhotoItem,
        settings: AppSettings,
        divider: String,
        isPortrait: Boolean,
    ): String {
        val rawMake = settings.resolveMake(photo.exif)
        val makerName = if (isPortrait) ShortMakerName.shorten(rawMake) else rawMake
        val model = settings.resolveModel(photo.exif)
        val lens = settings.resolveLensModel(photo.exif)
        val iso = if (settings.hideExposureMeter) "" else settings.resolveIso(photo.exif)
        val mm = if (settings.hideExposureMeter) "" else settings.resolveFocalLength(photo.exif)
        val f = if (settings.hideExposureMeter) "" else settings.resolveFNumber(photo.exif)
        val sec = if (settings.hideExposureMeter) "" else settings.resolveExposureTime(photo.exif)
        val takenAt = settings.resolveTakenAt(photo.exif)

        val joiner = if (divider.isEmpty()) " " else " $divider "
        return template.split("}")
            .map { "$it}" }
            .map { part ->
                part.replace("{MAKER}", makerName)
                    .replace("{BODY}", model)
                    .replace("{LENS}", lens)
                    .replace("{ISO}", iso)
                    .replace("{MM}", mm)
                    .replace("{F}", f)
                    .replace("{SEC}", sec)
                    .replace("{TAKEN_AT}", takenAt)
                    .replace("}", "")
            }
            .filter { it.isNotBlank() }
            .joinToString(joiner)
    }

    fun resizeBitmap(source: Bitmap, targetWidth: Int, targetHeight: Int): Bitmap {
        val w = targetWidth.coerceAtLeast(1)
        val h = targetHeight.coerceAtLeast(1)
        val cs = source.colorSpace ?: ColorSpace.get(ColorSpace.Named.SRGB)
        val out = createBitmap(w, h, Bitmap.Config.ARGB_8888, true, cs)
        val canvas = Canvas(out)
        canvas.drawBitmap(source, Rect(0, 0, source.width, source.height), RectF(0f, 0f, w.toFloat(), h.toFloat()), bitmapPaint)
        return out
    }
}
