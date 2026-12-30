package com.yldst.pixframe

import com.yldst.pixframe.data.ExportFilePayload
import com.yldst.pixframe.data.UpdateCheckResult
import com.yldst.pixframe.data.update.UpdateInfo
import com.yldst.pixframe.domain.AppSettings
import com.yldst.pixframe.domain.CollageSettings
import com.yldst.pixframe.domain.PhotoItem
import com.yldst.pixframe.domain.SupportedValues
import com.yldst.pixframe.domain.ThemeOption
import com.yldst.pixframe.engine.exif.ZipArchiveBuilder
import com.yldst.pixframe.engine.exif.ZipEntryData
import com.yldst.pixframe.engine.render.CanvasSandbox
import com.yldst.pixframe.engine.render.CollageRenderer
import com.yldst.pixframe.engine.render.FontRegistry
import com.yldst.pixframe.engine.render.MakerLogoRegistry
import com.yldst.pixframe.engine.render.ThemeRegistry
import com.yldst.pixframe.platform.IosBundleAssets
import com.yldst.pixframe.platform.IosHaptics
import com.yldst.pixframe.platform.IosMediaBridge
import com.yldst.pixframe.platform.IosSettingsStorage
import com.yldst.pixframe.platform.IosUpdateClient
import com.yldst.pixframe.platform.toNSData
import com.yldst.pixframe.ui.PixStrings
import com.yldst.pixframe.ui.resolveStrings
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import platform.UIKit.UIImage
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

data class ThemeDescriptor(
    val id: String,
    val supportsDarkMode: Boolean,
    val options: List<ThemeOption>,
)

data class UpdateOutcome(
    val status: String,
    val info: UpdateInfo?,
    val appVersionName: String,
)

data class BatchSaveOutcome(
    val savedCount: Int,
    val failedCount: Int,
    val cancelled: Boolean,
)

