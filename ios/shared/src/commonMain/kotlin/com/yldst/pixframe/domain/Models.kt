package com.yldst.pixframe.domain

import kotlinx.serialization.Serializable
import kotlin.math.roundToLong

@Serializable
data class ExifMetadata(
    val make: String? = null,
    val model: String? = null,
    val lensModel: String? = null,
    val focalLength: String? = null,
    val focalLengthIn35mm: String? = null,
    val fNumber: String? = null,
    val iso: String? = null,
    val exposureTime: String? = null,
    val takenAt: String? = null,
)

@Serializable
data class MetadataPreset(
    val id: String,
    val name: String,
    val make: String = "",
    val model: String = "",
    val lensModel: String = "",
    val focalLength: String = "",
    val focalLengthIn35mm: String = "",
    val fNumber: String = "",
    val iso: String = "",
    val exposureTime: String = "",
    val takenAt: String = "",
)

data class PhotoItem(
    val id: String,
    val localPath: String,
    val fileName: String,
    val mimeType: String,
    val sourceSizeBytes: Long,
    val width: Int,
    val height: Int,
    val exif: ExifMetadata,
)

enum class ExportFormat(val mimeType: String, val extension: String) {
    JPEG("image/jpeg", "jpg"),
    PNG("image/png", "png"),
}

enum class FocalLengthMode {
    EQUIVALENT_35MM,
    ACTUAL,
    CROP_FACTOR,
}

enum class AppThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

enum class MaterialYouAccent {
    COBALT,
    SAGE,
    TERRACOTTA,
    PLUM,
    SLATE,
}

@Serializable
data class AppSettings(
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val accent: MaterialYouAccent = MaterialYouAccent.COBALT,
    val enableHaptics: Boolean = true,
    val autoCheckUpdates: Boolean = true,
    val languageTag: String = "",
    val selectedThemeId: String = "Strap",
    val themeDarkMode: Boolean = false,
    val exportFormat: ExportFormat = ExportFormat.JPEG,
    val jpegQuality: Int = 95,
    val maintainExif: Boolean = true,
    val enableFixedWidth: Boolean = false,
    val fixedImageWidth: Int = 1920,
    val aspectRatio: String = "free",
    val cropToFill: Boolean = true,
    val showCameraMaker: Boolean = true,
    val showCameraModel: Boolean = true,
    val showLensModel: Boolean = true,
    val overrideCameraMaker: String = "",
    val overrideCameraModel: String = "",
    val overrideLensModel: String = "",
    val focalLengthMode: FocalLengthMode = FocalLengthMode.EQUIVALENT_35MM,
    val focalLengthRatio: Double = 1.0,
    val hideExposureMeter: Boolean = false,
    val dateNotation: String = "2001/01/01 01:01:01",
    val enableWatermark: Boolean = false,
    val watermarkText: String = "",
    val activePresetId: String? = null,
    val presets: List<MetadataPreset> = emptyList(),
    val themeOptions: Map<String, String> = emptyMap(),
) {
    val activePreset: MetadataPreset?
        get() = activePresetId?.let { id -> presets.firstOrNull { it.id == id } }

    fun resolveMake(exif: ExifMetadata): String {
        if (!showCameraMaker) return ""
        return firstNonBlank(activePreset?.make, overrideCameraMaker, exif.make)
    }

    fun resolveModel(exif: ExifMetadata): String {
        if (!showCameraModel) return ""
        return firstNonBlank(activePreset?.model, overrideCameraModel, exif.model)
    }

    fun resolveLensModel(exif: ExifMetadata): String {
        if (!showLensModel) return ""
        return firstNonBlank(activePreset?.lensModel, overrideLensModel, exif.lensModel)
    }

    fun resolveFocalLength(exif: ExifMetadata): String {
        val preset = activePreset
        return when (focalLengthMode) {
            FocalLengthMode.CROP_FACTOR -> {
                val raw = firstNonBlank(preset?.focalLength, exif.focalLength)
                val parsed = Regex("""[\d.]+""").find(raw)?.value?.toDoubleOrNull()
                if (parsed == null || parsed <= 0.0) "" else "${(parsed * focalLengthRatio).roundToLong()}mm"
            }

            FocalLengthMode.ACTUAL -> firstNonBlank(preset?.focalLength, exif.focalLength)
            FocalLengthMode.EQUIVALENT_35MM -> firstNonBlank(
                preset?.focalLengthIn35mm,
                exif.focalLengthIn35mm,
                preset?.focalLength,
                exif.focalLength,
            )
        }
    }

    fun resolveFNumber(exif: ExifMetadata): String =
        firstNonBlank(activePreset?.fNumber, exif.fNumber)

    fun resolveIso(exif: ExifMetadata): String =
        firstNonBlank(activePreset?.iso, exif.iso)

    fun resolveExposureTime(exif: ExifMetadata): String =
        firstNonBlank(activePreset?.exposureTime, exif.exposureTime)

    fun resolveTakenAt(exif: ExifMetadata): String {
        if (dateNotation == "empty") return ""
        val raw = firstNonBlank(activePreset?.takenAt, exif.takenAt)
        val dt = parseTakenAt(raw) ?: return ""
        return formatDateNotation(dt, dateNotation)
    }

    fun rawMake(exif: ExifMetadata): String? =
        activePreset?.make?.takeIf { it.isNotBlank() } ?: exif.make

    fun rawModel(exif: ExifMetadata): String? =
        activePreset?.model?.takeIf { it.isNotBlank() } ?: exif.model
}

