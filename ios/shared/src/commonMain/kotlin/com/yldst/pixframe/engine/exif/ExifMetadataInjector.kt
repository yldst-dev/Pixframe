package com.yldst.pixframe.engine.exif

import com.yldst.pixframe.domain.ExifMetadata
import com.yldst.pixframe.domain.ExportFormat
import kotlin.math.abs
import kotlin.math.roundToInt

internal object Crc32 {
    private val table = IntArray(256) { n ->
        var c = n
        repeat(8) {
            c = if ((c and 1) != 0) (0xedb88320.toInt() xor (c ushr 1)) else (c ushr 1)
        }
        c
    }

    fun compute(bytes: ByteArray, offset: Int = 0, length: Int = bytes.size - offset): Long {
        var c = 0xffffffff.toInt()
        for (i in offset until offset + length) {
            c = table[(c xor (bytes[i].toInt() and 0xff)) and 0xff] xor (c ushr 8)
        }
        return (c xor 0xffffffff.toInt()).toLong() and 0xffffffffL
    }
}

internal class GrowableByteBuffer(initialCapacity: Int = 4096) {
    private var buf = ByteArray(initialCapacity.coerceAtLeast(64))
    private var size = 0

    fun write(bytes: ByteArray, offset: Int = 0, length: Int = bytes.size - offset) {
        if (length <= 0) return
        ensureCapacity(size + length)
        bytes.copyInto(buf, size, offset, offset + length)
        size += length
    }

    fun toByteArray(): ByteArray = buf.copyOf(size)

    private fun ensureCapacity(required: Int) {
        if (required <= buf.size) return
        var next = buf.size * 2
        while (next < required) next *= 2
        buf = buf.copyOf(next)
    }
}

object ExifMetadataInjector {
    private val EXIF_PREFIX = byteArrayOf(0x45, 0x78, 0x69, 0x66, 0x00, 0x00)
    private val PNG_SIGNATURE = byteArrayOf(
        0x89.toByte(), 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a,
    )
    private val PNG_EXIF_CHUNK = byteArrayOf(0x65, 0x58, 0x49, 0x66)
    private val EXIF_DATE_REGEX =
        Regex("""^(\d{4})[-:/](\d{2})[-:/](\d{2})(?:[T ](\d{2}):(\d{2})(?::(\d{2}))?)?""")

    private data class TiffEntry(
        val tag: Int,
        val type: Int,
        val count: Int,
        val data: ByteArray,
    )

    private data class TiffContext(
        val bytes: ByteArray,
        val littleEndian: Boolean,
        val tiffOffset: Int,
    )

    private data class IfdLayout(
        val entryOffsets: IntArray,
        val nextPointerOffset: Int,
    )

    fun applyExifMetadata(
        encodedBytes: ByteArray,
        sourceBytes: ByteArray?,
        format: ExportFormat,
        maintainExif: Boolean,
        fallbackMetadata: ExifMetadata?,
        outputWidth: Int,
        outputHeight: Int,
    ): ByteArray {
        if (!maintainExif) return encodedBytes
        val extracted = sourceBytes?.let { extractJpegExifPayload(it) ?: extractPngExifPayload(it) }
        val payload = extracted?.let { refreshSourceExif(it, outputWidth, outputHeight) }
            ?: createExifPayloadFromMetadata(fallbackMetadata)
            ?: return encodedBytes
        val normalized = normalizeExifOrientation(payload)
        return when (format) {
            ExportFormat.JPEG -> insertJpegExif(encodedBytes, normalized)
            ExportFormat.PNG -> insertPngExif(encodedBytes, normalized)
        }
    }

    fun extractJpegExifPayload(bytes: ByteArray): ByteArray? {
        if (!isJpeg(bytes)) return null
        var offset = 2
        while (offset + 4 <= bytes.size) {
            if (u8(bytes, offset) != 0xff) return null
            val marker = u8(bytes, offset + 1)
            if (marker == 0xda || marker == 0xd9) return null
            if (isStandaloneJpegMarker(marker)) {
                offset += 2
                continue
            }
            val length = readU16BE(bytes, offset + 2)
            val segmentEnd = offset + 2 + length
            val payloadOffset = offset + 4
            if (length < 2 || segmentEnd > bytes.size) return null
            if (marker == 0xe1 && startsWith(bytes, payloadOffset, EXIF_PREFIX)) {
                return bytes.copyOfRange(payloadOffset, segmentEnd)
            }
            offset = segmentEnd
        }
        return null
    }

