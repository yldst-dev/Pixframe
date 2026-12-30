package com.yldst.pixframe.data.settings

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.yldst.pixframe.domain.AppSettings
import com.yldst.pixframe.domain.CollageSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

private val Context.pixframeDataStore by preferencesDataStore(name = "pixframe_prefs")

class SettingsRepository(private val context: Context) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
    }

    private val settingsKey = stringPreferencesKey("app_settings_v1")
    private val collageKey = stringPreferencesKey("collage_settings_v1")
    private val lastUpdateCheckKey = longPreferencesKey("last_update_check_at_v1")
    private val dismissedUpdateTagKey = stringPreferencesKey("dismissed_update_tag_v1")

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

    suspend fun getLastUpdateCheckAt(): Long =
        context.pixframeDataStore.data.first()[lastUpdateCheckKey] ?: 0L

    suspend fun setLastUpdateCheckAt(timestampMs: Long) {
        context.pixframeDataStore.edit { prefs ->
            prefs[lastUpdateCheckKey] = timestampMs
        }
    }

    suspend fun getDismissedUpdateTag(): String? =
        context.pixframeDataStore.data.first()[dismissedUpdateTagKey]

    suspend fun setDismissedUpdateTag(tag: String?) {
        context.pixframeDataStore.edit { prefs ->
            if (tag.isNullOrBlank()) {
                prefs.remove(dismissedUpdateTagKey)
            } else {
                prefs[dismissedUpdateTagKey] = tag
            }
        }
    }
}
