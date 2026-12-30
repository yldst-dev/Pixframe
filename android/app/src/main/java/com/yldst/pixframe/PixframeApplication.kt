package com.yldst.pixframe

import android.app.Application
import com.yldst.pixframe.data.media.NativeMediaManager
import com.yldst.pixframe.data.settings.SettingsRepository
import com.yldst.pixframe.data.update.AppUpdateManager
import com.yldst.pixframe.engine.render.FontRegistry
import com.yldst.pixframe.engine.render.MakerLogoRegistry
import com.yldst.pixframe.ui.haptics.PixHaptics

class PixframeApplication : Application() {
    lateinit var settingsRepository: SettingsRepository
        private set
    lateinit var mediaManager: NativeMediaManager
        private set
    lateinit var fontRegistry: FontRegistry
        private set
    lateinit var makerLogoRegistry: MakerLogoRegistry
        private set
    lateinit var haptics: PixHaptics
        private set
    lateinit var updateManager: AppUpdateManager
        private set

    override fun onCreate() {
        super.onCreate()
        settingsRepository = SettingsRepository(this)
        mediaManager = NativeMediaManager(this)
        fontRegistry = FontRegistry(assets)
        makerLogoRegistry = MakerLogoRegistry(assets)
        haptics = PixHaptics(this)
        updateManager = AppUpdateManager(this)
    }
}
