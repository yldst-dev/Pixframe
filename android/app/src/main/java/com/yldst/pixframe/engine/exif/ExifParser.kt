package com.yldst.pixframe.engine.exif

import androidx.exifinterface.media.ExifInterface
import com.yldst.pixframe.domain.ExifMetadata
import java.io.InputStream
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

object ExifParser {
    private val KNOWN_35MM_SCALE_FACTORS = mapOf(
        "canon|canon powershot v1" to (50.0 / 25.6),
        "canon|powershot v1" to (50.0 / 25.6),
    )

    private val XMP_UPRIGHT_FOCAL_REGEX = Regex("""UprightFocalLength35mm="([^"]+)"""")
    private val XMP_LENS_REGEX = Regex("""aux:Lens(?:Info)?="([^"]+)"""")
    private val EXIF_DATE_REGEX = Regex("""^(\d{4}):(\d{2}):(\d{2}) (\d{2}:\d{2}:\d{2})""")

    fun parse(inputStream: InputStream): ExifMetadata = runCatching {
        val exif = ExifInterface(inputStream)
        val xmp = exif.getAttribute(ExifInterface.TAG_XMP)
        val xmpUprightFocal = xmp?.let { XMP_UPRIGHT_FOCAL_REGEX.find(it)?.groupValues?.getOrNull(1)?.toDoubleOrNull() }
        val xmpLens = xmp?.let { XMP_LENS_REGEX.find(it)?.groupValues?.getOrNull(1) }

        val focalLengthValue = exif.getAttributeDouble(ExifInterface.TAG_FOCAL_LENGTH, -1.0).takeIf { it > 0.0 }
        val focalLength35mmValue = exif.getAttributeInt(ExifInterface.TAG_FOCAL_LENGTH_IN_35MM_FILM, -1)
            .takeIf { it > 0 }?.toDouble()
        val fNumberValue = exif.getAttributeDouble(ExifInterface.TAG_F_NUMBER, -1.0).takeIf { it > 0.0 }
        val exposureRaw = exif.getAttribute(ExifInterface.TAG_EXPOSURE_TIME)
        val isoRaw = exif.getAttribute(ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY)
            ?: exif.getAttribute(ExifInterface.TAG_ISO_SPEED)

        fromRawFields(
            rawMake = exif.getAttribute(ExifInterface.TAG_MAKE),
            rawModel = exif.getAttribute(ExifInterface.TAG_MODEL),
            rawLensCandidates = listOf(
                exif.getAttribute(ExifInterface.TAG_LENS_MODEL),
                exif.getAttribute(ExifInterface.TAG_LENS_SPECIFICATION),
                xmpLens,
            ),
            focalLengthValue = focalLengthValue,
            focalLength35mmFilmValue = focalLength35mmValue,
            uprightFocalLength35mmValue = xmpUprightFocal,
            fNumberValue = fNumberValue,
            isoRaw = isoRaw,
            exposureTimeRaw = exposureRaw,
            dateTimeOriginalRaw = exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)
                ?: exif.getAttribute(ExifInterface.TAG_DATETIME),
        )
    }.getOrDefault(ExifMetadata())

    fun fromRawFields(
        rawMake: String? = null,
        rawModel: String? = null,
        rawLensCandidates: List<String?> = emptyList(),
        focalLengthValue: Double? = null,
        focalLength35mmFilmValue: Double? = null,
        uprightFocalLength35mmValue: Double? = null,
        fNumberValue: Double? = null,
        isoRaw: String? = null,
        exposureTimeRaw: String? = null,
        dateTimeOriginalRaw: String? = null,
    ): ExifMetadata {
        val make = rawMake?.trim()?.takeIf { it.isNotEmpty() }
        var model = rawModel?.trim()?.takeIf { it.isNotEmpty() }
        if (make != null && model != null && model.lowercase(Locale.US).startsWith(make.lowercase(Locale.US))) {
            model = model.substring(make.length).trim().takeIf { it.isNotEmpty() }
        }

        val focalLength = focalLengthValue?.takeIf { it > 0.0 }?.let(::formatFocalLength)
        val knownScale = KNOWN_35MM_SCALE_FACTORS["${make.orEmpty()}|${model.orEmpty()}".lowercase(Locale.US)]
        val resolved35mm = focalLength35mmFilmValue?.takeIf { it > 0.0 }
            ?: uprightFocalLength35mmValue?.takeIf { it > 0.0 }
            ?: if (focalLengthValue != null && focalLengthValue > 0.0 && knownScale != null) focalLengthValue * knownScale else null
        val focalLengthIn35mm = resolved35mm?.let(::formatFocalLength)

        val fNumber = fNumberValue?.takeIf { it > 0.0 }?.let(::formatFNumber)

        var lensInfo = rawLensCandidates.firstOrNull { !it.isNullOrBlank() }?.trim()
        if (lensInfo == "8.8-25.7 mm f/2.8" || lensInfo == "8.8-25.7 mm f/1.8-2.8") {
            lensInfo = "24-70mm F1.8-2.8"
        }
        if (lensInfo.isNullOrBlank()) {
            val parts = listOfNotNull(focalLengthIn35mm ?: focalLength, fNumber)
            lensInfo = parts.joinToString(" ").takeIf { it.isNotEmpty() }
        }
        val lensModel = if (model != null && lensInfo != null) {
            lensInfo.replace(model, "").trim().takeIf { it.isNotEmpty() }
        } else {
            lensInfo
        }

        val isoDigits = isoRaw?.let { Regex("""\d+""").find(it)?.value }
        val iso = isoDigits?.let { "ISO$it" }
        val exposureTime = formatExposureTime(exposureTimeRaw)
        val takenAt = formatTakenAt(dateTimeOriginalRaw)

        return ExifMetadata(
            make = make,
            model = model,
            lensModel = lensModel,
            focalLength = focalLength,
            focalLengthIn35mm = focalLengthIn35mm,
            fNumber = fNumber,
            iso = iso,
            exposureTime = exposureTime,
            takenAt = takenAt,
        )
    }

    fun formatFocalLength(value: Double): String {
        val rounded = value.roundToInt()
        return if (abs(value - rounded) < 0.05) {
            "${rounded}mm"
        } else {
            "${String.format(Locale.US, "%.1f", value).trimEnd('0').trimEnd('.')}mm"
        }
    }

    fun formatFNumber(value: Double): String {
        val rounded = value.roundToInt()
        return if (abs(value - rounded) < 0.05) {
            "F$rounded"
        } else {
            "F${String.format(Locale.US, "%.1f", value).trimEnd('0').trimEnd('.')}"
        }
    }

    fun formatExposureTime(raw: String?): String? {
        val trimmed = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        if (trimmed.contains("/")) {
            val parts = trimmed.split("/")
            val n = parts.getOrNull(0)?.toDoubleOrNull()
            val d = parts.getOrNull(1)?.toDoubleOrNull()
            if (n != null && d != null && n > 0.0 && d > 0.0) {
                return formatExposureSeconds(n / d)
            }
        }
        val seconds = trimmed.removeSuffix("s").toDoubleOrNull() ?: return null
        return formatExposureSeconds(seconds)
    }

    private fun formatExposureSeconds(seconds: Double): String? {
        if (!seconds.isFinite() || seconds <= 0.0) return null
        return if (seconds < 0.5) {
            val denom = (1.0 / seconds).roundToInt().coerceAtLeast(1)
            "1/${denom}s"
        } else {
            val rounded = seconds.roundToInt()
            if (abs(seconds - rounded) < 0.05) {
                "${rounded}s"
            } else {
                "${String.format(Locale.US, "%.1f", seconds).trimEnd('0').trimEnd('.')}s"
            }
        }
    }

    fun formatTakenAt(raw: String?): String? {
        val match = raw?.trim()?.let { EXIF_DATE_REGEX.find(it) } ?: return null
        val month = match.groupValues[2].toIntOrNull() ?: return null
        val day = match.groupValues[3].toIntOrNull() ?: return null
        if (month !in 1..12 || day !in 1..31) return null
        return "${match.groupValues[1]}-${match.groupValues[2]}-${match.groupValues[3]} ${match.groupValues[4]}"
    }
}
