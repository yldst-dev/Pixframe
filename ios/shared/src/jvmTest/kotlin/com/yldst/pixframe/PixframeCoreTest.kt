package com.yldst.pixframe

import com.yldst.pixframe.data.AssetLoader
import com.yldst.pixframe.data.update.AppUpdateParser
import com.yldst.pixframe.domain.AppSettings
import com.yldst.pixframe.domain.CollageSettings
import com.yldst.pixframe.domain.ExifMetadata
import com.yldst.pixframe.domain.ExportFormat
import com.yldst.pixframe.domain.FocalLengthMode
import com.yldst.pixframe.domain.MetadataPreset
import com.yldst.pixframe.domain.PhotoItem
import com.yldst.pixframe.engine.exif.ExifMetadataInjector
import com.yldst.pixframe.engine.exif.ExifParser
import com.yldst.pixframe.engine.exif.ZipArchiveBuilder
import com.yldst.pixframe.engine.exif.ZipEntryData
import com.yldst.pixframe.engine.render.CanvasSandbox
import com.yldst.pixframe.engine.render.CollageRenderer
import com.yldst.pixframe.engine.render.FontRegistry
import com.yldst.pixframe.engine.render.MakerLogoRegistry
import com.yldst.pixframe.engine.render.ShortMakerName
import com.yldst.pixframe.engine.render.ThemeRegistry
import org.jetbrains.skia.Surface
import java.io.ByteArrayInputStream
import java.io.File
import java.util.zip.ZipInputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PixframeCoreTest {
    private val localAssets = object : AssetLoader {
        private val root = File("../App/Resources")
        override fun loadBytes(relativePath: String): ByteArray? {
            val f = File(root, relativePath.trimStart('/'))
            return if (f.isFile) f.readBytes() else null
        }
    }

    @Test
    fun exifNormalizationMatchesPixframeRules() {
        val meta = ExifParser.fromRawFields(
            rawMake = "Canon",
            rawModel = "Canon PowerShot V1",
            rawLensCandidates = listOf("8.8-25.7 mm f/1.8-2.8"),
            focalLengthValue = 25.6,
            fNumberValue = 2.8,
            isoRaw = "400",
            exposureTimeRaw = "1/250",
            dateTimeOriginalRaw = "2026:08:15 14:30:05",
        )
        assertEquals("Canon", meta.make)
        assertEquals("PowerShot V1", meta.model)
        assertEquals("24-70mm F1.8-2.8", meta.lensModel)
        assertEquals("25.6mm", meta.focalLength)
        assertEquals("50mm", meta.focalLengthIn35mm)
        assertEquals("F2.8", meta.fNumber)
        assertEquals("ISO400", meta.iso)
        assertEquals("1/250s", meta.exposureTime)
        assertEquals("2026-08-15 14:30:05", meta.takenAt)
    }

    @Test
    fun exifInjectorRoundTripsJpegAndPng() {
        val meta = ExifMetadata(
            make = "SONY",
            model = "ILCE-7M4",
            lensModel = "FE 35mm F1.4 GM",
            focalLength = "35mm",
            focalLengthIn35mm = "35mm",
            fNumber = "F1.4",
            iso = "ISO100",
            exposureTime = "1/500s",
            takenAt = "2026-05-01 10:20:30",
        )
        val minimalJpeg = byteArrayOf(0xff.toByte(), 0xd8.toByte(), 0xff.toByte(), 0xd9.toByte())
        val injectedJpeg = ExifMetadataInjector.applyExifMetadata(
            encodedBytes = minimalJpeg,
            sourceBytes = null,
            format = ExportFormat.JPEG,
            maintainExif = true,
            fallbackMetadata = meta,
            outputWidth = 3000,
            outputHeight = 2000,
        )
        val extractedJpeg = ExifMetadataInjector.extractJpegExifPayload(injectedJpeg)
        assertNotNull(extractedJpeg)
        assertTrue(String(extractedJpeg, Charsets.ISO_8859_1).contains("ILCE-7M4"))

        val minimalPng = byteArrayOf(
            0x89.toByte(), 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a,
            0x00, 0x00, 0x00, 0x0d, 0x49, 0x48, 0x44, 0x52,
            0x00, 0x00, 0x00, 0x01, 0x00, 0x00, 0x00, 0x01, 0x08, 0x02, 0x00, 0x00, 0x00,
            0x90.toByte(), 0x77, 0x53, 0xde.toByte(),
            0x00, 0x00, 0x00, 0x00, 0x49, 0x45, 0x4e, 0x44, 0xae.toByte(), 0x42, 0x60, 0x82.toByte(),
        )
        val injectedPng = ExifMetadataInjector.applyExifMetadata(
            encodedBytes = minimalPng,
            sourceBytes = injectedJpeg,
            format = ExportFormat.PNG,
            maintainExif = true,
            fallbackMetadata = meta,
            outputWidth = 3000,
            outputHeight = 2000,
        )
        val extractedPng = ExifMetadataInjector.extractPngExifPayload(injectedPng)
        assertNotNull(extractedPng)
        assertTrue(String(extractedPng, Charsets.ISO_8859_1).contains("SONY"))
    }

    @Test
    fun allSixteenThemesAndCollageRenderViaSkia() {
        val fonts = FontRegistry(localAssets)
        val logos = MakerLogoRegistry(localAssets)
        val surface = Surface.makeRasterN32Premul(600, 400)
        surface.canvas.clear(0xFF336699.toInt())
        val sampleImg = surface.makeImageSnapshot()
        surface.close()

        val photo = PhotoItem(
            id = "test-1",
            localPath = "/tmp/test.jpg",
            fileName = "DSC001.jpg",
            mimeType = "image/jpeg",
            sourceSizeBytes = 250_000L,
            width = 600,
            height = 400,
            exif = ExifMetadata(
                make = "SONY",
                model = "ILCE-7M4",
                lensModel = "FE 35mm F1.4 GM",
                focalLength = "35mm",
                focalLengthIn35mm = "35mm",
                fNumber = "F1.4",
                iso = "ISO100",
                exposureTime = "1/500s",
                takenAt = "2026-12-30 12:34:56",
            ),
        )

        assertEquals(16, ThemeRegistry.all.size)
        for (theme in ThemeRegistry.all) {
            val out = ThemeRegistry.render(
                source = sampleImg,
                photo = photo,
                settings = AppSettings(selectedThemeId = theme.id, enableWatermark = true, watermarkText = "Pixframe"),
                fonts = fonts,
                logos = logos,
                outputScale = 0.25f,
                applyFixedWidth = false,
            )
            assertTrue(out.width > 0 && out.height > 0, "Theme ${theme.id} rendered empty")
            out.close()
        }

        val strapEncoded = CanvasSandbox.encodeWithExifAndSizeGuard(
            rendered = ThemeRegistry.render(sampleImg, photo, AppSettings(selectedThemeId = "Strap"), fonts, logos, 0.25f, false),
            photo = photo,
            sourceBytes = null,
            settings = AppSettings(selectedThemeId = "Strap", maintainExif = true),
            baseName = "DSC001_strap",
        )
        assertNotNull(ExifMetadataInjector.extractJpegExifPayload(strapEncoded.bytes))

        val collage = CollageRenderer.render(listOf(sampleImg, sampleImg), CollageSettings(), outputScale = 0.25f)
        assertTrue(collage.width > 0 && collage.height > 0)
        collage.close()
        sampleImg.close()
    }

    @Test
    fun zipBuilderProducesReadableArchiveAndUpdateParserWorks() {
        val zipBytes = ZipArchiveBuilder.buildStoredZip(
            listOf(
                ZipEntryData("a.txt", "hello-pixframe".encodeToByteArray()),
                ZipEntryData("b.txt", "ios-kotlin-native".encodeToByteArray()),
            ),
        )
        val decoded = linkedMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
            while (true) {
                val entry = zis.nextEntry ?: break
                decoded[entry.name] = zis.readBytes().decodeToString()
            }
        }
        assertEquals("hello-pixframe", decoded["a.txt"])
        assertEquals("ios-kotlin-native", decoded["b.txt"])

        assertEquals("RICOH", ShortMakerName.shorten("RICOH IMAGING COMPANY, LTD."))
        assertEquals("lumix", MakerLogoRegistry.findMakerLogo("Panasonic", "DC-S5M2")?.file)
        assertTrue(AppUpdateParser.compareVersions("3.0.0", "3.1.0") < 0)
        assertEquals(0, AppUpdateParser.compareVersions("v3.0.0", "3.0.0"))

        val preset = MetadataPreset(id = "p1", name = "Film", make = "LEICA", model = "M6", focalLength = "50mm")
        val settings = AppSettings(
            presets = listOf(preset),
            activePresetId = "p1",
            focalLengthMode = FocalLengthMode.CROP_FACTOR,
            focalLengthRatio = 1.5,
            dateNotation = "2001년 01월 01일",
        )
        assertEquals("75mm", settings.resolveFocalLength(ExifMetadata(focalLength = "35mm")))
        assertEquals("2026년 12월 29일", settings.resolveTakenAt(ExifMetadata(takenAt = "2026-12-29 14:30:00")))

        val releaseJson = """
            {
              "tag_name": "v3.1.0",
              "html_url": "https://github.com/yldst-dev/Pixframe/releases/tag/v3.1.0",
              "draft": false,
              "prerelease": false,
              "body": "AltStore Source\n\nhttps://github.com/yldst-dev/Pixframe/releases/latest/download/altstore-source.json\n\n- Kotlin iOS release",
              "assets": [
                {
                  "name": "Pixframe-altstore.ipa",
                  "size": 12345678,
                  "browser_download_url": "https://github.com/yldst-dev/Pixframe/releases/download/v3.1.0/Pixframe-altstore.ipa"
                }
              ]
            }
        """.trimIndent()
        val info = AppUpdateParser.parseLatestRelease(releaseJson, "3.0.0")
        assertNotNull(info)
        assertEquals("3.1.0", info.versionName)
        assertEquals("- Kotlin iOS release", info.releaseNotes)
        assertNull(AppUpdateParser.parseLatestRelease(releaseJson, "3.1.0"))
    }
}
