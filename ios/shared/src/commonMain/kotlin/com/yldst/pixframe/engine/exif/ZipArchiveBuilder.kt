package com.yldst.pixframe.engine.exif

data class ZipEntryData(
    val fileName: String,
    val bytes: ByteArray,
)

object ZipArchiveBuilder {
    fun buildStoredZip(entries: List<ZipEntryData>): ByteArray {
        val out = GrowableByteBuffer(entries.sumOf { it.bytes.size + 128 } + 64)
        val centralDir = GrowableByteBuffer(entries.size * 96 + 32)
        var offset = 0

        for (entry in entries) {
            val nameBytes = entry.fileName.encodeToByteArray()
            val crc = Crc32.compute(entry.bytes)
            val size = entry.bytes.size.toLong()

            val localHeader = ByteArray(30)
            putU32LE(localHeader, 0, 0x04034b50L)
            putU16LE(localHeader, 4, 20)
            putU16LE(localHeader, 6, 0x0800)
            putU16LE(localHeader, 8, 0)
            putU32LE(localHeader, 14, crc)
            putU32LE(localHeader, 18, size)
            putU32LE(localHeader, 22, size)
            putU16LE(localHeader, 26, nameBytes.size)
            out.write(localHeader)
            out.write(nameBytes)
            out.write(entry.bytes)

            val cdHeader = ByteArray(46)
            putU32LE(cdHeader, 0, 0x02014b50L)
            putU16LE(cdHeader, 4, 20)
            putU16LE(cdHeader, 6, 20)
            putU16LE(cdHeader, 8, 0x0800)
            putU16LE(cdHeader, 10, 0)
            putU32LE(cdHeader, 16, crc)
            putU32LE(cdHeader, 20, size)
            putU32LE(cdHeader, 24, size)
            putU16LE(cdHeader, 28, nameBytes.size)
            putU32LE(cdHeader, 42, offset.toLong())
            centralDir.write(cdHeader)
            centralDir.write(nameBytes)

            offset += 30 + nameBytes.size + entry.bytes.size
        }

        val cdBytes = centralDir.toByteArray()
        out.write(cdBytes)

        val eocd = ByteArray(22)
        putU32LE(eocd, 0, 0x06054b50L)
        putU16LE(eocd, 8, entries.size)
        putU16LE(eocd, 10, entries.size)
        putU32LE(eocd, 12, cdBytes.size.toLong())
        putU32LE(eocd, 16, offset.toLong())
        out.write(eocd)
        return out.toByteArray()
    }

    private fun putU16LE(buf: ByteArray, offset: Int, value: Int) {
        buf[offset] = (value and 0xff).toByte()
        buf[offset + 1] = ((value ushr 8) and 0xff).toByte()
    }

    private fun putU32LE(buf: ByteArray, offset: Int, value: Long) {
        buf[offset] = (value and 0xffL).toByte()
        buf[offset + 1] = ((value ushr 8) and 0xffL).toByte()
        buf[offset + 2] = ((value ushr 16) and 0xffL).toByte()
        buf[offset + 3] = ((value ushr 24) and 0xffL).toByte()
    }
}
