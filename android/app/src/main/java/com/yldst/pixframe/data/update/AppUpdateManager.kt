package com.yldst.pixframe.data.update

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.security.MessageDigest
import kotlin.coroutines.coroutineContext

data class UpdateInfo(
    val tagName: String,
    val versionName: String,
    val currentVersionName: String,
    val releaseNotes: String,
    val apkDownloadUrl: String,
    val apkSizeBytes: Long,
    val expectedSha256: String?,
    val checksumAssetUrl: String?,
    val releasePageUrl: String,
)

enum class UpdateFailureReason {
    DOWNLOAD_FAILED,
    INTEGRITY_MISMATCH,
    INSTALL_FAILED,
}

enum class UpdateCheckFeedback {
    UP_TO_DATE,
    FAILED,
}

sealed interface UpdateUiState {
    data object Hidden : UpdateUiState
    data class Available(val info: UpdateInfo) : UpdateUiState
    data class Downloading(val info: UpdateInfo, val downloadedBytes: Long, val totalBytes: Long) : UpdateUiState
    data class Verifying(val info: UpdateInfo) : UpdateUiState
    data class NeedsInstallPermission(val info: UpdateInfo, val apkPath: String) : UpdateUiState
    data class ReadyToInstall(val info: UpdateInfo, val apkPath: String) : UpdateUiState
    data class Failed(val info: UpdateInfo, val reason: UpdateFailureReason) : UpdateUiState
}

@Serializable
private data class GitHubReleaseResponse(
    @SerialName("tag_name") val tagName: String = "",
    val body: String? = null,
    @SerialName("html_url") val htmlUrl: String = "",
    val draft: Boolean = false,
    val prerelease: Boolean = false,
    val assets: List<GitHubAssetResponse> = emptyList(),
)

@Serializable
private data class GitHubAssetResponse(
    val name: String = "",
    val size: Long = 0L,
    val digest: String? = null,
    @SerialName("browser_download_url") val browserDownloadUrl: String = "",
)

@Serializable
private data class ApkChecksumPayload(
    val sha256: String = "",
)

object AppUpdateParser {
    private const val APK_ASSET_NAME = "Pixframe-android.apk"
    private const val CHECKSUM_JSON_NAME = "apk-checksum.json"
    private const val CHECKSUM_TXT_NAME = "Pixframe-android.apk.sha256"
    private const val RELEASE_PREFIX = "https://github.com/yldst-dev/Pixframe/"
    private const val DOWNLOAD_PREFIX = "https://github.com/yldst-dev/Pixframe/releases/download/"
    private val SHA256_REGEX = Regex("^[0-9a-fA-F]{64}$")
    private val BODY_SHA256_REGEX = Regex("""APK\s+SHA-256:\s*`?([0-9a-fA-F]{64})`?""", RegexOption.IGNORE_CASE)
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    fun compareVersions(current: String, latest: String): Int {
        val (curNums, curPre) = parseVersionParts(current)
        val (latNums, latPre) = parseVersionParts(latest)
        val maxLen = maxOf(curNums.size, latNums.size)
        for (i in 0 until maxLen) {
            val a = curNums.getOrElse(i) { 0 }
            val b = latNums.getOrElse(i) { 0 }
            if (a != b) return a.compareTo(b)
        }
        return when {
            curPre == null && latPre == null -> 0
            curPre == null -> 1
            latPre == null -> -1
            else -> curPre.compareTo(latPre)
        }
    }

