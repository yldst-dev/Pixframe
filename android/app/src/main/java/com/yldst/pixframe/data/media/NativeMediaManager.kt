package com.yldst.pixframe.data.media

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import com.yldst.pixframe.domain.AppSettings
import com.yldst.pixframe.domain.ExportFormat
import com.yldst.pixframe.domain.PhotoItem
import com.yldst.pixframe.engine.exif.ExifMetadataInjector
import com.yldst.pixframe.engine.exif.ExifParser
import com.yldst.pixframe.engine.render.CanvasSandbox
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.OutputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class EncodedImageResult(
    val bytes: ByteArray,
    val format: ExportFormat,
    val fileName: String,
)

class NativeMediaManager(private val context: Context) {
    private val resolver = context.contentResolver

    suspend fun inspectUri(uri: Uri): PhotoItem? = withContext(Dispatchers.IO) {
        runCatching {
            runCatching {
                resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val meta = queryDisplayMeta(uri)
            val exif = resolver.openInputStream(uri)?.use { ExifParser.parse(it) } ?: com.yldst.pixframe.domain.ExifMetadata()
            val dims = probeDimensions(uri) ?: return@runCatching null
            PhotoItem(
                id = UUID.randomUUID().toString(),
                uriString = uri.toString(),
                fileName = meta.first,
                mimeType = resolver.getType(uri) ?: "image/jpeg",
                sourceSizeBytes = meta.second,
                width = dims.first,
                height = dims.second,
                exif = exif,
            )
        }.getOrNull()
    }

    suspend fun decodeBitmap(uri: Uri, maxLongEdge: Int? = null): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            val source = ImageDecoder.createSource(resolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                decoder.isMutableRequired = false
                if (maxLongEdge != null && maxLongEdge > 0) {
                    val w = info.size.width
                    val h = info.size.height
                    val longest = max(w, h)
                    if (longest > maxLongEdge) {
                        val scale = maxLongEdge.toFloat() / longest.toFloat()
                        decoder.setTargetSize(
                            (w * scale).roundToInt().coerceAtLeast(1),
                            (h * scale).roundToInt().coerceAtLeast(1),
                        )
                    }
                }
            }
        }.getOrNull()
    }

    suspend fun readSourceBytes(uri: Uri, maxBytes: Long = 35L * 1024L * 1024L): ByteArray? = withContext(Dispatchers.IO) {
        runCatching {
            resolver.openInputStream(uri)?.use { input ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(16 * 1024)
                var total = 0L
                while (true) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    total += read
                    if (total > maxBytes) return@use null
                    out.write(buf, 0, read)
                }
                out.toByteArray()
            }
        }.getOrNull()
    }

    fun encodeWithExifAndSizeGuard(
        bitmap: Bitmap,
        photo: PhotoItem,
        sourceBytes: ByteArray?,
        settings: AppSettings,
        baseName: String,
    ): EncodedImageResult {
        val requested = encodeSingle(bitmap, photo, sourceBytes, settings.exportFormat, settings.jpegQuality, settings.maintainExif)
        val sourceLimit = if (photo.sourceSizeBytes > 0L) photo.sourceSizeBytes * 2L else Long.MAX_VALUE
        if (requested.size <= sourceLimit) {
            return EncodedImageResult(requested, settings.exportFormat, "$baseName.${settings.exportFormat.extension}")
        }

        val candidates = listOf(92, 86, 80, 72, 64, 56, 48, 40, 32, 24, 16, 10)
            .filter { settings.exportFormat != ExportFormat.JPEG || it < settings.jpegQuality }

        var bestBytes = requested
        var bestFormat = settings.exportFormat
        for (q in candidates) {
            val encoded = encodeSingle(bitmap, photo, sourceBytes, ExportFormat.JPEG, q, settings.maintainExif)
            if (encoded.size < bestBytes.size) {
                bestBytes = encoded
                bestFormat = ExportFormat.JPEG
            }
            if (encoded.size <= sourceLimit) {
                return EncodedImageResult(encoded, ExportFormat.JPEG, "$baseName.jpg")
            }
        }

        val sourceLongEdge = max(photo.width, photo.height).coerceAtLeast(1)
        val currentLongEdge = max(bitmap.width, bitmap.height).coerceAtLeast(1)
        val sizeScale = sqrt(sourceLimit.toDouble() / bestBytes.size.coerceAtLeast(1)) * 0.95
        val edgeScale = sourceLongEdge.toDouble() / currentLongEdge
        val scale = min(1.0, min(edgeScale, sizeScale)).coerceAtLeast(0.05)
        if (scale < 1.0) {
            val resized = CanvasSandbox.resizeBitmap(
                bitmap,
                (bitmap.width * scale).roundToInt().coerceAtLeast(1),
                (bitmap.height * scale).roundToInt().coerceAtLeast(1),
            )
            try {
                for (q in candidates) {
                    val encoded = encodeSingle(resized, photo, sourceBytes, ExportFormat.JPEG, q, settings.maintainExif)
                    if (encoded.size < bestBytes.size) {
                        bestBytes = encoded
                        bestFormat = ExportFormat.JPEG
                    }
                    if (encoded.size <= sourceLimit) {
                        return EncodedImageResult(encoded, ExportFormat.JPEG, "$baseName.jpg")
                    }
                }
            } finally {
                resized.recycle()
            }
        }

        return EncodedImageResult(bestBytes, bestFormat, "$baseName.${bestFormat.extension}")
    }

    fun encodeBitmapSimple(bitmap: Bitmap, format: ExportFormat, quality: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val compressFormat = when (format) {
            ExportFormat.JPEG -> Bitmap.CompressFormat.JPEG
            ExportFormat.PNG -> Bitmap.CompressFormat.PNG
        }
        bitmap.compress(compressFormat, quality.coerceIn(10, 100), out)
        return out.toByteArray()
    }

    suspend fun saveToGallery(fileName: String, mimeType: String, bytes: ByteArray): Uri = withContext(Dispatchers.IO) {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, sanitizeFileName(fileName))
            put(MediaStore.Images.Media.MIME_TYPE, mimeType)
            put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/$ALBUM_NAME")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: error("Failed to create MediaStore entry")
        try {
            resolver.openOutputStream(uri)?.use { stream ->
                stream.write(bytes)
                stream.flush()
            } ?: error("Failed to open MediaStore output stream")
            val done = ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }
            resolver.update(uri, done, null, null)
            uri
        } catch (e: Throwable) {
            resolver.delete(uri, null, null)
            throw e
        }
    }

    suspend fun saveToSafDirectory(treeUri: Uri, fileName: String, mimeType: String, bytes: ByteArray): Uri =
        withContext(Dispatchers.IO) {
            val docId = DocumentsContract.getTreeDocumentId(treeUri)
            val dirUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
            val docUri = DocumentsContract.createDocument(resolver, dirUri, mimeType, sanitizeFileName(fileName))
                ?: error("Failed to create document in selected folder")
            resolver.openOutputStream(docUri)?.use { stream ->
                stream.write(bytes)
                stream.flush()
            } ?: error("Failed to write document")
            docUri
        }

    suspend fun openZipOutputStream(uri: Uri): ZipOutputStream = withContext(Dispatchers.IO) {
        val raw: OutputStream = resolver.openOutputStream(uri) ?: error("Failed to open ZIP output stream")
        ZipOutputStream(raw)
    }

    fun writeZipEntry(zip: ZipOutputStream, entryName: String, bytes: ByteArray) {
        zip.putNextEntry(ZipEntry(sanitizeFileName(entryName)))
        zip.write(bytes)
        zip.closeEntry()
    }

    suspend fun writeShareFile(fileName: String, bytes: ByteArray): Uri = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        dir.listFiles()?.filter { System.currentTimeMillis() - it.lastModified() > 30L * 60L * 1000L }?.forEach { it.delete() }
        val file = File(dir, sanitizeFileName(fileName))
        file.writeBytes(bytes)
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    fun buildExportBaseName(originalFileName: String, themeName: String, indexSuffix: Int? = null): String {
        val stem = originalFileName.substringBeforeLast('.').ifBlank { "photo" }
        val themeSlug = themeName.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
        val idx = indexSuffix?.let { "_${it + 1}" }.orEmpty()
        return "${stem}_${themeSlug}$idx"
    }

    private fun encodeSingle(
        bitmap: Bitmap,
        photo: PhotoItem,
        sourceBytes: ByteArray?,
        format: ExportFormat,
        quality: Int,
        maintainExif: Boolean,
    ): ByteArray {
        val raw = encodeBitmapSimple(bitmap, format, quality)
        return ExifMetadataInjector.applyExifMetadata(
            encodedBytes = raw,
            sourceBytes = sourceBytes,
            format = format,
            maintainExif = maintainExif,
            fallbackMetadata = photo.exif,
            outputWidth = bitmap.width,
            outputHeight = bitmap.height,
        )
    }

    private fun probeDimensions(uri: Uri): Pair<Int, Int>? {
        var dims: Pair<Int, Int>? = null
        val source = ImageDecoder.createSource(resolver, uri)
        val tiny = runCatching {
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                dims = info.size.width to info.size.height
                decoder.setTargetSize(1, 1)
            }
        }.getOrNull()
        tiny?.recycle()
        return dims?.takeIf { it.first > 0 && it.second > 0 }
    }

    private fun queryDisplayMeta(uri: Uri): Pair<String, Long> {
        var name = "photo_${System.currentTimeMillis()}.jpg"
        var size = 0L
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIdx >= 0) cursor.getString(nameIdx)?.takeIf { it.isNotBlank() }?.let { name = it }
                if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) size = cursor.getLong(sizeIdx)
            }
        }
        return name to size
    }

    private fun sanitizeFileName(name: String): String {
        val cleaned = name.replace(Regex("""[\\/:*?"<>|]"""), "_").trim()
        return cleaned.ifBlank { "pixframe_${System.currentTimeMillis()}.jpg" }
    }

    companion object {
        const val ALBUM_NAME = "EXIF Frame"
    }
}
