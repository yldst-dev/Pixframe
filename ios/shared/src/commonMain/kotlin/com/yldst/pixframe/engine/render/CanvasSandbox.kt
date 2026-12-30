package com.yldst.pixframe.engine.render

import com.yldst.pixframe.domain.AppSettings
import com.yldst.pixframe.domain.ExportFormat
import com.yldst.pixframe.domain.PhotoItem
import com.yldst.pixframe.engine.exif.ExifMetadataInjector
import org.jetbrains.skia.Canvas
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.FilterMipmap
import org.jetbrains.skia.FilterMode
import org.jetbrains.skia.Font
import org.jetbrains.skia.FontEdging
import org.jetbrains.skia.Image
import org.jetbrains.skia.ImageFilter
import org.jetbrains.skia.MipmapMode
import org.jetbrains.skia.Paint
import org.jetbrains.skia.Rect
import org.jetbrains.skia.SamplingMode
import org.jetbrains.skia.Surface
import org.jetbrains.skia.TextLine
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

const val VIRTUAL_MAX_SIZE = 4096f

const val COLOR_WHITE = 0xFFFFFFFF.toInt()
const val COLOR_BLACK = 0xFF000000.toInt()
const val COLOR_TRANSPARENT = 0x00000000

enum class SkiaTextAlign {
    LEFT,
    CENTER,
    RIGHT,
}

data class FramePadding(
    val top: Float,
    val right: Float,
    val bottom: Float,
    val left: Float,
)

class TextStyleSpec(
    val font: Font,
    val paint: Paint,
    var align: SkiaTextAlign,
) {
    var textSize: Float
        get() = font.size
        set(value) {
            font.size = value
        }

    fun measureText(text: String): Float {
        if (text.isEmpty()) return 0f
        val safe = CanvasSandbox.sanitizeForFont(text, font)
        val line = TextLine.make(safe, font)
        return try {
            line.width
        } finally {
            line.close()
        }
    }
}

class RenderSurface(
    val surface: Surface,
    val canvas: Canvas,
    val virtualWidth: Float,
    val virtualHeight: Float,
) {
    fun snapshotAndClose(): Image {
        val img = surface.makeImageSnapshot()
        surface.close()
        return img
    }
}

data class EncodedImageResult(
    val fileName: String,
    val format: ExportFormat,
    val bytes: ByteArray,
)

object CanvasSandbox {
    val highQualitySampling: SamplingMode = FilterMipmap(FilterMode.LINEAR, MipmapMode.LINEAR)