    private fun parseVersionParts(raw: String): Pair<List<Int>, String?> {
        val trimmed = raw.trim().removePrefix("v").removePrefix("V")
        val dashIdx = trimmed.indexOf('-')
        val core = if (dashIdx >= 0) trimmed.substring(0, dashIdx) else trimmed
        val pre = if (dashIdx >= 0) trimmed.substring(dashIdx + 1).takeIf { it.isNotBlank() } else null
        val nums = core.split('.').map { it.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
        return nums to pre
    }

    fun isAllowedDownloadUrl(url: String): Boolean {
        val uri = runCatching { URI(url) }.getOrNull() ?: return false
        if (!uri.scheme.equals("https", ignoreCase = true)) return false
        val host = uri.host?.lowercase() ?: return false
        if (host == "github.com") return true
        return host.endsWith(".githubusercontent.com") && host.length > ".githubusercontent.com".length
    }

    fun isAllowedReleasePageUrl(url: String): Boolean = url.startsWith(RELEASE_PREFIX)

    fun extractSha256FromChecksumFile(content: String): String? {
        val trimmed = content.trim()
        if (trimmed.isEmpty()) return null
        if (trimmed.startsWith("{")) {
            val parsed = runCatching { json.decodeFromString<ApkChecksumPayload>(trimmed) }.getOrNull()
            val candidate = parsed?.sha256?.trim().orEmpty()
            return if (SHA256_REGEX.matches(candidate)) candidate.lowercase() else null
        }
        val token = trimmed.split(Regex("\\s+")).firstOrNull().orEmpty()
        return if (SHA256_REGEX.matches(token)) token.lowercase() else null
    }

    fun cleanReleaseNotes(rawBody: String?): String {
        if (rawBody.isNullOrBlank()) return ""
        val kept = mutableListOf<String>()
        var inAssetsList = false
        for (rawLine in rawBody.lines()) {
            val line = rawLine.trim()
            if (line.equals("AltStore Source", ignoreCase = true)) continue
            if (line.contains("altstore-source.json", ignoreCase = true)) continue
            if (BODY_SHA256_REGEX.containsMatchIn(line)) continue
            if (line.equals("Assets:", ignoreCase = true)) {
                inAssetsList = true
                continue
            }
            if (inAssetsList) {
                if (line.startsWith("-") || line.startsWith("*")) continue
                if (line.isBlank()) {
                    inAssetsList = false
                    continue
                }
                inAssetsList = false
            }
            if (line.isBlank() && (kept.isEmpty() || kept.last().isBlank())) continue
            kept += rawLine.trimEnd()
        }
        while (kept.isNotEmpty() && kept.last().isBlank()) {
            kept.removeAt(kept.lastIndex)
        }
        return kept.joinToString("\n").trim()
    }

    fun parseLatestRelease(jsonBody: String, currentVersion: String): UpdateInfo? {
        val release = runCatching { json.decodeFromString<GitHubReleaseResponse>(jsonBody) }.getOrNull() ?: return null
        if (release.draft || release.prerelease) return null
        val tag = release.tagName.trim()
        if (tag.isEmpty()) return null
        val versionName = tag.removePrefix("v").removePrefix("V")
        if (versionName.isEmpty() || compareVersions(currentVersion, versionName) >= 0) return null

        val apkAsset = release.assets.firstOrNull { it.name == APK_ASSET_NAME } ?: return null
        if (!apkAsset.browserDownloadUrl.startsWith(DOWNLOAD_PREFIX)) return null

        val pageUrl = if (isAllowedReleasePageUrl(release.htmlUrl)) {
            release.htmlUrl
        } else {
            "${RELEASE_PREFIX}releases/tag/$tag"
        }

        val digestHex = apkAsset.digest
            ?.takeIf { it.startsWith("sha256:", ignoreCase = true) }
            ?.substringAfter(':')
            ?.trim()
            ?.takeIf { SHA256_REGEX.matches(it) }
            ?.lowercase()
        val bodyHex = release.body
            ?.let { BODY_SHA256_REGEX.find(it)?.groupValues?.getOrNull(1) }
            ?.takeIf { SHA256_REGEX.matches(it) }
            ?.lowercase()
        val checksumUrl = release.assets
            .firstOrNull { it.name == CHECKSUM_JSON_NAME || it.name == CHECKSUM_TXT_NAME }
            ?.browserDownloadUrl
            ?.takeIf { isAllowedDownloadUrl(it) }

        return UpdateInfo(
            tagName = tag,
            versionName = versionName,
            currentVersionName = currentVersion.removePrefix("v").removePrefix("V"),
            releaseNotes = cleanReleaseNotes(release.body),
            apkDownloadUrl = apkAsset.browserDownloadUrl,
            apkSizeBytes = apkAsset.size.coerceAtLeast(0L),
            expectedSha256 = digestHex ?: bodyHex,
            checksumAssetUrl = checksumUrl,
            releasePageUrl = pageUrl,
        )
    }
}

class AppUpdateManager(private val context: Context) {
    sealed interface CheckResult {
        data class UpdateAvailable(val info: UpdateInfo) : CheckResult
        data object UpToDate : CheckResult
        data object Failed : CheckResult
    }

    sealed interface DownloadResult {
        data class Success(val apkFile: File) : DownloadResult
        data class Failure(val reason: UpdateFailureReason) : DownloadResult
    }

    suspend fun checkLatestRelease(currentVersion: String): CheckResult = withContext(Dispatchers.IO) {
        try {
            val responseText = fetchSmallText(LATEST_RELEASE_API, currentVersion) ?: return@withContext CheckResult.Failed
            val parsed = AppUpdateParser.parseLatestRelease(responseText, currentVersion)
                ?: return@withContext CheckResult.UpToDate
            val resolved = if (parsed.expectedSha256 == null && parsed.checksumAssetUrl != null) {
                val checksumText = fetchSmallText(parsed.checksumAssetUrl, currentVersion)
                val sha = checksumText?.let(AppUpdateParser::extractSha256FromChecksumFile)
                parsed.copy(expectedSha256 = sha)
            } else {
                parsed
            }
            CheckResult.UpdateAvailable(resolved)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            CheckResult.Failed
        }
    }

