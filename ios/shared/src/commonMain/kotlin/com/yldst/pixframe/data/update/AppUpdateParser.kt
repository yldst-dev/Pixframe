package com.yldst.pixframe.data.update

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

data class UpdateInfo(
    val tagName: String,
    val versionName: String,
    val currentVersionName: String,
    val releaseNotes: String,
    val ipaSizeBytes: Long,
    val releasePageUrl: String,
    val altStoreSourceUrl: String,
)

enum class UpdateCheckFeedback {
    UP_TO_DATE,
    FAILED,
}

sealed interface UpdateUiState {
    data object Hidden : UpdateUiState
    data class Available(val info: UpdateInfo) : UpdateUiState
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
    @SerialName("browser_download_url") val browserDownloadUrl: String = "",
)

object AppUpdateParser {
    const val LATEST_RELEASE_API = "https://api.github.com/repos/yldst-dev/Pixframe/releases/latest"
    const val ALTSTORE_SOURCE_URL = "https://github.com/yldst-dev/Pixframe/releases/latest/download/altstore-source.json"
    private const val IPA_ASSET_NAME = "Pixframe-altstore.ipa"
    private const val RELEASE_PREFIX = "https://github.com/yldst-dev/Pixframe/"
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

    fun isAllowedReleasePageUrl(url: String): Boolean = url.startsWith(RELEASE_PREFIX)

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

        val ipaAsset = release.assets.firstOrNull { it.name == IPA_ASSET_NAME } ?: return null
        val pageUrl = if (isAllowedReleasePageUrl(release.htmlUrl)) {
            release.htmlUrl
        } else {
            "${RELEASE_PREFIX}releases/tag/$tag"
        }

        return UpdateInfo(
            tagName = tag,
            versionName = versionName,
            currentVersionName = currentVersion.removePrefix("v").removePrefix("V"),
            releaseNotes = cleanReleaseNotes(release.body),
            ipaSizeBytes = ipaAsset.size.coerceAtLeast(0L),
            releasePageUrl = pageUrl,
            altStoreSourceUrl = ALTSTORE_SOURCE_URL,
        )
    }
}
