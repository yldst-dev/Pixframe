package com.yldst.pixframe.platform

import com.yldst.pixframe.data.SettingsStorage
import com.yldst.pixframe.domain.AppSettings
import com.yldst.pixframe.domain.CollageSettings
import kotlinx.serialization.json.Json
import platform.Foundation.NSLocale
import platform.Foundation.NSUserDefaults
import platform.Foundation.preferredLanguages

class IosSettingsStorage : SettingsStorage {
    private val defaults = NSUserDefaults.standardUserDefaults
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
    }

    override fun loadSettings(): AppSettings {
        val raw = defaults.stringForKey(KEY_SETTINGS) ?: return AppSettings()
        return runCatching { json.decodeFromString<AppSettings>(raw) }.getOrDefault(AppSettings())
    }

    override fun saveSettings(settings: AppSettings) {
        defaults.setObject(json.encodeToString(settings), forKey = KEY_SETTINGS)
    }

    override fun loadCollageSettings(): CollageSettings {
        val raw = defaults.stringForKey(KEY_COLLAGE) ?: return CollageSettings()
        return runCatching { json.decodeFromString<CollageSettings>(raw) }.getOrDefault(CollageSettings())
    }

    override fun saveCollageSettings(settings: CollageSettings) {
        defaults.setObject(json.encodeToString(settings), forKey = KEY_COLLAGE)
    }

    override fun getLastUpdateCheckAt(): Long =
        defaults.doubleForKey(KEY_LAST_UPDATE_CHECK).toLong()

    override fun setLastUpdateCheckAt(timestampMs: Long) {
        defaults.setDouble(timestampMs.toDouble(), forKey = KEY_LAST_UPDATE_CHECK)
    }

    override fun getDismissedUpdateTag(): String? =
        defaults.stringForKey(KEY_DISMISSED_TAG)

    override fun setDismissedUpdateTag(tag: String?) {
        if (tag.isNullOrBlank()) {
            defaults.removeObjectForKey(KEY_DISMISSED_TAG)
        } else {
            defaults.setObject(tag, forKey = KEY_DISMISSED_TAG)
        }
    }

    override fun systemLanguageTag(): String =
        NSLocale.preferredLanguages.firstOrNull()?.toString().orEmpty()

    companion object {
        private const val KEY_SETTINGS = "pixframe_app_settings_v1"
        private const val KEY_COLLAGE = "pixframe_collage_settings_v1"
        private const val KEY_LAST_UPDATE_CHECK = "pixframe_last_update_check_v1"
        private const val KEY_DISMISSED_TAG = "pixframe_dismissed_update_tag_v1"
    }
}
