package com.yldst.pixframe.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.util.LruCache
import androidx.core.net.toUri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.yldst.pixframe.BuildConfig
import com.yldst.pixframe.PixframeApplication
import com.yldst.pixframe.R
import com.yldst.pixframe.data.export.BatchExportService
import com.yldst.pixframe.data.update.AppUpdateManager
import com.yldst.pixframe.data.update.UpdateCheckFeedback
import com.yldst.pixframe.data.update.UpdateFailureReason
import com.yldst.pixframe.data.update.UpdateInfo
import com.yldst.pixframe.data.update.UpdateUiState
import com.yldst.pixframe.domain.AppSettings
import com.yldst.pixframe.domain.CollageSettings
import com.yldst.pixframe.domain.ExportProgress
import com.yldst.pixframe.domain.MetadataPreset
import com.yldst.pixframe.domain.PhotoItem
import com.yldst.pixframe.engine.render.CollageRenderer
import com.yldst.pixframe.engine.render.ThemeRegistry
import com.yldst.pixframe.engine.render.VIRTUAL_MAX_SIZE
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

sealed interface UiEvent {
    data class Message(
        val resId: Int,
        val arg1: Int? = null,
        val argText: String? = null,
        val isError: Boolean = false,
    ) : UiEvent

    data class ShareImages(val uris: List<Uri>, val mimeType: String) : UiEvent
    data class RequestInstallApk(val apkPath: String) : UiEvent
    data class OpenExternalUrl(val url: String) : UiEvent
    data object HapticConfirm : UiEvent
    data object HapticError : UiEvent
}

class PixframeViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as PixframeApplication
    private val settingsRepo = app.settingsRepository
    private val media = app.mediaManager
    private val fonts = app.fontRegistry
    private val logos = app.makerLogoRegistry
    private val updater = app.updateManager

    private val sourcePreviewCache = LruCache<String, Bitmap>(6)
    private val renderedPreviewCache = LruCache<String, Bitmap>(12)

    val settings: StateFlow<AppSettings> = settingsRepo.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    val collageSettings: StateFlow<CollageSettings> = settingsRepo.collageSettings
        .stateIn(viewModelScope, SharingStarted.Eagerly, CollageSettings())

    private val _photos = MutableStateFlow<List<PhotoItem>>(emptyList())
    val photos: StateFlow<List<PhotoItem>> = _photos.asStateFlow()

    private val _selectedPhotoId = MutableStateFlow<String?>(null)
    val selectedPhotoId: StateFlow<String?> = _selectedPhotoId.asStateFlow()

    private val _previewBitmap = MutableStateFlow<Bitmap?>(null)
    val previewBitmap: StateFlow<Bitmap?> = _previewBitmap.asStateFlow()

    private val _previewBitmaps = MutableStateFlow<Map<String, Bitmap>>(emptyMap())
    val previewBitmaps: StateFlow<Map<String, Bitmap>> = _previewBitmaps.asStateFlow()

    private val _isRenderingPreview = MutableStateFlow(false)
    val isRenderingPreview: StateFlow<Boolean> = _isRenderingPreview.asStateFlow()

    private val _previewError = MutableStateFlow(false)
    val previewError: StateFlow<Boolean> = _previewError.asStateFlow()

    private val _isImporting = MutableStateFlow(false)
    val isImporting: StateFlow<Boolean> = _isImporting.asStateFlow()

    private val _importProgress = MutableStateFlow(0 to 0)
    val importProgress: StateFlow<Pair<Int, Int>> = _importProgress.asStateFlow()

    private val _exportProgress = MutableStateFlow<ExportProgress?>(null)
    val exportProgress: StateFlow<ExportProgress?> = _exportProgress.asStateFlow()

    private val _collagePhotos = MutableStateFlow<List<PhotoItem>>(emptyList())
    val collagePhotos: StateFlow<List<PhotoItem>> = _collagePhotos.asStateFlow()

    private val _collagePreview = MutableStateFlow<Bitmap?>(null)
    val collagePreview: StateFlow<Bitmap?> = _collagePreview.asStateFlow()

    private val _isRenderingCollage = MutableStateFlow(false)
    val isRenderingCollage: StateFlow<Boolean> = _isRenderingCollage.asStateFlow()

    private val _updateState = MutableStateFlow<UpdateUiState>(UpdateUiState.Hidden)
    val updateState: StateFlow<UpdateUiState> = _updateState.asStateFlow()

    private val _isCheckingUpdate = MutableStateFlow(false)
    val isCheckingUpdate: StateFlow<Boolean> = _isCheckingUpdate.asStateFlow()

    private val _updateCheckFeedback = MutableStateFlow<UpdateCheckFeedback?>(null)
    val updateCheckFeedback: StateFlow<UpdateCheckFeedback?> = _updateCheckFeedback.asStateFlow()

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 16)
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    private var exportJob: Job? = null
    private var updateDownloadJob: Job? = null
    private var lastRenderedPhotoId: String? = null
    private var lastSettingsSig: String? = null
    private val previewRetryTrigger = MutableStateFlow(0)

    init {
        viewModelScope.launch {
            settings.collect { app.haptics.enabled = it.enableHaptics }
        }
        observePreview()
        observeCollagePreview()
        scheduleAutoUpdateCheck()
    }

    private fun scheduleAutoUpdateCheck() {
        viewModelScope.launch {
            delay(AUTO_CHECK_DELAY_MS)
            val cfg = settingsRepo.settings.first()
            if (!cfg.autoCheckUpdates) return@launch
            val lastChecked = settingsRepo.getLastUpdateCheckAt()
            val now = System.currentTimeMillis()
            if (now - lastChecked < AUTO_CHECK_INTERVAL_MS) return@launch
            checkForUpdates(manual = false)
        }
    }

    fun checkForUpdates(manual: Boolean) {
        if (_isCheckingUpdate.value) return
        viewModelScope.launch {
            _isCheckingUpdate.value = true
            if (manual) _updateCheckFeedback.value = null
            try {
                when (val result = updater.checkLatestRelease(BuildConfig.VERSION_NAME)) {
                    is AppUpdateManager.CheckResult.UpdateAvailable -> {
                        settingsRepo.setLastUpdateCheckAt(System.currentTimeMillis())
                        val dismissed = settingsRepo.getDismissedUpdateTag()
                        if (!manual && dismissed == result.info.tagName) return@launch
                        _updateCheckFeedback.value = null
                        _updateState.value = UpdateUiState.Available(result.info)
                        _events.tryEmit(UiEvent.HapticConfirm)
                    }

                    AppUpdateManager.CheckResult.UpToDate -> {
                        settingsRepo.setLastUpdateCheckAt(System.currentTimeMillis())
                        if (manual) {
                            _updateCheckFeedback.value = UpdateCheckFeedback.UP_TO_DATE
                            _events.tryEmit(UiEvent.HapticConfirm)
                        }
                    }

                    AppUpdateManager.CheckResult.Failed -> {
                        if (manual) {
                            _updateCheckFeedback.value = UpdateCheckFeedback.FAILED
                            _events.tryEmit(UiEvent.HapticError)
                        }
                    }
                }
            } finally {
                _isCheckingUpdate.value = false
            }
        }
    }

    fun startUpdateDownload() {
        val info = activeUpdateInfo() ?: return
        if (updateDownloadJob?.isActive == true) return
        updateDownloadJob = viewModelScope.launch {
            _updateState.value = UpdateUiState.Downloading(info, 0L, info.apkSizeBytes)
            try {
                val result = updater.downloadAndVerifyApk(
                    info = info,
                    currentVersion = BuildConfig.VERSION_NAME,
                    onProgress = { downloaded, total ->
                        _updateState.value = UpdateUiState.Downloading(info, downloaded, total)
                    },
                    onVerifying = {
                        _updateState.value = UpdateUiState.Verifying(info)
                    },
                )
                when (result) {
                    is AppUpdateManager.DownloadResult.Success -> {
                        val path = result.apkFile.absolutePath
                        _updateState.value = UpdateUiState.ReadyToInstall(info, path)
                        _events.tryEmit(UiEvent.HapticConfirm)
                        _events.tryEmit(UiEvent.RequestInstallApk(path))
                    }

                    is AppUpdateManager.DownloadResult.Failure -> {
                        _updateState.value = UpdateUiState.Failed(info, result.reason)
                        _events.tryEmit(UiEvent.HapticError)
                    }
                }
            } catch (_: CancellationException) {
                _updateState.value = UpdateUiState.Available(info)
            }
        }
    }

    fun cancelUpdateDownload() {
        updateDownloadJob?.cancel()
    }

    fun dismissUpdateModal() {
        val current = _updateState.value
        if (current is UpdateUiState.Downloading || current is UpdateUiState.Verifying) return
        _updateState.value = UpdateUiState.Hidden
    }

    fun skipCurrentUpdateVersion() {
        val info = activeUpdateInfo() ?: return
        viewModelScope.launch {
            settingsRepo.setDismissedUpdateTag(info.tagName)
        }
        _updateState.value = UpdateUiState.Hidden
    }

    fun markNeedsInstallPermission(apkPath: String) {
        val info = activeUpdateInfo() ?: return
        _updateState.value = UpdateUiState.NeedsInstallPermission(info, apkPath)
    }

    fun markInstallFailed() {
        val info = activeUpdateInfo() ?: return
        _updateState.value = UpdateUiState.Failed(info, UpdateFailureReason.INSTALL_FAILED)
        _events.tryEmit(UiEvent.HapticError)
    }

    fun onInstallPermissionResult(granted: Boolean) {
        val current = _updateState.value as? UpdateUiState.NeedsInstallPermission ?: return
        if (!granted) return
        val file = File(current.apkPath)
        if (file.exists()) {
            _updateState.value = UpdateUiState.ReadyToInstall(current.info, current.apkPath)
            _events.tryEmit(UiEvent.RequestInstallApk(current.apkPath))
        } else {
            startUpdateDownload()
        }
    }

    fun retryInstallDownloadedApk() {
        val current = _updateState.value as? UpdateUiState.ReadyToInstall ?: return
        if (File(current.apkPath).exists()) {
            _events.tryEmit(UiEvent.RequestInstallApk(current.apkPath))
        } else {
            startUpdateDownload()
        }
    }

    fun openUpdateReleasePage() {
        val info = activeUpdateInfo() ?: return
        _events.tryEmit(UiEvent.OpenExternalUrl(info.releasePageUrl))
    }

    private fun activeUpdateInfo(): UpdateInfo? = when (val state = _updateState.value) {
        UpdateUiState.Hidden -> null
        is UpdateUiState.Available -> state.info
        is UpdateUiState.Downloading -> state.info
        is UpdateUiState.Verifying -> state.info
        is UpdateUiState.NeedsInstallPermission -> state.info
        is UpdateUiState.ReadyToInstall -> state.info
        is UpdateUiState.Failed -> state.info
    }

    private fun observePreview() {
        viewModelScope.launch {
            combine(photos, selectedPhotoId, settings, previewRetryTrigger) { list, id, cfg, retry ->
                val idx = list.indexOfFirst { it.id == id }.let { if (it >= 0) it else if (list.isNotEmpty()) 0 else -1 }
                Triple(list to idx, cfg, retry)
            }.collectLatest { (listAndIdx, cfg, _) ->
                val (list, idx) = listAndIdx
                val photo = list.getOrNull(idx)
                if (photo == null) {
                    lastRenderedPhotoId = null
                    _previewBitmap.value = null
                    _previewBitmaps.value = emptyMap()
                    _isRenderingPreview.value = false
                    _previewError.value = false
                    return@collectLatest
                }
                if (_selectedPhotoId.value != photo.id) {
                    _selectedPhotoId.value = photo.id
                }

                val key = buildPreviewKey(photo, cfg)
                val settingsSig = key.substringAfter('#')
                if (lastSettingsSig != settingsSig) {
                    lastSettingsSig = settingsSig
                    _previewBitmaps.value = emptyMap()
                }
                val cachedActive = renderedPreviewCache.get(key)?.takeIf { !it.isRecycled }
                if (cachedActive != null) {
                    lastRenderedPhotoId = photo.id
                    _previewBitmap.value = cachedActive
                    _previewBitmaps.value = _previewBitmaps.value + (photo.id to cachedActive)
                    _isRenderingPreview.value = false
                    _previewError.value = false
                } else {
                    val samePhoto = lastRenderedPhotoId == photo.id
                    lastRenderedPhotoId = photo.id
                    _isRenderingPreview.value = true
                    _previewError.value = false
                    if (samePhoto) delay(85L)

                    val rendered = renderPreviewFor(photo, cfg)
                    if (!isActive) return@collectLatest
                    if (rendered != null) {
                        renderedPreviewCache.put(key, rendered)
                        _previewBitmap.value = rendered
                        _previewBitmaps.value = _previewBitmaps.value + (photo.id to rendered)
                        _previewError.value = false
                    } else {
                        _previewError.value = true
                    }
                    _isRenderingPreview.value = false
                }

                val neighborIndices = listOf(idx + 1, idx - 1).filter { it in list.indices }
                for (nIdx in neighborIndices) {
                    if (!isActive) return@collectLatest
                    val neighbor = list[nIdx]
                    val nKey = buildPreviewKey(neighbor, cfg)
                    val cached = renderedPreviewCache.get(nKey)?.takeIf { !it.isRecycled }
                    val bmp = cached ?: renderPreviewFor(neighbor, cfg)?.also { renderedPreviewCache.put(nKey, it) }
                    if (!isActive) return@collectLatest
                    if (bmp != null) {
                        _previewBitmaps.value = _previewBitmaps.value + (neighbor.id to bmp)
                    }
                }
            }
        }
    }

    private suspend fun renderPreviewFor(photo: PhotoItem, cfg: AppSettings): Bitmap? =
        withContext(Dispatchers.Default) {
            runCatching {
                val src = getOrDecodePreviewSource(photo) ?: return@runCatching null
                ThemeRegistry.render(
                    source = src,
                    photo = photo,
                    settings = cfg,
                    fonts = fonts,
                    logos = logos,
                    outputScale = PREVIEW_SCALE,
                    applyFixedWidth = false,
                )
            }.getOrNull()
        }

    private fun observeCollagePreview() {
        viewModelScope.launch {
            combine(collagePhotos, collageSettings) { list, cfg -> list to cfg }
                .collectLatest { (list, cfg) ->
                    if (list.isEmpty()) {
                        _collagePreview.value = null
                        _isRenderingCollage.value = false
                        return@collectLatest
                    }
                    _isRenderingCollage.value = true
                    delay(80L)
                    val rendered = withContext(Dispatchers.Default) {
                        val limit = (cfg.rows.coerceIn(1, 6) * cfg.columns.coerceIn(1, 6)).coerceAtMost(list.size)
                        val bitmaps = list.take(limit).mapNotNull { getOrDecodePreviewSource(it) }
                        if (bitmaps.isEmpty()) null else CollageRenderer.render(bitmaps, cfg, outputScale = COLLAGE_PREVIEW_SCALE)
                    }
                    if (!isActive) return@collectLatest
                    _collagePreview.value = rendered
                    _isRenderingCollage.value = false
                }
        }
    }

    fun retryPreview() {
        previewRetryTrigger.value += 1
    }

    fun importUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _isImporting.value = true
            _importProgress.value = 0 to uris.size
            val sem = Semaphore(3)
            var done = 0
            val imported = withContext(Dispatchers.IO) {
                uris.map { uri ->
                    async {
                        sem.withPermit {
                            val item = media.inspectUri(uri)
                            done += 1
                            _importProgress.value = done to uris.size
                            item
                        }
                    }
                }.awaitAll().filterNotNull()
            }
            _isImporting.value = false
            if (imported.isNotEmpty()) {
                val merged = (_photos.value + imported).take(MAX_PHOTOS)
                _photos.value = merged
                _selectedPhotoId.value = imported.first().id
                _events.tryEmit(UiEvent.HapticConfirm)
            } else {
                _events.tryEmit(UiEvent.HapticError)
                _events.tryEmit(UiEvent.Message(R.string.msg_import_failed, isError = true))
            }
        }
    }

    fun importCollageUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val sem = Semaphore(3)
            val imported = withContext(Dispatchers.IO) {
                uris.map { uri ->
                    async { sem.withPermit { media.inspectUri(uri) } }
                }.awaitAll().filterNotNull()
            }
            if (imported.isNotEmpty()) {
                _collagePhotos.value = (_collagePhotos.value + imported).take(36)
                _events.tryEmit(UiEvent.HapticConfirm)
            }
        }
    }

    fun seedCollageFromWorkspace() {
        if (_collagePhotos.value.isEmpty() && _photos.value.isNotEmpty()) {
            _collagePhotos.value = _photos.value.take(16)
        }
    }

    fun removeCollagePhoto(id: String) {
        _collagePhotos.value = _collagePhotos.value.filterNot { it.id == id }
    }

    fun clearCollagePhotos() {
        _collagePhotos.value = emptyList()
    }

    fun selectPhoto(id: String) {
        _selectedPhotoId.value = id
    }

    fun removePhoto(id: String) {
        val current = _photos.value
        val index = current.indexOfFirst { it.id == id }
        if (index == -1) return
        val nextList = current.filterNot { it.id == id }
        _photos.value = nextList
        if (_selectedPhotoId.value == id) {
            _selectedPhotoId.value = (nextList.getOrNull(index) ?: nextList.getOrNull(index - 1))?.id
        }
        sourcePreviewCache.remove(id)
        _previewBitmaps.value = _previewBitmaps.value - id
    }

    fun clearAllPhotos() {
        _photos.value = emptyList()
        _selectedPhotoId.value = null
        _previewBitmap.value = null
        _previewBitmaps.value = emptyMap()
        sourcePreviewCache.evictAll()
        renderedPreviewCache.evictAll()
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch { settingsRepo.updateSettings(transform) }
    }

    fun updateCollageSettings(transform: (CollageSettings) -> CollageSettings) {
        viewModelScope.launch { settingsRepo.updateCollageSettings(transform) }
    }

    fun setThemeOption(key: String, value: String) {
        updateSettings { it.copy(themeOptions = it.themeOptions + (key to value)) }
    }

    fun resetCurrentThemeOptions() {
        val theme = ThemeRegistry.findById(settings.value.selectedThemeId)
        val keys = theme.options.map { it.id }.toSet()
        updateSettings { it.copy(themeOptions = it.themeOptions - keys) }
    }

    fun addPreset(preset: MetadataPreset) {
        val withId = if (preset.id.isBlank()) preset.copy(id = UUID.randomUUID().toString()) else preset
        updateSettings {
            it.copy(
                presets = it.presets + withId,
                activePresetId = withId.id,
            )
        }
    }

    fun deletePreset(id: String) {
        updateSettings {
            it.copy(
                presets = it.presets.filterNot { p -> p.id == id },
                activePresetId = if (it.activePresetId == id) null else it.activePresetId,
            )
        }
    }

    fun selectPreset(id: String?) {
        updateSettings { it.copy(activePresetId = id) }
    }

    fun saveCurrentToGallery() {
        val photo = currentPhoto() ?: return
        runExportBatch(listOf(photo)) { _, result ->
            media.saveToGallery(result.fileName, result.format.mimeType, result.bytes)
        }
    }

    fun saveAllToGallery() {
        val list = _photos.value
        if (list.isEmpty()) return
        runExportBatch(list) { _, result ->
            media.saveToGallery(result.fileName, result.format.mimeType, result.bytes)
        }
    }

    fun saveAllToDirectory(treeUri: Uri) {
        val list = _photos.value
        if (list.isEmpty()) return
        runExportBatch(list) { _, result ->
            media.saveToSafDirectory(treeUri, result.fileName, result.format.mimeType, result.bytes)
        }
    }

    fun saveAllToZip(zipUri: Uri) {
        val list = _photos.value
        if (list.isEmpty()) return
        if (exportJob?.isActive == true) return
        val cfg = settings.value
        exportJob = viewModelScope.launch {
            var saved = 0
            try {
                _exportProgress.value = ExportProgress(0, list.size, list.first().fileName)
                if (list.size >= 4) BatchExportService.updateProgress(app, 0, list.size, list.first().fileName)
                media.openZipOutputStream(zipUri).use { zip ->
                    list.forEachIndexed { index, photo ->
                        if (!isActive) throw CancellationException()
                        _exportProgress.value = ExportProgress(index + 1, list.size, photo.fileName)
                        if (list.size >= 4) BatchExportService.updateProgress(app, index + 1, list.size, photo.fileName)
                        val encoded = renderAndEncodeFull(photo, cfg, if (list.size > 1) index else null)
                        if (encoded != null) {
                            withContext(Dispatchers.IO) { media.writeZipEntry(zip, encoded.fileName, encoded.bytes) }
                            saved += 1
                        }
                    }
                }
                emitBatchOutcome(saved, list.size)
            } catch (_: CancellationException) {
                _events.tryEmit(UiEvent.Message(R.string.msg_export_cancelled))
            } catch (_: Throwable) {
                _events.tryEmit(UiEvent.HapticError)
                _events.tryEmit(UiEvent.Message(R.string.msg_export_failed, isError = true))
            } finally {
                _exportProgress.value = null
                BatchExportService.stop(app)
            }
        }
    }

    fun shareCurrent() {
        val photo = currentPhoto() ?: return
        shareList(listOf(photo))
    }

    fun shareAll() {
        val list = _photos.value
        if (list.isEmpty()) return
        shareList(list)
    }

    fun saveCollageToGallery() {
        val list = _collagePhotos.value
        if (list.isEmpty() || exportJob?.isActive == true) return
        val cSettings = collageSettings.value
        val appSettings = settings.value
        exportJob = viewModelScope.launch {
            try {
                _exportProgress.value = ExportProgress(1, 1, "collage")
                val bytes = renderCollageBytes(list, cSettings, appSettings) ?: error("Collage failed")
                val name = "pixframe_collage_${System.currentTimeMillis()}.${appSettings.exportFormat.extension}"
                media.saveToGallery(name, appSettings.exportFormat.mimeType, bytes)
                _events.tryEmit(UiEvent.HapticConfirm)
                _events.tryEmit(UiEvent.Message(R.string.msg_saved_single))
            } catch (_: Throwable) {
                _events.tryEmit(UiEvent.HapticError)
                _events.tryEmit(UiEvent.Message(R.string.msg_export_failed, isError = true))
            } finally {
                _exportProgress.value = null
            }
        }
    }

    fun shareCollage() {
        val list = _collagePhotos.value
        if (list.isEmpty() || exportJob?.isActive == true) return
        val cSettings = collageSettings.value
        val appSettings = settings.value
        exportJob = viewModelScope.launch {
            try {
                _exportProgress.value = ExportProgress(1, 1, "collage")
                val bytes = renderCollageBytes(list, cSettings, appSettings) ?: error("Collage failed")
                val name = "pixframe_collage_${System.currentTimeMillis()}.${appSettings.exportFormat.extension}"
                val uri = media.writeShareFile(name, bytes)
                _events.tryEmit(UiEvent.HapticConfirm)
                _events.tryEmit(UiEvent.ShareImages(listOf(uri), appSettings.exportFormat.mimeType))
            } catch (_: Throwable) {
                _events.tryEmit(UiEvent.HapticError)
                _events.tryEmit(UiEvent.Message(R.string.msg_export_failed, isError = true))
            } finally {
                _exportProgress.value = null
            }
        }
    }

    fun cancelExport() {
        _exportProgress.value = _exportProgress.value?.copy(isCancelling = true)
        exportJob?.cancel()
    }

    private fun shareList(list: List<PhotoItem>) {
        if (exportJob?.isActive == true) return
        val cfg = settings.value
        exportJob = viewModelScope.launch {
            val uris = mutableListOf<Uri>()
            var mime = cfg.exportFormat.mimeType
            try {
                _exportProgress.value = ExportProgress(0, list.size, list.first().fileName)
                list.forEachIndexed { index, photo ->
                    if (!isActive) throw CancellationException()
                    _exportProgress.value = ExportProgress(index + 1, list.size, photo.fileName)
                    val encoded = renderAndEncodeFull(photo, cfg, if (list.size > 1) index else null)
                    if (encoded != null) {
                        mime = encoded.format.mimeType
                        uris += media.writeShareFile(encoded.fileName, encoded.bytes)
                    }
                }
                if (uris.isNotEmpty()) {
                    _events.tryEmit(UiEvent.HapticConfirm)
                    _events.tryEmit(UiEvent.ShareImages(uris, mime))
                } else {
                    _events.tryEmit(UiEvent.HapticError)
                    _events.tryEmit(UiEvent.Message(R.string.msg_export_failed, isError = true))
                }
            } catch (_: CancellationException) {
                _events.tryEmit(UiEvent.Message(R.string.msg_export_cancelled))
            } catch (_: Throwable) {
                _events.tryEmit(UiEvent.HapticError)
                _events.tryEmit(UiEvent.Message(R.string.msg_export_failed, isError = true))
            } finally {
                _exportProgress.value = null
            }
        }
    }

    private fun runExportBatch(
        list: List<PhotoItem>,
        sink: suspend (PhotoItem, com.yldst.pixframe.data.media.EncodedImageResult) -> Unit,
    ) {
        if (exportJob?.isActive == true) return
        val cfg = settings.value
        exportJob = viewModelScope.launch {
            var saved = 0
            try {
                _exportProgress.value = ExportProgress(0, list.size, list.first().fileName)
                if (list.size >= 4) BatchExportService.updateProgress(app, 0, list.size, list.first().fileName)
                list.forEachIndexed { index, photo ->
                    if (!isActive) throw CancellationException()
                    _exportProgress.value = ExportProgress(index + 1, list.size, photo.fileName)
                    if (list.size >= 4) BatchExportService.updateProgress(app, index + 1, list.size, photo.fileName)
                    val encoded = renderAndEncodeFull(photo, cfg, if (list.size > 1) index else null)
                    if (encoded != null) {
                        sink(photo, encoded)
                        saved += 1
                    }
                }
                emitBatchOutcome(saved, list.size)
            } catch (_: CancellationException) {
                _events.tryEmit(UiEvent.Message(R.string.msg_export_cancelled))
            } catch (_: Throwable) {
                _events.tryEmit(UiEvent.HapticError)
                _events.tryEmit(UiEvent.Message(R.string.msg_export_failed, isError = true))
            } finally {
                _exportProgress.value = null
                BatchExportService.stop(app)
            }
        }
    }

    private fun emitBatchOutcome(saved: Int, total: Int) {
        if (saved == 0) {
            _events.tryEmit(UiEvent.HapticError)
            _events.tryEmit(UiEvent.Message(R.string.msg_export_failed, isError = true))
        } else if (total == 1) {
            _events.tryEmit(UiEvent.HapticConfirm)
            _events.tryEmit(UiEvent.Message(R.string.msg_saved_single))
        } else {
            _events.tryEmit(UiEvent.HapticConfirm)
            _events.tryEmit(UiEvent.Message(R.string.msg_saved_batch, arg1 = saved))
        }
    }

    private suspend fun renderAndEncodeFull(
        photo: PhotoItem,
        cfg: AppSettings,
        indexSuffix: Int?,
    ): com.yldst.pixframe.data.media.EncodedImageResult? = withContext(Dispatchers.Default) {
        val uri = photo.uriString.toUri()
        val sourceBitmap = media.decodeBitmap(uri, maxLongEdge = 4096) ?: return@withContext null
        val sourceBytes = if (cfg.maintainExif) media.readSourceBytes(uri) else null
        var rendered: Bitmap? = null
        try {
            rendered = ThemeRegistry.render(
                source = sourceBitmap,
                photo = photo,
                settings = cfg,
                fonts = fonts,
                logos = logos,
                outputScale = 1f,
                applyFixedWidth = true,
            )
            val baseName = media.buildExportBaseName(photo.fileName, cfg.selectedThemeId, indexSuffix)
            media.encodeWithExifAndSizeGuard(rendered, photo, sourceBytes, cfg, baseName)
        } finally {
            sourceBitmap.recycle()
            rendered?.recycle()
        }
    }

    private suspend fun renderCollageBytes(
        list: List<PhotoItem>,
        cSettings: CollageSettings,
        appSettings: AppSettings,
    ): ByteArray? = withContext(Dispatchers.Default) {
        val maxCells = (cSettings.rows.coerceIn(1, 6) * cSettings.columns.coerceIn(1, 6)).coerceAtMost(list.size)
        val bitmaps = mutableListOf<Bitmap>()
        var output: Bitmap? = null
        try {
            for (photo in list.take(maxCells)) {
                val bmp = media.decodeBitmap(photo.uriString.toUri(), maxLongEdge = 2400)
                if (bmp != null) bitmaps += bmp
            }
            if (bitmaps.isEmpty()) return@withContext null
            output = CollageRenderer.render(bitmaps, cSettings, outputScale = 1f)
            media.encodeBitmapSimple(output, appSettings.exportFormat, appSettings.jpegQuality)
        } finally {
            bitmaps.forEach { it.recycle() }
            output?.recycle()
        }
    }

    private suspend fun getOrDecodePreviewSource(photo: PhotoItem): Bitmap? {
        sourcePreviewCache.get(photo.id)?.takeIf { !it.isRecycled }?.let { return it }
        val decoded = media.decodeBitmap(photo.uriString.toUri(), maxLongEdge = PREVIEW_MAX_EDGE) ?: return null
        sourcePreviewCache.put(photo.id, decoded)
        return decoded
    }

    private fun currentPhoto(): PhotoItem? {
        val list = _photos.value
        val id = _selectedPhotoId.value
        return list.firstOrNull { it.id == id } ?: list.firstOrNull()
    }

    private fun buildPreviewKey(photo: PhotoItem, cfg: AppSettings): String {
        val theme = ThemeRegistry.findById(cfg.selectedThemeId)
        val relevantOpts = theme.options.joinToString("|") { opt ->
            "${opt.id}=${cfg.themeOptions[opt.id] ?: opt.defaultValue}"
        }
        return listOf(
            photo.id,
            cfg.selectedThemeId,
            cfg.themeDarkMode,
            cfg.aspectRatio,
            cfg.cropToFill,
            cfg.showCameraMaker,
            cfg.showCameraModel,
            cfg.showLensModel,
            cfg.overrideCameraMaker,
            cfg.overrideCameraModel,
            cfg.overrideLensModel,
            cfg.focalLengthMode,
            cfg.focalLengthRatio,
            cfg.hideExposureMeter,
            cfg.dateNotation,
            cfg.enableWatermark,
            if (cfg.enableWatermark) cfg.watermarkText else "",
            cfg.activePresetId,
            cfg.activePreset.hashCode(),
            relevantOpts,
        ).joinToString("#")
    }

    companion object {
        private const val MAX_PHOTOS = 500
        private const val PREVIEW_MAX_EDGE = 1440
        private const val PREVIEW_SCALE = 1440f / VIRTUAL_MAX_SIZE
        private const val COLLAGE_PREVIEW_SCALE = 1200f / VIRTUAL_MAX_SIZE
        private const val AUTO_CHECK_DELAY_MS = 1500L
        private const val AUTO_CHECK_INTERVAL_MS = 6L * 60L * 60L * 1000L
    }
}
