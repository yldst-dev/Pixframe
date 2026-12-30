package com.yldst.pixframe

import com.yldst.pixframe.data.AssetLoader
import com.yldst.pixframe.domain.AppSettings
import com.yldst.pixframe.domain.ExifMetadata
import com.yldst.pixframe.domain.ExportFormat
import com.yldst.pixframe.engine.exif.ExifMetadataInjector
import com.yldst.pixframe.engine.render.CanvasSandbox
import com.yldst.pixframe.engine.render.FontRegistry
import com.yldst.pixframe.engine.render.MakerLogoRegistry
import com.yldst.pixframe.engine.render.ThemeRegistry
import com.yldst.pixframe.platform.IosHaptics
import com.yldst.pixframe.platform.IosMediaBridge
import com.yldst.pixframe.platform.IosSettingsStorage
import com.yldst.pixframe.platform.toNSData
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.runBlocking
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Surface
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSUUID
import platform.Foundation.NSUserDefaults
import platform.Foundation.writeToFile
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class IosRuntimeTest {
    @OptIn(ExperimentalForeignApi::class)
    @Test
    fun imageIoInspectionDecodeRenderAndExifRoundTripOnIos() = runBlocking {
        val surface = Surface.makeRasterN32Premul(600, 400)
        surface.canvas.clear(0xFF285580.toInt())
        val snapshot = surface.makeImageSnapshot()
        surface.close()
        val rawJpeg = snapshot.encodeToData(EncodedImageFormat.JPEG, 92)?.bytes
        snapshot.close()
        assertNotNull(rawJpeg)

        val meta = ExifMetadata(
            make = "SONY",
            model = "ILCE-7M4",
            lensModel = "FE 35mm F1.4 GM",
            focalLength = "35mm",
            focalLengthIn35mm = "35mm",
            fNumber = "F1.4",
            iso = "ISO100",
            exposureTime = "1/500s",
            takenAt = "2026-12-30 15:00:00",
        )
        val sourceWithExif = ExifMetadataInjector.applyExifMetadata(
            encodedBytes = rawJpeg,
            sourceBytes = null,
            format = ExportFormat.JPEG,
            maintainExif = true,
            fallbackMetadata = meta,
            outputWidth = 600,
            outputHeight = 400,
        )

        val tmpIn = "${NSTemporaryDirectory()}ios_test_in_${NSUUID().UUIDString}.jpg"
        val tmpOut = "${NSTemporaryDirectory()}ios_test_out_${NSUUID().UUIDString}.jpg"
        try {
            assertTrue(sourceWithExif.toNSData().writeToFile(tmpIn, atomically = true))

            val bridge = IosMediaBridge()
            val photo = bridge.inspectLocalFile(tmpIn)
            assertNotNull(photo)
            assertEquals(600, photo.width)
            assertEquals(400, photo.height)
            assertEquals("SONY", photo.exif.make)
            assertEquals("ILCE-7M4", photo.exif.model)
            assertEquals("FE 35mm F1.4 GM", photo.exif.lensModel)
            assertEquals("F1.4", photo.exif.fNumber)
            assertEquals("ISO100", photo.exif.iso)
            assertEquals("1/500s", photo.exif.exposureTime)
            assertEquals("35mm", photo.exif.focalLength)

            val decoded = bridge.decodeSkiaImage(tmpIn, 1600)
            assertNotNull(decoded)
            assertEquals(600, decoded.width)
            assertEquals(400, decoded.height)

            val emptyAssets = object : AssetLoader {
                override fun loadBytes(relativePath: String): ByteArray? = null
            }
            val fonts = FontRegistry(emptyAssets)
            val measureStyle = CanvasSandbox.makeTextStyle(fonts, "Barlow", 500, false, 70f, 0xFF000000.toInt())
            assertTrue(measureStyle.measureText("SONY ILCE-7M4") > 350f)

            val rendered = ThemeRegistry.render(
                source = decoded,
                photo = photo,
                settings = AppSettings(selectedThemeId = "Strap", maintainExif = true),
                fonts = fonts,
                logos = MakerLogoRegistry(emptyAssets),
                outputScale = 0.25f,
                applyFixedWidth = false,
            )
            val encoded = CanvasSandbox.encodeWithExifAndSizeGuard(
                rendered = rendered,
                photo = photo,
                sourceBytes = sourceWithExif,
                settings = AppSettings(selectedThemeId = "Strap", maintainExif = true),
                baseName = "ios_test_strap",
            )
            decoded.close()
            assertTrue(encoded.bytes.toNSData().writeToFile(tmpOut, atomically = true))

            val inspectedOut = bridge.inspectLocalFile(tmpOut)
            assertNotNull(inspectedOut)
            assertEquals("SONY", inspectedOut.exif.make)
            assertEquals("ILCE-7M4", inspectedOut.exif.model)
            assertEquals("FE 35mm F1.4 GM", inspectedOut.exif.lensModel)
        } finally {
            NSFileManager.defaultManager.removeItemAtPath(tmpIn, null)
            NSFileManager.defaultManager.removeItemAtPath(tmpOut, null)
        }
    }

    @Test
    fun settingsStorageRoundTripAndHapticsWork() {
        val defaults = NSUserDefaults.standardUserDefaults
        val key = "pixframe_app_settings_v1"
        defaults.removeObjectForKey(key)
        try {
            val storage = IosSettingsStorage()
            val custom = AppSettings(
                selectedThemeId = "Monitor",
                themeDarkMode = true,
                jpegQuality = 88,
            )
            storage.saveSettings(custom)

            val loaded = storage.loadSettings()
            assertEquals("Monitor", loaded.selectedThemeId)
            assertTrue(loaded.themeDarkMode)
            assertEquals(88, loaded.jpegQuality)

            val haptics = IosHaptics()
            haptics.tick()
            haptics.click()
            haptics.confirm()
            haptics.error()
        } finally {
            defaults.removeObjectForKey(key)
        }
    }
}