    fun extractPngExifPayload(bytes: ByteArray): ByteArray? {
        if (!isPng(bytes)) return null
        var offset = PNG_SIGNATURE.size
        while (offset + 12 <= bytes.size) {
            val length = readU32BE(bytes, offset).toInt()
            if (length < 0) return null
            val chunkEnd = offset + 12 + length
            if (chunkEnd > bytes.size) return null
            if (pngChunkType(bytes, offset) == "eXIf") {
                return concat(EXIF_PREFIX, bytes.copyOfRange(offset + 8, offset + 8 + length))
            }
            offset = chunkEnd
        }
        return null
    }

    fun createExifPayloadFromMetadata(metadata: ExifMetadata?): ByteArray? {
        if (metadata == null) return null
        val make = asciiValue(metadata.make)
        val model = asciiValue(metadata.model)
        val lensModel = asciiValue(metadata.lensModel)
        val dateTimeOriginal = formatExifDate(metadata.takenAt)?.let(::asciiValue)
        val iso = parseIso(metadata.iso)
        val fNumber = parseNumber(metadata.fNumber)
        val focalLength = parseNumber(metadata.focalLength)
        val exposureTime = parseExposure(metadata.exposureTime)

        val exifEntries = buildList {
            exposureTime?.let { add(TiffEntry(0x829a, 5, 1, it)) }
            fNumber?.let { rationalFromDecimal(it, 100) }?.let { add(TiffEntry(0x829d, 5, 1, it)) }
            isoEntry(iso)?.let(::add)
            dateTimeOriginal?.let { add(TiffEntry(0x9003, 2, it.size, it)) }
            focalLength?.let { rationalFromDecimal(it, 100) }?.let { add(TiffEntry(0x920a, 5, 1, it)) }
            focalLengthIn35mmEntry(metadata.focalLengthIn35mm)?.let(::add)
            lensModel?.let { add(TiffEntry(0xa434, 2, it.size, it)) }
        }

        val ifd0Base = buildList {
            make?.let { add(TiffEntry(0x010f, 2, it.size, it)) }
            model?.let { add(TiffEntry(0x0110, 2, it.size, it)) }
            add(TiffEntry(0x0112, 3, 1, shortLE(1)))
        }

        if (ifd0Base.size == 1 && exifEntries.isEmpty()) return null

        val tiffHeader = byteArrayOf(0x49, 0x49, 0x2a, 0x00, 0x08, 0x00, 0x00, 0x00)
        return if (exifEntries.isNotEmpty()) {
            val placeholder = ifd0Base + TiffEntry(0x8769, 4, 1, longLE(0))
            val exifIfdOffset = tiffHeader.size + measureIfdLength(placeholder)
            val ifd0Entries = ifd0Base + TiffEntry(0x8769, 4, 1, longLE(exifIfdOffset.toLong()))
            val ifd0 = buildIfd(ifd0Entries, tiffHeader.size)
            val exifIfd = buildIfd(exifEntries, exifIfdOffset)
            concat(EXIF_PREFIX, tiffHeader, ifd0, exifIfd)
        } else {
            concat(EXIF_PREFIX, tiffHeader, buildIfd(ifd0Base, tiffHeader.size))
        }
    }