class PixframeEngine {
    private val assets = IosBundleAssets()
    private val fonts = FontRegistry(assets)
    private val logos = MakerLogoRegistry(assets)
    private val media = IosMediaBridge()
    private val storage = IosSettingsStorage()
    private val haptics = IosHaptics()
    private val updater = IosUpdateClient()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
    }

    private val previewSourceCache = LinkedHashMap<String, Image>()
    private val cacheMutex = Mutex()
    private var exportJob: Job? = null

    val appVersionName: String
        get() = updater.appVersionName

    val aspectRatios: List<String>
        get() = SupportedValues.ASPECT_RATIOS

    val widthPresets: List<Int>
        get() = SupportedValues.WIDTH_PRESETS

    val templateTags: List<String>
        get() = SupportedValues.TEMPLATE_TAGS

    val fontFamilies: List<String>
        get() = SupportedValues.FONT_FAMILIES

    val dateNotations: List<String>
        get() = SupportedValues.DATE_NOTATIONS

    val colorPresets: List<String>
        get() = SupportedValues.COLOR_PRESETS

    fun allThemes(): List<ThemeDescriptor> = ThemeRegistry.all.map {
        ThemeDescriptor(id = it.id, supportsDarkMode = it.supportsDarkMode, options = it.options)
    }

    fun stringsFor(languageTag: String): PixStrings =
        resolveStrings(languageTag, storage.systemLanguageTag())

    fun loadSettingsJson(): String {
        val loaded = storage.loadSettings()
        haptics.enabled = loaded.enableHaptics
        return json.encodeToString(loaded)
    }

    fun saveSettingsJson(rawJson: String) {
        val parsed = decodeSettings(rawJson)
        haptics.enabled = parsed.enableHaptics
        storage.saveSettings(parsed)
    }

    fun loadCollageSettingsJson(): String =
        json.encodeToString(storage.loadCollageSettings())

    fun saveCollageSettingsJson(rawJson: String) {
        storage.saveCollageSettings(decodeCollageSettings(rawJson))
    }

    fun setHapticsEnabled(enabled: Boolean) {
        haptics.enabled = enabled
    }

    fun triggerHaptic(kind: String) {
        when (kind) {
            "tick" -> haptics.tick()
            "click" -> haptics.click()
            "expand" -> haptics.expand()
            "collapse" -> haptics.collapse()
            "confirm" -> haptics.confirm()
            "error" -> haptics.error()
            "delete" -> haptics.delete()
            "boundary" -> haptics.boundary()
        }
    }

    fun pickFromPhotos(onComplete: (List<PhotoItem>) -> Unit) {
        scope.launch {
            val items = runCatching { media.pickFromPhotos() }.getOrDefault(emptyList())
            onMain { onComplete(items) }
        }
    }

    fun pickFromFiles(onComplete: (List<PhotoItem>) -> Unit) {
        scope.launch {
            val items = runCatching { media.pickFromFiles() }.getOrDefault(emptyList())
            onMain { onComplete(items) }
        }
    }

    fun inspectIncomingFile(path: String, onComplete: (PhotoItem?) -> Unit) {
        scope.launch {
            val item = runCatching { media.inspectLocalFile(path) }.getOrNull()
            onMain { onComplete(item) }
        }
    }

    fun evictPhotos(paths: List<String>) {
        scope.launch {
            cacheMutex.withLock {
                paths.forEach { path ->
                    previewSourceCache.remove(path)?.close()
                }
            }
            media.cleanupTempFiles(paths)
        }
    }

    fun renderThumbnail(photo: PhotoItem, maxEdge: Int, onComplete: (UIImage?) -> Unit) {
        scope.launch {
            val uiImage = runCatching {
                val img = media.decodeSkiaImage(photo.localPath, maxEdge.coerceIn(96, 512)) ?: return@runCatching null
                try {
                    skiaToUiImage(img, jpegQuality = 88)
                } finally {
                    img.close()
                }
            }.getOrNull()
            onMain { onComplete(uiImage) }
        }
    }

    fun renderPhotoPreview(
        photo: PhotoItem,
        settingsJson: String,
        outputScale: Float,
        onComplete: (UIImage?) -> Unit,
    ) {
        scope.launch {
            val settings = decodeSettings(settingsJson)
            val uiImage = runCatching {
                cacheMutex.withLock {
                    val src = loadPreviewSourceLocked(photo.localPath) ?: return@runCatching null
                    val rendered = ThemeRegistry.render(
                        source = src,
                        photo = photo,
                        settings = settings,
                        fonts = fonts,
                        logos = logos,
                        outputScale = outputScale.coerceIn(0.18f, 0.55f),
                        applyFixedWidth = false,
                    )
                    try {
                        skiaToUiImage(rendered, jpegQuality = 92)
                    } finally {
                        rendered.close()
                    }
                }
            }.getOrNull()
            onMain { onComplete(uiImage) }
        }
    }

    fun renderCollagePreview(
        photos: List<PhotoItem>,
        collageSettingsJson: String,
        onComplete: (UIImage?) -> Unit,
    ) {
        scope.launch {
            val collageSettings = decodeCollageSettings(collageSettingsJson)
            val uiImage = runCatching {
                if (photos.isEmpty()) return@runCatching null
                cacheMutex.withLock {
                    val decoded = photos.mapNotNull { loadPreviewSourceLocked(it.localPath) }
                    if (decoded.isEmpty()) return@runCatching null
                    val rendered = CollageRenderer.render(
                        images = decoded,
                        settings = collageSettings,
                        outputScale = 0.34f,
                    )
                    try {
                        skiaToUiImage(rendered, jpegQuality = 92)
                    } finally {
                        rendered.close()
                    }
                }
            }.getOrNull()
            onMain { onComplete(uiImage) }
        }
    }

    fun saveBatchToLibrary(
        photos: List<PhotoItem>,
        settingsJson: String,
        onProgress: (Int, Int, String) -> Unit,
        onComplete: (BatchSaveOutcome) -> Unit,
    ) {
        exportJob?.cancel()
        exportJob = scope.launch {
            val settings = decodeSettings(settingsJson)
            var saved = 0
            var failed = 0
            var cancelled = false
            try {
                photos.forEachIndexed { index, photo ->
                    onMain { onProgress(index + 1, photos.size, photo.fileName) }
                    val payload = renderFullExport(photo, settings)
                    if (payload == null) {
                        failed += 1
                    } else {
                        val ok = media.saveToPhotos(payload.fileName, payload.mimeType, payload.bytes)
                        if (ok) saved += 1 else failed += 1
                    }
                }
            } catch (_: CancellationException) {
                cancelled = true
            } catch (_: Throwable) {
                failed += 1
            } finally {
                onMain { onComplete(BatchSaveOutcome(saved, failed, cancelled)) }
            }
        }
    }

    fun sharePhotos(
        photos: List<PhotoItem>,
        settingsJson: String,
        asZip: Boolean,
        onProgress: (Int, Int, String) -> Unit,
        onComplete: (Boolean) -> Unit,
    ) {
        exportJob?.cancel()
        exportJob = scope.launch {
            val settings = decodeSettings(settingsJson)
            val ok = try {
                val payloads = mutableListOf<ExportFilePayload>()
                photos.forEachIndexed { index, photo ->
                    onMain { onProgress(index + 1, photos.size, photo.fileName) }
                    val item = renderFullExport(photo, settings)
                    if (item != null) payloads += item
                }
                if (payloads.isEmpty()) {
                    false
                } else if (asZip) {
                    val zipBytes = ZipArchiveBuilder.buildStoredZip(
                        payloads.map { ZipEntryData(it.fileName, it.bytes) },
                    )
                    media.shareFiles(
                        listOf(ExportFilePayload("pixframe_export.zip", "application/zip", zipBytes)),
                    )
                } else {
                    media.shareFiles(payloads)
                }
            } catch (_: CancellationException) {
                false
            } catch (_: Throwable) {
                false
            }
            onMain { onComplete(ok) }
        }
    }

    fun saveCollageToLibrary(
        photos: List<PhotoItem>,
        collageSettingsJson: String,
        settingsJson: String,
        onComplete: (Boolean) -> Unit,
    ) {
        exportJob?.cancel()
        exportJob = scope.launch {
            val collageSettings = decodeCollageSettings(collageSettingsJson)
            val settings = decodeSettings(settingsJson)
            val ok = runCatching {
                val payload = renderFullCollage(photos, collageSettings, settings) ?: return@runCatching false
                media.saveToPhotos(payload.fileName, payload.mimeType, payload.bytes)
            }.getOrDefault(false)
            onMain { onComplete(ok) }
        }
    }

    fun shareCollage(
        photos: List<PhotoItem>,
        collageSettingsJson: String,
        settingsJson: String,
        onComplete: (Boolean) -> Unit,
    ) {
        exportJob?.cancel()
        exportJob = scope.launch {
            val collageSettings = decodeCollageSettings(collageSettingsJson)
            val settings = decodeSettings(settingsJson)
            val ok = runCatching {
                val payload = renderFullCollage(photos, collageSettings, settings) ?: return@runCatching false
                media.shareFiles(listOf(payload))
            }.getOrDefault(false)
            onMain { onComplete(ok) }
        }
    }

    fun cancelExport() {
        exportJob?.cancel()
        exportJob = null
    }

    fun shouldAutoCheckUpdates(settingsJson: String): Boolean {
        val settings = decodeSettings(settingsJson)
        if (!settings.autoCheckUpdates) return false
        val last = storage.getLastUpdateCheckAt()
        val now = media.currentTimeMillis()
        return now - last >= AUTO_UPDATE_INTERVAL_MS
    }

    fun checkForUpdates(manual: Boolean, onComplete: (UpdateOutcome) -> Unit) {
        scope.launch {
            val now = media.currentTimeMillis()
            val result = runCatching { updater.checkLatestRelease() }.getOrDefault(UpdateCheckResult.Failed)
            val outcome = when (result) {
                is UpdateCheckResult.UpdateAvailable -> {
                    storage.setLastUpdateCheckAt(now)
                    val dismissed = storage.getDismissedUpdateTag()
                    if (!manual && dismissed == result.info.tagName) {
                        UpdateOutcome("up_to_date", null, updater.appVersionName)
                    } else {
                        UpdateOutcome("available", result.info, updater.appVersionName)
                    }
                }

                UpdateCheckResult.UpToDate -> {
                    storage.setLastUpdateCheckAt(now)
                    UpdateOutcome("up_to_date", null, updater.appVersionName)
                }

                UpdateCheckResult.Failed -> UpdateOutcome("failed", null, updater.appVersionName)
            }
            onMain { onComplete(outcome) }
        }
    }

    fun openAltStoreOrRelease(info: UpdateInfo): Boolean =
        updater.openAltStoreOrRelease(info)

    fun openReleasePage(url: String): Boolean =
        updater.openReleasePage(url)

    fun dismissUpdateTag(tag: String) {
        storage.setDismissedUpdateTag(tag)
    }

    private suspend fun loadPreviewSourceLocked(path: String): Image? {
        previewSourceCache[path]?.let { return it }
        val decoded = media.decodeSkiaImage(path, 1800) ?: return null
        if (previewSourceCache.size >= 8) {
            val oldestKey = previewSourceCache.keys.firstOrNull()
            if (oldestKey != null) {
                previewSourceCache.remove(oldestKey)?.close()
            }
        }
        previewSourceCache[path] = decoded
        return decoded
    }

    private suspend fun renderFullExport(photo: PhotoItem, settings: AppSettings): ExportFilePayload? {
        val fullSrc = media.decodeSkiaImage(photo.localPath, 4096) ?: return null
        val sourceBytes = if (settings.maintainExif) media.readSourceBytes(photo.localPath) else null
        return try {
            val rendered = ThemeRegistry.render(
                source = fullSrc,
                photo = photo,
                settings = settings,
                fonts = fonts,
                logos = logos,
                outputScale = 1f,
                applyFixedWidth = settings.enableFixedWidth,
            )
            val baseName = photo.fileName.substringBeforeLast('.').ifBlank { "pixframe" } + "_framed"
            val encoded = CanvasSandbox.encodeWithExifAndSizeGuard(
                rendered = rendered,
                photo = photo,
                sourceBytes = sourceBytes,
                settings = settings,
                baseName = baseName,
            )
            ExportFilePayload(encoded.fileName, encoded.format.mimeType, encoded.bytes)
        } finally {
            fullSrc.close()
        }
    }

    private suspend fun renderFullCollage(
        photos: List<PhotoItem>,
        collageSettings: CollageSettings,
        settings: AppSettings,
    ): ExportFilePayload? {
        if (photos.isEmpty()) return null
        val decoded = mutableListOf<Image>()
        return try {
            for (photo in photos) {
                val img = media.decodeSkiaImage(photo.localPath, 2400)
                if (img != null) decoded += img
            }
            if (decoded.isEmpty()) return null
            val rendered = CollageRenderer.render(decoded, collageSettings, outputScale = 1f)
            try {
                val encoded = CanvasSandbox.encodeImage(rendered, settings.exportFormat, settings.jpegQuality)
                val ext = settings.exportFormat.extension
                ExportFilePayload("pixframe_collage.$ext", settings.exportFormat.mimeType, encoded)
            } finally {
                rendered.close()
            }
        } finally {
            decoded.forEach { it.close() }
        }
    }

    private fun decodeSettings(raw: String): AppSettings =
        runCatching { json.decodeFromString<AppSettings>(raw) }.getOrDefault(AppSettings())

    private fun decodeCollageSettings(raw: String): CollageSettings =
        runCatching { json.decodeFromString<CollageSettings>(raw) }.getOrDefault(CollageSettings())

    @OptIn(ExperimentalForeignApi::class)
    private fun skiaToUiImage(image: Image, jpegQuality: Int): UIImage? {
        val data = image.encodeToData(EncodedImageFormat.JPEG, jpegQuality)?.bytes
            ?: image.encodeToData(EncodedImageFormat.PNG, 100)?.bytes
            ?: return null
        return UIImage.imageWithData(data.toNSData())
    }

    private fun onMain(block: () -> Unit) {
        dispatch_async(dispatch_get_main_queue(), block)
    }

    companion object {
        private const val AUTO_UPDATE_INTERVAL_MS = 6L * 60L * 60L * 1000L
    }
}
