package com.yldst.pixframe.domain

import kotlinx.serialization.Serializable
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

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
    val uriString: String,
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

@Serializable
data class AppSettings(
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val useDynamicColor: Boolean = true,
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
                if (parsed == null || parsed <= 0.0) "" else "${Math.round(parsed * focalLengthRatio)}mm"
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

private fun firstNonBlank(vararg values: String?): String =
    values.firstOrNull { !it.isNullOrBlank() }?.trim().orEmpty()

private val DATE_REGEX = Regex("""^(\d{4})[-:/](\d{2})[-:/](\d{2})(?:[T ](\d{2}):(\d{2})(?::(\d{2}))?)?""")

fun parseTakenAt(raw: String?): LocalDateTime? {
    val trimmed = raw?.trim() ?: return null
    if (trimmed.isEmpty()) return null
    val m = DATE_REGEX.find(trimmed) ?: return null
    val year = m.groupValues[1].toIntOrNull() ?: return null
    val month = m.groupValues[2].toIntOrNull() ?: return null
    val day = m.groupValues[3].toIntOrNull() ?: return null
    val hour = m.groupValues[4].toIntOrNull() ?: 0
    val minute = m.groupValues[5].toIntOrNull() ?: 0
    val second = m.groupValues[6].toIntOrNull() ?: 0
    return runCatching { LocalDateTime.of(year, month, day, hour, minute, second) }.getOrNull()
}

fun formatDateNotation(dt: LocalDateTime, notation: String): String = when (notation) {
    "2001/01/01 01:01:01" -> dt.format(DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm:ss", Locale.US))
    "2001-01-01 01:01:01" -> dt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss", Locale.US))
    "2001年01月01日 01時01分" -> dt.format(DateTimeFormatter.ofPattern("yyyy年MM月dd日 HH時mm分", Locale.JAPAN))
    "2001년 01월 01일 01시 01분" -> dt.format(DateTimeFormatter.ofPattern("yyyy년 MM월 dd일 HH시 mm분", Locale.KOREA))
    "2001/01/01" -> dt.format(DateTimeFormatter.ofPattern("yyyy/MM/dd", Locale.US))
    "2001-01-01" -> dt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.US))
    "2001年01月01日" -> dt.format(DateTimeFormatter.ofPattern("yyyy年MM月dd日", Locale.JAPAN))
    "2001년 01월 01일" -> dt.format(DateTimeFormatter.ofPattern("yyyy년 MM월 dd일", Locale.KOREA))
    "Jan 1, 2001" -> dt.format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US))
    else -> ""
}