    private fun refreshSourceExif(payload: ByteArray, width: Int, height: Int): ByteArray {
        val refreshed = payload.copyOf()
        val tiff = openTiff(refreshed) ?: return refreshed
        val ifd0Offset = readExifU32(refreshed, tiff.tiffOffset + 4, tiff.littleEndian).toInt()
        val ifd0 = readIfdLayout(tiff, ifd0Offset) ?: return refreshed
        writeExifLong(refreshed, ifd0.nextPointerOffset, 0L, tiff.littleEndian)

        val exifPointer = findIfdEntry(tiff, ifd0, 0x8769) ?: return refreshed
        if (readExifU16(refreshed, exifPointer + 2, tiff.littleEndian) != 4) return refreshed
        val exifIfdOffset = readExifU32(refreshed, exifPointer + 8, tiff.littleEndian).toInt()
        val exifIfd = readIfdLayout(tiff, exifIfdOffset) ?: return refreshed

        val wWriter = createDimensionWriter(tiff, exifIfd, 0xa002, width)
        val hWriter = createDimensionWriter(tiff, exifIfd, 0xa003, height)
        if (wWriter != null && hWriter != null) {
            wWriter()
            hWriter()
        }
        return refreshed
    }

    private fun normalizeExifOrientation(payload: ByteArray): ByteArray {
        val normalized = payload.copyOf()
        val tiff = openTiff(normalized) ?: return normalized
        val ifd0Offset = readExifU32(normalized, tiff.tiffOffset + 4, tiff.littleEndian).toInt()
        val ifd0 = readIfdLayout(tiff, ifd0Offset) ?: return normalized
        val orientationEntry = findIfdEntry(tiff, ifd0, 0x0112) ?: return normalized
        val type = readExifU16(normalized, orientationEntry + 2, tiff.littleEndian)
        val count = readExifU32(normalized, orientationEntry + 4, tiff.littleEndian)
        if (type == 3 && count >= 1L) {
            writeExifShort(normalized, orientationEntry + 8, 1, tiff.littleEndian)
        }
        return normalized
    }

    private fun insertJpegExif(jpegBytes: ByteArray, payload: ByteArray): ByteArray {
        val clean = removeJpegExifSegments(jpegBytes)
        val segmentLength = payload.size + 2
        if (segmentLength > 0xffff) return jpegBytes
        val segment = ByteArray(payload.size + 4)
        segment[0] = 0xff.toByte()
        segment[1] = 0xe1.toByte()
        writeU16BE(segment, 2, segmentLength)
        payload.copyInto(segment, 4)

        val insertOffset = findJpegExifInsertOffset(clean)
        return concat(
            clean.copyOfRange(0, insertOffset),
            segment,
            clean.copyOfRange(insertOffset, clean.size),
        )
    }

    private fun removeJpegExifSegments(bytes: ByteArray): ByteArray {
        if (!isJpeg(bytes)) return bytes
        val out = GrowableByteBuffer(bytes.size)
        out.write(bytes, 0, 2)
        var offset = 2
        while (offset + 4 <= bytes.size) {
            if (u8(bytes, offset) != 0xff) break
            val marker = u8(bytes, offset + 1)
            if (marker == 0xda || marker == 0xd9) break
            if (isStandaloneJpegMarker(marker)) {
                out.write(bytes, offset, 2)
                offset += 2
                continue
            }
            val length = readU16BE(bytes, offset + 2)
            val segmentEnd = offset + 2 + length
            if (length < 2 || segmentEnd > bytes.size) return bytes
            if (!(marker == 0xe1 && startsWith(bytes, offset + 4, EXIF_PREFIX))) {
                out.write(bytes, offset, segmentEnd - offset)
            }
            offset = segmentEnd
        }
        out.write(bytes, offset, bytes.size - offset)
        return out.toByteArray()
    }

    private fun findJpegExifInsertOffset(bytes: ByteArray): Int {
        var offset = 2
        while (offset + 4 <= bytes.size && u8(bytes, offset) == 0xff && u8(bytes, offset + 1) == 0xe0) {
            val length = readU16BE(bytes, offset + 2)
            val end = offset + 2 + length
            if (length < 2 || end > bytes.size) return 2
            offset = end
        }
        return offset
    }

