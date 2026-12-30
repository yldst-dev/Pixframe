package com.yldst.pixframe

import com.yldst.pixframe.domain.AppSettings
import com.yldst.pixframe.domain.ExifMetadata
import com.yldst.pixframe.domain.ExportFormat
import com.yldst.pixframe.domain.FocalLengthMode
import com.yldst.pixframe.domain.MetadataPreset
import com.yldst.pixframe.engine.exif.ExifMetadataInjector
import com.yldst.pixframe.engine.exif.ExifParser
import com.yldst.pixframe.engine.render.MakerLogoRegistry
import com.yldst.pixframe.engine.render.ShortMakerName
import com.yldst.pixframe.engine.render.ThemeRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExifAndEngineTest {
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
        assertTrue(String(extractedJpeg!!, Charsets.ISO_8859_1).contains("ILCE-7M4"))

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
        assertTrue(String(extractedPng!!, Charsets.ISO_8859_1).contains("SONY"))
    }

    @Test
    fun makerLogoAndShortMakerResolution() {
        assertEquals("RICOH", ShortMakerName.shorten("RICOH IMAGING COMPANY, LTD."))
        assertEquals("OM SYSTEM", ShortMakerName.shorten("OM DIGITAL SOLUTIONS"))
        assertEquals("lumix", MakerLogoRegistry.findMakerLogo("Panasonic", "DC-S5M2")?.file)
        assertEquals("fujifilm", MakerLogoRegistry.findMakerLogo("FUJIFILM", "X100VI")?.file)
        assertEquals("leica", MakerLogoRegistry.findMakerLogo("LEICA CAMERA AG", "Q3")?.file)
    }

    @Test
    fun settingsResolutionAndThemeCount() {
        assertEquals(16, ThemeRegistry.all.size)
        val preset = MetadataPreset(id = "p1", name = "Film", make = "LEICA", model = "M6", focalLength = "50mm")
        val settings = AppSettings(
            presets = listOf(preset),
            activePresetId = "p1",
            focalLengthMode = FocalLengthMode.CROP_FACTOR,
            focalLengthRatio = 1.5,
            dateNotation = "2001년 01월 01일",
        )
        val photoExif = ExifMetadata(make = "SONY", model = "A7", focalLength = "35mm", takenAt = "2026-12-29 14:30:00")
        assertEquals("LEICA", settings.resolveMake(photoExif))
        assertEquals("M6", settings.resolveModel(photoExif))
        assertEquals("75mm", settings.resolveFocalLength(photoExif))
        assertEquals("2026년 12월 29일", settings.resolveTakenAt(photoExif))
    }
}
