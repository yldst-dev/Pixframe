package com.yldst.pixframe.data

import com.yldst.pixframe.data.update.UpdateInfo
import com.yldst.pixframe.domain.AppSettings
import com.yldst.pixframe.domain.CollageSettings
import com.yldst.pixframe.domain.PhotoItem
import org.jetbrains.skia.Image

interface AssetLoader {
    fun loadBytes(relativePath: String): ByteArray?
}

interface HapticsController {
    var enabled: Boolean
    fun tick()
    fun click()
    fun expand()
    fun collapse()
    fun confirm()
    fun error()
    fun delete()
    fun boundary()
}

interface SettingsStorage {
    fun loadSettings(): AppSettings
    fun saveSettings(settings: AppSettings)
    fun loadCollageSettings(): CollageSettings
    fun saveCollageSettings(settings: CollageSettings)
    fun getLastUpdateCheckAt(): Long
    fun setLastUpdateCheckAt(timestampMs: Long)
    fun getDismissedUpdateTag(): String?
    fun setDismissedUpdateTag(tag: String?)
    fun systemLanguageTag(): String
}

data class ExportFilePayload(
    val fileName: String,
    val mimeType: String,
    val bytes: ByteArray,
)

interface MediaBridge {
    suspend fun pickFromPhotos(): List<PhotoItem>
    suspend fun pickFromFiles(): List<PhotoItem>
    suspend fun inspectLocalFile(path: String): PhotoItem?
    suspend fun decodeSkiaImage(localPath: String, maxLongEdge: Int): Image?
    suspend fun readSourceBytes(localPath: String): ByteArray?
    suspend fun saveToPhotos(fileName: String, mimeType: String, bytes: ByteArray): Boolean
    suspend fun shareFiles(files: List<ExportFilePayload>): Boolean
    fun cleanupTempFiles(paths: List<String>)
    fun currentTimeMillis(): Long
}

sealed interface UpdateCheckResult {
    data class UpdateAvailable(val info: UpdateInfo) : UpdateCheckResult
    data object UpToDate : UpdateCheckResult
    data object Failed : UpdateCheckResult
}

interface UpdateClient {
    val appVersionName: String
    suspend fun checkLatestRelease(): UpdateCheckResult
    fun openAltStoreOrRelease(info: UpdateInfo): Boolean
    fun openReleasePage(url: String): Boolean
}