    fun create(
        source: Image,
        backgroundColor: String,
        padding: FramePadding,
        targetRatio: String,
        cropToFill: Boolean,
        outputScale: Float = 1f,
    ): RenderSurface {
        val imgW = source.width.toFloat().coerceAtLeast(1f)
        val imgH = source.height.toFloat().coerceAtLeast(1f)
        val bgInt = parseHexColor(backgroundColor, COLOR_WHITE)
        val clampedScale = outputScale.coerceIn(0.08f, 1f)
        val srcRect = Rect.makeWH(imgW, imgH)

        if (targetRatio == "free") {
            val scale = min(
                (VIRTUAL_MAX_SIZE - padding.left - padding.right).coerceAtLeast(1f) / imgW,
                (VIRTUAL_MAX_SIZE - padding.top - padding.bottom).coerceAtLeast(1f) / imgH,
            )
            val drawW = imgW * scale
            val drawH = imgH * scale
            val virtualW = drawW + padding.left + padding.right
            val virtualH = drawH + padding.top + padding.bottom
            val surface = allocateSurface(virtualW, virtualH, clampedScale)
            surface.canvas.clear(bgInt)
            surface.canvas.drawImageRect(
                source,
                srcRect,
                Rect.makeLTRB(padding.left, padding.top, padding.left + drawW, padding.top + drawH),
                highQualitySampling,
                null,
                true,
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

        val surface = allocateSurface(virtualW, virtualH, clampedScale)
        val canvas = surface.canvas
        canvas.clear(bgInt)

        val areaW = (virtualW - padding.left - padding.right).coerceAtLeast(1f)
        val areaH = (virtualH - padding.top - padding.bottom).coerceAtLeast(1f)

        if (cropToFill) {
            val scale = max(areaW / imgW, areaH / imgH)
            val drawW = imgW * scale
            val drawH = imgH * scale
            val dstLeft = padding.left + (areaW - drawW) / 2f
            val dstTop = padding.top + (areaH - drawH) / 2f
            canvas.save()
            canvas.clipRect(Rect.makeLTRB(padding.left, padding.top, virtualW - padding.right, virtualH - padding.bottom))
            canvas.drawImageRect(
                source,
                srcRect,
                Rect.makeLTRB(dstLeft, dstTop, dstLeft + drawW, dstTop + drawH),
                highQualitySampling,
                null,
                true,
            )
            canvas.restore()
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
            canvas.drawImageRect(
                source,
                srcRect,
                Rect.makeLTRB(dstLeft, dstTop, dstLeft + drawW, dstTop + drawH),
                highQualitySampling,
                null,
                true,
            )
        }

        return surface
    }

    fun allocateSurface(
        virtualWidth: Float,
        virtualHeight: Float,
        outputScale: Float,
    ): RenderSurface {
        val clampedScale = outputScale.coerceIn(0.08f, 1f)
        val pxW = (virtualWidth * clampedScale).roundToInt().coerceAtLeast(1)
        val pxH = (virtualHeight * clampedScale).roundToInt().coerceAtLeast(1)
        val surface = Surface.makeRasterN32Premul(pxW, pxH)
        val canvas = surface.canvas
        canvas.scale(pxW / virtualWidth, pxH / virtualHeight)
        return RenderSurface(surface, canvas, virtualWidth, virtualHeight)
    }

    fun parseHexColor(value: String, fallback: Int): Int {
        val trimmed = value.trim()
        if (!trimmed.startsWith("#")) return fallback
        val hex = trimmed.substring(1)
        val expanded = when (hex.length) {
            3 -> "FF${hex[0]}${hex[0]}${hex[1]}${hex[1]}${hex[2]}${hex[2]}"
            6 -> "FF$hex"
            8 -> hex
            else -> return fallback
        }
        return expanded.toLongOrNull(16)?.toInt() ?: fallback
    }

    fun makeTextStyle(
        fonts: FontRegistry,
        family: String,
        weight: Int,
        italic: Boolean,
        sizePx: Float,
        color: Int,
        alpha: Float = 1f,
        align: SkiaTextAlign = SkiaTextAlign.CENTER,
        shadowBlur: Float = 0f,
        shadowColor: Int = COLOR_TRANSPARENT,
    ): TextStyleSpec {
        val typeface = fonts.get(family, weight, italic)
        val font = Font(typeface, sizePx).apply {
            isSubpixel = true
            edging = FontEdging.ANTI_ALIAS
        }
        val paint = Paint().apply {
            isAntiAlias = true
            this.color = color
            this.alpha = (alpha.coerceIn(0f, 1f) * 255f).roundToInt()
            if (shadowBlur > 0f && shadowColor != COLOR_TRANSPARENT) {
                val sigma = (shadowBlur * 0.5f).coerceAtLeast(0.5f)
                imageFilter = ImageFilter.makeDropShadow(0f, 0f, sigma, sigma, shadowColor)
            }
        }
        return TextStyleSpec(font, paint, align)
    }

    fun sanitizeForFont(text: String, font: Font): String {
        if (!text.contains('\u2219')) return text
        if (font.getUTF32Glyph(0x2219).toInt() != 0) return text
        val replacement = when {
            font.getUTF32Glyph(0x00B7).toInt() != 0 -> '\u00B7'
            font.getUTF32Glyph(0x2022).toInt() != 0 -> '\u2022'
            else -> '|'
        }
        return text.replace('\u2219', replacement)
    }

    fun drawTextMiddle(canvas: Canvas, text: String, x: Float, y: Float, style: TextStyleSpec) {
        if (text.isEmpty()) return
        val safe = sanitizeForFont(text, style.font)
        val metrics = style.font.metrics
        val baseline = y - (metrics.ascent + metrics.descent) / 2f
        val line = TextLine.make(safe, style.font)
        try {
            val drawX = alignedX(x, line.width, style.align)
            canvas.drawTextLine(line, drawX, baseline, style.paint)
        } finally {
            line.close()
        }
    }

    fun drawTextBottom(canvas: Canvas, text: String, x: Float, y: Float, style: TextStyleSpec) {
        if (text.isEmpty()) return
        val safe = sanitizeForFont(text, style.font)
        val metrics = style.font.metrics
        val baseline = y - metrics.bottom
        val line = TextLine.make(safe, style.font)
        try {
            val drawX = alignedX(x, line.width, style.align)
            canvas.drawTextLine(line, drawX, baseline, style.paint)
        } finally {
            line.close()
        }
    }

    private fun alignedX(anchorX: Float, width: Float, align: SkiaTextAlign): Float = when (align) {
        SkiaTextAlign.LEFT -> anchorX
        SkiaTextAlign.CENTER -> anchorX - width / 2f
        SkiaTextAlign.RIGHT -> anchorX - width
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

    fun resizeImage(source: Image, targetWidth: Int, targetHeight: Int): Image {
        val w = targetWidth.coerceAtLeast(1)
        val h = targetHeight.coerceAtLeast(1)
        val surface = Surface.makeRasterN32Premul(w, h)
        surface.canvas.drawImageRect(
            source,
            Rect.makeWH(source.width.toFloat(), source.height.toFloat()),
            Rect.makeWH(w.toFloat(), h.toFloat()),
            highQualitySampling,
            null,
            true,
        )
        val out = surface.makeImageSnapshot()
        surface.close()
        return out
    }

    fun encodeImage(image: Image, format: ExportFormat, jpegQuality: Int): ByteArray {
        val skiaFmt = when (format) {
            ExportFormat.JPEG -> EncodedImageFormat.JPEG
            ExportFormat.PNG -> EncodedImageFormat.PNG
        }
        val q = if (format == ExportFormat.JPEG) jpegQuality.coerceIn(10, 100) else 100
        return image.encodeToData(skiaFmt, q)?.bytes ?: error("Skia image encoding failed")
    }

    fun encodeWithExifAndSizeGuard(
        rendered: Image,
        photo: PhotoItem,
        sourceBytes: ByteArray?,
        settings: AppSettings,
        baseName: String,
    ): EncodedImageResult {
        val format = settings.exportFormat
        val quality = settings.jpegQuality.coerceIn(10, 100)
        var bytes = encodeImage(rendered, format, quality)
        val maxAllowed = if (photo.sourceSizeBytes > 0L) photo.sourceSizeBytes * 2L else Long.MAX_VALUE

        if (format == ExportFormat.JPEG && bytes.size > maxAllowed) {
            var q = quality - 8
            while (q >= 60 && bytes.size > maxAllowed) {
                bytes = encodeImage(rendered, ExportFormat.JPEG, q)
                q -= 8
            }
        }

        val withExif = ExifMetadataInjector.applyExifMetadata(
            encodedBytes = bytes,
            sourceBytes = sourceBytes,
            format = format,
            maintainExif = settings.maintainExif,
            fallbackMetadata = photo.exif,
            outputWidth = rendered.width,
            outputHeight = rendered.height,
        )
        return EncodedImageResult(
            fileName = "$baseName.${format.extension}",
            format = format,
            bytes = withExif,
        )
    }

    fun buildExportBaseName(fileName: String, themeId: String, indexSuffix: Int?): String {
        val stem = fileName.substringBeforeLast('.').ifBlank { "photo" }
            .replace(Regex("""[^a-zA-Z0-9._-]+"""), "_")
        val slug = themeId.lowercase().replace(Regex("""[^a-z0-9]+"""), "_").trim('_').ifBlank { "frame" }
        return if (indexSuffix != null) "${stem}_${slug}_${indexSuffix + 1}" else "${stem}_$slug"
    }
}