    private fun insertPngExif(pngBytes: ByteArray, payload: ByteArray): ByteArray {
        if (!isPng(pngBytes)) return pngBytes
        val rawTiff = if (startsWith(payload, 0, EXIF_PREFIX)) {
            payload.copyOfRange(EXIF_PREFIX.size, payload.size)
        } else {
            payload
        }
        val exifChunk = createPngChunk(PNG_EXIF_CHUNK, rawTiff)
        val out = GrowableByteBuffer(pngBytes.size + exifChunk.size)
        out.write(pngBytes, 0, PNG_SIGNATURE.size)
        var offset = PNG_SIGNATURE.size
        var inserted = false
        while (offset + 12 <= pngBytes.size) {
            val length = readU32BE(pngBytes, offset).toInt()
            if (length < 0) return pngBytes
            val chunkEnd = offset + 12 + length
            if (chunkEnd > pngBytes.size) return pngBytes
            val type = pngChunkType(pngBytes, offset)
            if (type != "eXIf") {
                out.write(pngBytes, offset, chunkEnd - offset)
            }
            if (type == "IHDR" && !inserted) {
                out.write(exifChunk)
                inserted = true
            }
            offset = chunkEnd
        }
        return if (inserted) out.toByteArray() else pngBytes
    }

    private fun createPngChunk(type: ByteArray, data: ByteArray): ByteArray {
        val chunk = ByteArray(12 + data.size)
        writeU32BE(chunk, 0, data.size.toLong())
        type.copyInto(chunk, 4)
        data.copyInto(chunk, 8)
        val crc = Crc32.compute(chunk, 4, 4 + data.size)
        writeU32BE(chunk, 8 + data.size, crc)
        return chunk
    }

    private fun openTiff(bytes: ByteArray): TiffContext? {
        val tiffOffset = if (startsWith(bytes, 0, EXIF_PREFIX)) EXIF_PREFIX.size else 0
        if (bytes.size < tiffOffset + 8) return null
        val le = u8(bytes, tiffOffset) == 0x49 && u8(bytes, tiffOffset + 1) == 0x49
        val be = u8(bytes, tiffOffset) == 0x4d && u8(bytes, tiffOffset + 1) == 0x4d
        if ((!le && !be) || readExifU16(bytes, tiffOffset + 2, le) != 42) return null
        return TiffContext(bytes, le, tiffOffset)
    }

    private fun readIfdLayout(tiff: TiffContext, relativeOffset: Int): IfdLayout? {
        val ifdOffset = tiff.tiffOffset + relativeOffset
        if (relativeOffset < 8 || ifdOffset + 2 > tiff.bytes.size) return null
        val entryCount = readExifU16(tiff.bytes, ifdOffset, tiff.littleEndian)
        val nextPointerOffset = ifdOffset + 2 + entryCount * 12
        if (nextPointerOffset + 4 > tiff.bytes.size) return null
        val offsets = IntArray(entryCount) { index -> ifdOffset + 2 + index * 12 }
        return IfdLayout(offsets, nextPointerOffset)
    }

    private fun findIfdEntry(tiff: TiffContext, ifd: IfdLayout, tag: Int): Int? =
        ifd.entryOffsets.firstOrNull { readExifU16(tiff.bytes, it, tiff.littleEndian) == tag }

    private fun createDimensionWriter(
        tiff: TiffContext,
        ifd: IfdLayout,
        tag: Int,
        value: Int,
    ): (() -> Unit)? {
        val entryOffset = findIfdEntry(tiff, ifd, tag) ?: return null
        if (value <= 0 || readExifU32(tiff.bytes, entryOffset + 4, tiff.littleEndian) != 1L) return null
        val type = readExifU16(tiff.bytes, entryOffset + 2, tiff.littleEndian)
        return when {
            type == 3 && value <= 0xffff -> {
                { writeExifShort(tiff.bytes, entryOffset + 8, value, tiff.littleEndian) }
            }

            type == 4 -> {
                { writeExifLong(tiff.bytes, entryOffset + 8, value.toLong(), tiff.littleEndian) }
            }

            else -> null
        }
    }

    private fun measureIfdLength(entries: List<TiffEntry>): Int =
        2 + entries.size * 12 + 4 + entries.sumOf { if (it.data.size > 4) it.data.size else 0 }