    suspend fun downloadAndVerifyApk(
        info: UpdateInfo,
        currentVersion: String,
        onProgress: (Long, Long) -> Unit,
        onVerifying: () -> Unit,
    ): DownloadResult = withContext(Dispatchers.IO) {
        val expectedHash = info.expectedSha256?.lowercase()
            ?: return@withContext DownloadResult.Failure(UpdateFailureReason.INTEGRITY_MISMATCH)

        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        updatesDir.listFiles()?.forEach { it.delete() }
        val partFile = File(updatesDir, "pixframe-update.apk.part")
        val finalFile = File(updatesDir, "pixframe-update.apk")

        var connection: HttpURLConnection? = null
        try {
            connection = openValidatedConnection(info.apkDownloadUrl, currentVersion, readTimeoutMs = 30_000)
                ?: return@withContext DownloadResult.Failure(UpdateFailureReason.DOWNLOAD_FAILED)
            val contentLength = connection.contentLengthLong.takeIf { it > 0L } ?: info.apkSizeBytes
            if (contentLength > MAX_APK_BYTES) {
                return@withContext DownloadResult.Failure(UpdateFailureReason.DOWNLOAD_FAILED)
            }

            val digest = MessageDigest.getInstance("SHA-256")
            var downloaded = 0L
            var lastEmitAt = 0L
            onProgress(0L, contentLength)

            connection.inputStream.use { input ->
                FileOutputStream(partFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        coroutineContext.ensureActive()
                        val read = input.read(buffer)
                        if (read <= 0) break
                        downloaded += read
                        if (downloaded > MAX_APK_BYTES) {
                            partFile.delete()
                            return@withContext DownloadResult.Failure(UpdateFailureReason.DOWNLOAD_FAILED)
                        }
                        output.write(buffer, 0, read)
                        digest.update(buffer, 0, read)
                        val now = System.currentTimeMillis()
                        if (now - lastEmitAt >= 100L) {
                            lastEmitAt = now
                            onProgress(downloaded, contentLength)
                        }
                    }
                    output.flush()
                }
            }
            onProgress(downloaded, contentLength)
            onVerifying()

            val computedHex = digest.digest().joinToString("") { "%02x".format(it) }
            val matches = MessageDigest.isEqual(
                computedHex.toByteArray(Charsets.US_ASCII),
                expectedHash.toByteArray(Charsets.US_ASCII),
            )
            if (!matches) {
                partFile.delete()
                return@withContext DownloadResult.Failure(UpdateFailureReason.INTEGRITY_MISMATCH)
            }

            if (finalFile.exists()) finalFile.delete()
            if (!partFile.renameTo(finalFile)) {
                partFile.copyTo(finalFile, overwrite = true)
                partFile.delete()
            }
            DownloadResult.Success(finalFile)
        } catch (e: CancellationException) {
            partFile.delete()
            throw e
        } catch (_: Throwable) {
            partFile.delete()
            DownloadResult.Failure(UpdateFailureReason.DOWNLOAD_FAILED)
        } finally {
            connection?.disconnect()
        }
    }

    fun buildInstallUri(apkFile: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apkFile)

    private fun fetchSmallText(url: String, currentVersion: String): String? {
        val conn = openValidatedConnection(url, currentVersion, readTimeoutMs = 15_000, allowApiHost = true) ?: return null
        return try {
            val stream = conn.inputStream
            val bytes = stream.use { it.readBytes() }
            if (bytes.size > MAX_META_BYTES) null else bytes.toString(Charsets.UTF_8)
        } finally {
            conn.disconnect()
        }
    }

    private fun openValidatedConnection(
        initialUrl: String,
        currentVersion: String,
        readTimeoutMs: Int,
        allowApiHost: Boolean = false,
    ): HttpURLConnection? {
        var currentUrl = initialUrl
        for (hop in 0..MAX_REDIRECTS) {
            if (!isAllowedHost(currentUrl, allowApiHost && hop == 0)) return null
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 10_000
                readTimeout = readTimeoutMs
                requestMethod = "GET"
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "Pixframe-Android/$currentVersion")
            }
            val code = conn.responseCode
            if (code in 300..399) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) return null
                currentUrl = runCatching { URI(currentUrl).resolve(location).toString() }.getOrNull() ?: return null
                continue
            }
            if (code !in 200..299) {
                conn.disconnect()
                return null
            }
            return conn
        }
        return null
    }

    private fun isAllowedHost(url: String, allowApiHost: Boolean): Boolean {
        if (allowApiHost && url == LATEST_RELEASE_API) return true
        return AppUpdateParser.isAllowedDownloadUrl(url)
    }

    companion object {
        const val LATEST_RELEASE_API = "https://api.github.com/repos/yldst-dev/Pixframe/releases/latest"
        private const val MAX_REDIRECTS = 5
        private const val MAX_APK_BYTES = 100L * 1024L * 1024L
        private const val MAX_META_BYTES = 512 * 1024
    }
}
