package com.yldst.pixframe

import com.yldst.pixframe.data.update.AppUpdateParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateTest {
    @Test
    fun versionComparisonHandlesSemverAndPrerelease() {
        assertTrue(AppUpdateParser.compareVersions("2.3.2", "3.0.0") < 0)
        assertTrue(AppUpdateParser.compareVersions("3.0.0", "3.0.1") < 0)
        assertTrue(AppUpdateParser.compareVersions("3.0.0", "3.1.0") < 0)
        assertEquals(0, AppUpdateParser.compareVersions("v3.0.0", "3.0.0"))
        assertTrue(AppUpdateParser.compareVersions("3.1.0", "3.0.9") > 0)
        assertTrue(AppUpdateParser.compareVersions("3.1.0-beta.1", "3.1.0") < 0)
        assertTrue(AppUpdateParser.compareVersions("3.1.0", "3.1.0-rc.1") > 0)
    }

    @Test
    fun parseLatestReleaseExtractsDigestAndCleansNotes() {
        val sampleSha = "c2a38e9081b2d282b87f3267120033c18fbe625468d62f24861929201e0ea6e7"
        val payload = """
            {
              "tag_name": "v3.1.0",
              "html_url": "https://github.com/yldst-dev/Pixframe/releases/tag/v3.1.0",
              "draft": false,
              "prerelease": false,
              "body": "AltStore Source\n\nhttps://github.com/yldst-dev/Pixframe/releases/latest/download/altstore-source.json\n\nAPK SHA-256: `$sampleSha`\n\nAssets:\n- Pixframe-android.apk\n- apk-checksum.json\n\n- Added update modal",
              "assets": [
                {
                  "name": "Pixframe-android.apk",
                  "size": 9707183,
                  "digest": "sha256:$sampleSha",
                  "browser_download_url": "https://github.com/yldst-dev/Pixframe/releases/download/v3.1.0/Pixframe-android.apk"
                }
              ]
            }
        """.trimIndent()

        val info = AppUpdateParser.parseLatestRelease(payload, "3.0.0")
        assertNotNull(info)
        assertEquals("v3.1.0", info!!.tagName)
        assertEquals("3.1.0", info.versionName)
        assertEquals("3.0.0", info.currentVersionName)
        assertEquals(sampleSha, info.expectedSha256)
        assertEquals(9707183L, info.apkSizeBytes)
        assertEquals("- Added update modal", info.releaseNotes)
        assertNull(AppUpdateParser.parseLatestRelease(payload, "3.1.0"))
        assertNull(AppUpdateParser.parseLatestRelease(payload, "3.2.0"))
    }

    @Test
    fun parseLatestReleaseRejectsUntrustedUrlAndPrerelease() {
        val sampleSha = "c2a38e9081b2d282b87f3267120033c18fbe625468d62f24861929201e0ea6e7"
        val prereleasePayload = """
            {
              "tag_name": "v3.1.0-beta.1",
              "html_url": "https://github.com/yldst-dev/Pixframe/releases/tag/v3.1.0-beta.1",
              "draft": false,
              "prerelease": true,
              "body": "APK SHA-256: `$sampleSha`",
              "assets": [
                {
                  "name": "Pixframe-android.apk",
                  "size": 1000,
                  "browser_download_url": "https://github.com/yldst-dev/Pixframe/releases/download/v3.1.0-beta.1/Pixframe-android.apk"
                }
              ]
            }
        """.trimIndent()
        assertNull(AppUpdateParser.parseLatestRelease(prereleasePayload, "3.0.0"))

        val evilPayload = """
            {
              "tag_name": "v3.1.0",
              "html_url": "https://github.com/yldst-dev/Pixframe/releases/tag/v3.1.0",
              "draft": false,
              "prerelease": false,
              "body": "APK SHA-256: `$sampleSha`",
              "assets": [
                {
                  "name": "Pixframe-android.apk",
                  "size": 1000,
                  "browser_download_url": "https://evil.example.com/Pixframe-android.apk"
                }
              ]
            }
        """.trimIndent()
        assertNull(AppUpdateParser.parseLatestRelease(evilPayload, "3.0.0"))
    }

    @Test
    fun downloadUrlAndChecksumValidation() {
        assertTrue(AppUpdateParser.isAllowedDownloadUrl("https://github.com/yldst-dev/Pixframe/releases/download/v3.0.0/Pixframe-android.apk"))
        assertTrue(AppUpdateParser.isAllowedDownloadUrl("https://objects.githubusercontent.com/github-production-release-asset-2e65be/abc"))
        assertFalse(AppUpdateParser.isAllowedDownloadUrl("http://github.com/yldst-dev/Pixframe/releases/download/v3.0.0/Pixframe-android.apk"))
        assertFalse(AppUpdateParser.isAllowedDownloadUrl("https://evil-githubusercontent.com/a.apk"))
        assertFalse(AppUpdateParser.isAllowedDownloadUrl("https://githubusercontent.com/a.apk"))

        val sha = "c2a38e9081b2d282b87f3267120033c18fbe625468d62f24861929201e0ea6e7"
        assertEquals(sha, AppUpdateParser.extractSha256FromChecksumFile("""{"sha256":"$sha"}"""))
        assertEquals(sha, AppUpdateParser.extractSha256FromChecksumFile("$sha  Pixframe-android.apk\n"))
        assertNull(AppUpdateParser.extractSha256FromChecksumFile("not-a-hash"))
    }
}
