package com.yldst.pixframe.data.settings

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.yldst.pixframe.domain.AppSettings
import com.yldst.pixframe.domain.CollageSettings
import com.yldst.pixframe.domain.ExportFormat
import com.yldst.pixframe.domain.FocalLengthMode
import com.yldst.pixframe.domain.MetadataPreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.util.UUID

private val Context.pixframeDataStore by preferencesDataStore(name = "pixframe_prefs")

class SettingsRepository(private val context: Context) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
    }

    private val settingsKey = stringPreferencesKey("app_settings_v1")
    private val collageKey = stringPreferencesKey("collage_settings_v1")
    private val migratedKey = booleanPreferencesKey("migrated_capacitor_v1")

    val settings: Flow<AppSettings> = context.pixframeDataStore.data.map { prefs ->
        prefs[settingsKey]?.let { raw ->
            runCatching { json.decodeFromString<AppSettings>(raw) }.getOrNull()
        } ?: AppSettings()
    }

    val collageSettings: Flow<CollageSettings> = context.pixframeDataStore.data.map { prefs ->
        prefs[collageKey]?.let { raw ->
            runCatching { json.decodeFromString<CollageSettings>(raw) }.getOrNull()
        } ?: CollageSettings()
    }

    suspend fun updateSettings(transform: (AppSettings) -> AppSettings) {
        context.pixframeDataStore.edit { prefs ->
            val current = prefs[settingsKey]?.let {
                runCatching { json.decodeFromString<AppSettings>(it) }.getOrNull()
            } ?: AppSettings()
            prefs[settingsKey] = json.encodeToString(transform(current))
        }
    }

    suspend fun updateCollageSettings(transform: (CollageSettings) -> CollageSettings) {
        context.pixframeDataStore.edit { prefs ->
            val current = prefs[collageKey]?.let {
                runCatching { json.decodeFromString<CollageSettings>(it) }.getOrNull()
            } ?: CollageSettings()
            prefs[collageKey] = json.encodeToString(transform(current))
        }
    }

    suspend fun migrateFromCapacitorIfNeeded() {
        val alreadyMigrated = context.pixframeDataStore.data.first()[migratedKey] == true
        if (alreadyMigrated) return
        val legacy = context.getSharedPreferences("CapacitorStorage", Context.MODE_PRIVATE)
        if (legacy.all.isEmpty()) {
            context.pixframeDataStore.edit { it[migratedKey] = true }
            return
        }

        val presets = parseLegacyPresets(legacy.getString("overridableMetadata", null))
        val legacyPresetIndex = legacy.getString("overrideMetadataIndex", null)?.toIntOrNull()
        val activePresetId = legacyPresetIndex?.let { presets.getOrNull(it)?.id }
        val legacyOptions = parseLegacyThemeOptions(legacy.getString("option", null))

        val focalRatioMode = legacy.getString("focalLengthRatioMode", null)?.toBooleanStrictOrNull() ?: false
        val focal35mmMode = legacy.getString("focalLength35mmMode", null)?.toBooleanStrictOrNull() ?: true
        val focalMode = when {
            focalRatioMode -> FocalLengthMode.CROP_FACTOR
            focal35mmMode -> FocalLengthMode.EQUIVALENT_35MM
            else -> FocalLengthMode.ACTUAL
        }
        val exportToJpeg = legacy.getString("exportToJpeg", null)?.toBooleanStrictOrNull() ?: true
        val quality = ((legacy.getString("quality", null)?.toFloatOrNull() ?: 0.95f) * 100f).toInt().coerceIn(10, 100)

        context.pixframeDataStore.edit { prefs ->
            if (prefs[settingsKey] == null) {
                val migrated = AppSettings(
                    selectedThemeId = legacy.getString("selectedThemeName", null)?.takeIf { it.isNotBlank() } ?: "Strap",
                    themeDarkMode = legacy.getString("themeDarkMode", null)?.toBooleanStrictOrNull() ?: false,
                    exportFormat = if (exportToJpeg) ExportFormat.JPEG else ExportFormat.PNG,
                    jpegQuality = quality,
                    maintainExif = legacy.getString("maintainExif", null)?.toBooleanStrictOrNull() ?: true,
                    enableFixedWidth = legacy.getString("enableFixImageWidth", null)?.toBooleanStrictOrNull() ?: false,
                    fixedImageWidth = legacy.getString("fixImageWidth", null)?.toIntOrNull()?.coerceIn(100, 4096) ?: 1920,
                    aspectRatio = legacy.getString("ratio", null)?.takeIf { it.isNotBlank() } ?: "free",
                    cropToFill = !(legacy.getString("notCroppedMode", null)?.toBooleanStrictOrNull() ?: false),
                    showCameraMaker = legacy.getString("showCameraMaker", null)?.toBooleanStrictOrNull() ?: true,
                    showCameraModel = legacy.getString("showCameraModel", null)?.toBooleanStrictOrNull() ?: true,
                    showLensModel = legacy.getString("showLensModel", null)?.toBooleanStrictOrNull() ?: true,
                    overrideCameraMaker = legacy.getString("overrideCameraMaker", null).orEmpty(),
                    overrideCameraModel = legacy.getString("overrideCameraModel", null).orEmpty(),
                    overrideLensModel = legacy.getString("overrideLensModel", null).orEmpty(),
                    focalLengthMode = focalMode,
                    focalLengthRatio = legacy.getString("focalLengthRatio", null)?.toDoubleOrNull()?.coerceAtLeast(0.1) ?: 1.0,
                    hideExposureMeter = legacy.getString("disableExposureMeter", null)?.toBooleanStrictOrNull() ?: false,
                    dateNotation = legacy.getString("dateNotation", null)?.takeIf { it.isNotBlank() } ?: "2001/01/01 01:01:01",
                    enableWatermark = legacy.getString("fixWatermark", null)?.toBooleanStrictOrNull() ?: false,
                    watermarkText = legacy.getString("watermark", null).orEmpty(),
                    activePresetId = activePresetId,
                    presets = presets,
                    themeOptions = legacyOptions,
                )
                prefs[settingsKey] = json.encodeToString(migrated)
            }
            prefs[migratedKey] = true
        }
    }

    private fun parseLegacyPresets(raw: String?): List<MetadataPreset> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            json.parseToJsonElement(raw).jsonArray.mapNotNull { el ->
                val obj = el as? JsonObject ?: return@mapNotNull null
                fun s(k: String) = obj[k]?.jsonPrimitive?.content.orEmpty()
                val name = s("name").ifBlank { s("model").ifBlank { "Preset" } }
                MetadataPreset(
                    id = UUID.randomUUID().toString(),
                    name = name,
                    make = s("make"),
                    model = s("model"),
                    lensModel = s("lensModel"),
                    focalLength = s("focalLength"),
                    focalLengthIn35mm = s("focalLengthIn35mm"),
                    fNumber = s("fNumber"),
                    iso = s("iso"),
                    exposureTime = s("exposureTime"),
                    takenAt = s("takenAt"),
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun parseLegacyThemeOptions(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val out = linkedMapOf<String, String>()
            json.parseToJsonElement(raw).jsonArray.forEach { entry ->
                val pair = entry as? JsonArray ?: return@forEach
                if (pair.size >= 2) {
                    val k = pair[0].jsonPrimitive.content
                    val v = pair[1].jsonPrimitive.content
                    out[k] = v
                }
            }
            out
        }.getOrDefault(emptyMap())
    }
}