    private fun buildIfd(entries: List<TiffEntry>, startOffset: Int): ByteArray {
        val headerLength = 2 + entries.size * 12 + 4
        val header = ByteArray(headerLength)
        val values = mutableListOf<ByteArray>()
        var valueOffset = startOffset + headerLength
        writeU16LE(header, 0, entries.size)
        entries.forEachIndexed { index, entry ->
            val off = 2 + index * 12
            writeU16LE(header, off, entry.tag)
            writeU16LE(header, off + 2, entry.type)
            writeU32LE(header, off + 4, entry.count.toLong())
            if (entry.data.size <= 4) {
                entry.data.copyInto(header, off + 8)
            } else {
                writeU32LE(header, off + 8, valueOffset.toLong())
                values.add(entry.data)
                valueOffset += entry.data.size
            }
        }
        return concat(*buildList {
            add(header)
            addAll(values)
        }.toTypedArray())
    }

    private fun asciiValue(value: String?): ByteArray? {
        val normalized = value?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return (normalized + "\u0000").encodeToByteArray()
    }

    private fun formatExifDate(value: String?): String? {
        val m = value?.trim()?.let { EXIF_DATE_REGEX.find(it) } ?: return null
        val month = m.groupValues[2].toIntOrNull() ?: return null
        val day = m.groupValues[3].toIntOrNull() ?: return null
        val hour = m.groupValues[4].ifEmpty { "00" }
        val minute = m.groupValues[5].ifEmpty { "00" }
        val second = m.groupValues[6].ifEmpty { "00" }
        if (month !in 1..12 || day !in 1..31) return null
        return "${m.groupValues[1]}:${m.groupValues[2]}:${m.groupValues[3]} $hour:$minute:$second"
    }

    private fun parseNumber(value: String?): Double? =
        value?.let { Regex("""[\d.]+""").find(it)?.value?.toDoubleOrNull() }?.takeIf { it.isFinite() && it > 0.0 }

    private fun parseIso(value: String?): Long? =
        value?.let { Regex("""\d+""").find(it)?.value?.toLongOrNull() }?.takeIf { it > 0L }

    private fun parseExposure(value: String?): ByteArray? {
        val normalized = value?.replace(Regex("""s$""", RegexOption.IGNORE_CASE), "")?.trim() ?: return null
        if (normalized.isEmpty()) return null
        val frac = Regex("""^(\d+(?:\.\d+)?)\s*/\s*(\d+(?:\.\d+)?)$""").find(normalized)
        if (frac != null) {
            val n = frac.groupValues[1].toDoubleOrNull()
            val d = frac.groupValues[2].toDoubleOrNull()
            if (n != null && d != null && n > 0.0 && d > 0.0) {
                return rationalFromDecimal(n / d, 1_000_000)
            }
        }
        val dec = normalized.toDoubleOrNull() ?: return null
        return rationalFromDecimal(dec, 1_000_000)
    }

    private fun isoEntry(iso: Long?): TiffEntry? = when {
        iso == null -> null
        iso <= 0xffffL -> TiffEntry(0x8827, 3, 1, shortLE(iso.toInt()))
        iso <= 0xffffffffL -> TiffEntry(0x8827, 4, 1, longLE(iso))
        else -> null
    }

    private fun focalLengthIn35mmEntry(value: String?): TiffEntry? {
        val fl = parseNumber(value)?.roundToInt() ?: return null
        return if (fl in 1..0xffff) TiffEntry(0xa405, 3, 1, shortLE(fl)) else null
    }

    private fun rationalFromDecimal(value: Double, scale: Int): ByteArray? {
        if (!value.isFinite() || value <= 0.0) return null
        val num = (value * scale).roundToInt().toLong().coerceAtLeast(1L)
        val den = scale.toLong()
        val g = gcd(num, den)
        val out = ByteArray(8)
        writeU32LE(out, 0, (num / g).coerceAtLeast(1L))
        writeU32LE(out, 4, (den / g).coerceAtLeast(1L))
        return out
    }

    private fun gcd(left: Long, right: Long): Long {
        var a = abs(left)
        var b = abs(right)
        while (b != 0L) {
            val rem = a % b
            a = b
            b = rem
        }
        return if (a == 0L) 1L else a
    }

    private fun shortLE(value: Int): ByteArray = ByteArray(2).apply { writeU16LE(this, 0, value) }