@Serializable
data class CollageSettings(
    val backgroundColor: String = "#ffffff",
    val ratio: String = "4:5",
    val rows: Int = 2,
    val columns: Int = 2,
    val paddingTop: Int = 100,
    val paddingBottom: Int = 100,
    val paddingLeft: Int = 100,
    val paddingRight: Int = 100,
    val spacing: Int = 50,
)

data class ExportProgress(
    val current: Int = 0,
    val total: Int = 0,
    val currentFileName: String = "",
    val isCancelling: Boolean = false,
)

sealed interface ThemeOption {
    val id: String
    val defaultValue: String

    data class Color(override val id: String, override val defaultValue: String) : ThemeOption
    data class Toggle(override val id: String, val defaultBool: Boolean) : ThemeOption {
        override val defaultValue: String = defaultBool.toString()
    }

    data class Number(
        override val id: String,
        val defaultInt: Int,
        val min: Int = 0,
        val max: Int = 2000,
        val isPx: Boolean = true,
    ) : ThemeOption {
        override val defaultValue: String = defaultInt.toString()
    }

    data class Slider(
        override val id: String,
        val defaultFloat: Float,
        val min: Float,
        val max: Float,
        val step: Float,
    ) : ThemeOption {
        override val defaultValue: String = defaultFloat.toString()
    }

    data class Select(
        override val id: String,
        val options: List<String>,
        override val defaultValue: String,
    ) : ThemeOption

    data class Text(
        override val id: String,
        override val defaultValue: String,
        val isTemplate: Boolean = false,
    ) : ThemeOption
}

object SupportedValues {
    val ASPECT_RATIOS = listOf("free", "1:1", "4:5", "9:16", "5:4", "16:9")
    val WIDTH_PRESETS = listOf(1080, 1920, 2560, 3840)
    val TEMPLATE_TAGS = listOf("MAKER", "BODY", "LENS", "ISO", "MM", "F", "SEC", "TAKEN_AT")
    val FONT_FAMILIES = listOf("Barlow", "digital-7", "poxel", "din-alternate-bold", "pretendard")
    val DATE_NOTATIONS = listOf(
        "empty",
        "2001/01/01 01:01:01",
        "2001-01-01 01:01:01",
        "2001년 01월 01일 01시 01분",
        "2001年01月01日 01時01分",
        "2001/01/01",
        "2001-01-01",
        "2001년 01월 01일",
        "2001年01月01日",
        "Jan 1, 2001",
    )
    val COLOR_PRESETS = listOf(
        "#ffffff",
        "#f4f4f5",
        "#1f1f1f",
        "#000000",
        "#ffa500",
        "#e63946",
        "#2563eb",
        "#16a34a",
    )
}

data class SimpleDateTime(
    val year: Int,
    val month: Int,
    val day: Int,
    val hour: Int,
    val minute: Int,
    val second: Int,
)

private fun firstNonBlank(vararg values: String?): String =
    values.firstOrNull { !it.isNullOrBlank() }?.trim().orEmpty()

private val DATE_REGEX = Regex("""^(\d{4})[-:/](\d{2})[-:/](\d{2})(?:[T ](\d{2}):(\d{2})(?::(\d{2}))?)?""")
private val MONTH_ABBR = arrayOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

fun parseTakenAt(raw: String?): SimpleDateTime? {
    val trimmed = raw?.trim() ?: return null
    if (trimmed.isEmpty()) return null
    val m = DATE_REGEX.find(trimmed) ?: return null
    val year = m.groupValues[1].toIntOrNull() ?: return null
    val month = m.groupValues[2].toIntOrNull() ?: return null
    val day = m.groupValues[3].toIntOrNull() ?: return null
    val hour = m.groupValues[4].toIntOrNull() ?: 0
    val minute = m.groupValues[5].toIntOrNull() ?: 0
    val second = m.groupValues[6].toIntOrNull() ?: 0
    if (month !in 1..12 || day !in 1..31 || hour !in 0..23 || minute !in 0..59 || second !in 0..59) return null
    return SimpleDateTime(year, month, day, hour, minute, second)
}

private fun pad2(v: Int): String = if (v < 10) "0$v" else "$v"

fun formatDateNotation(dt: SimpleDateTime, notation: String): String {
    val y = dt.year.toString().padStart(4, '0')
    val mo = pad2(dt.month)
    val d = pad2(dt.day)
    val h = pad2(dt.hour)
    val mi = pad2(dt.minute)
    val s = pad2(dt.second)
    return when (notation) {
        "2001/01/01 01:01:01" -> "$y/$mo/$d $h:$mi:$s"
        "2001-01-01 01:01:01" -> "$y-$mo-$d $h:$mi:$s"
        "2001年01月01日 01時01分" -> "${y}年${mo}月${d}日 ${h}時${mi}分"
        "2001년 01월 01일 01시 01분" -> "${y}년 ${mo}월 ${d}일 ${h}시 ${mi}분"
        "2001/01/01" -> "$y/$mo/$d"
        "2001-01-01" -> "$y-$mo-$d"
        "2001年01月01日" -> "${y}年${mo}月${d}日"
        "2001년 01월 01일" -> "${y}년 ${mo}월 ${d}일"
        "Jan 1, 2001" -> "${MONTH_ABBR[dt.month - 1]} ${dt.day}, $y"
        else -> ""
    }
}