    private fun longLE(value: Long): ByteArray = ByteArray(4).apply { writeU32LE(this, 0, value) }

    private fun isJpeg(bytes: ByteArray): Boolean =
        bytes.size >= 2 && u8(bytes, 0) == 0xff && u8(bytes, 1) == 0xd8

    private fun isPng(bytes: ByteArray): Boolean = startsWith(bytes, 0, PNG_SIGNATURE)

    private fun isStandaloneJpegMarker(marker: Int): Boolean =
        marker == 0x01 || marker in 0xd0..0xd7

    private fun pngChunkType(bytes: ByteArray, offset: Int): String = buildString(4) {
        for (i in 0 until 4) append((bytes[offset + 4 + i].toInt() and 0xff).toChar())
    }

    private fun startsWith(bytes: ByteArray, offset: Int, prefix: ByteArray): Boolean {
        if (offset + prefix.size > bytes.size) return false
        for (i in prefix.indices) {
            if (bytes[offset + i] != prefix[i]) return false
        }
        return true
    }

    private fun concat(vararg parts: ByteArray): ByteArray {
        val total = parts.sumOf { it.size }
        val out = ByteArray(total)
        var offset = 0
        for (part in parts) {
            part.copyInto(out, offset)
            offset += part.size
        }
        return out
    }

    private fun u8(bytes: ByteArray, offset: Int): Int = bytes[offset].toInt() and 0xff

    private fun readU16BE(bytes: ByteArray, offset: Int): Int =
        (u8(bytes, offset) shl 8) or u8(bytes, offset + 1)

    private fun writeU16BE(bytes: ByteArray, offset: Int, value: Int) {
        bytes[offset] = ((value ushr 8) and 0xff).toByte()
        bytes[offset + 1] = (value and 0xff).toByte()
    }

    private fun readU32BE(bytes: ByteArray, offset: Int): Long =
        ((u8(bytes, offset).toLong() shl 24) or
            (u8(bytes, offset + 1).toLong() shl 16) or
            (u8(bytes, offset + 2).toLong() shl 8) or
            u8(bytes, offset + 3).toLong())

    private fun writeU32BE(bytes: ByteArray, offset: Int, value: Long) {
        bytes[offset] = ((value ushr 24) and 0xffL).toByte()
        bytes[offset + 1] = ((value ushr 16) and 0xffL).toByte()
        bytes[offset + 2] = ((value ushr 8) and 0xffL).toByte()
        bytes[offset + 3] = (value and 0xffL).toByte()
    }

    private fun writeU16LE(bytes: ByteArray, offset: Int, value: Int) {
        bytes[offset] = (value and 0xff).toByte()
        bytes[offset + 1] = ((value ushr 8) and 0xff).toByte()
    }

    private fun writeU32LE(bytes: ByteArray, offset: Int, value: Long) {
        bytes[offset] = (value and 0xffL).toByte()
        bytes[offset + 1] = ((value ushr 8) and 0xffL).toByte()
        bytes[offset + 2] = ((value ushr 16) and 0xffL).toByte()
        bytes[offset + 3] = ((value ushr 24) and 0xffL).toByte()
    }

    private fun readExifU16(bytes: ByteArray, offset: Int, le: Boolean): Int =
        if (le) u8(bytes, offset) or (u8(bytes, offset + 1) shl 8) else readU16BE(bytes, offset)

    private fun readExifU32(bytes: ByteArray, offset: Int, le: Boolean): Long =
        if (le) {
            u8(bytes, offset).toLong() or
                (u8(bytes, offset + 1).toLong() shl 8) or
                (u8(bytes, offset + 2).toLong() shl 16) or
                (u8(bytes, offset + 3).toLong() shl 24)
        } else {
            readU32BE(bytes, offset)
        }

    private fun writeExifShort(bytes: ByteArray, offset: Int, value: Int, le: Boolean) {
        if (le) writeU16LE(bytes, offset, value) else writeU16BE(bytes, offset, value)
    }

    private fun writeExifLong(bytes: ByteArray, offset: Int, value: Long, le: Boolean) {
        if (le) writeU32LE(bytes, offset, value) else writeU32BE(bytes, offset, value)
    }
}
