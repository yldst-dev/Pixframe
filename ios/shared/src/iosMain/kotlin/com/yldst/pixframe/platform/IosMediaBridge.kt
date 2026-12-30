package com.yldst.pixframe.platform

import com.yldst.pixframe.data.ExportFilePayload
import com.yldst.pixframe.data.MediaBridge
import com.yldst.pixframe.domain.ExifMetadata
import com.yldst.pixframe.domain.PhotoItem
import com.yldst.pixframe.engine.exif.ExifParser
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.useContents
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.Image
import org.jetbrains.skia.ImageInfo
import platform.CoreFoundation.CFDataRef
import platform.CoreFoundation.CFDictionaryRef
import platform.CoreFoundation.CFRelease
import platform.Foundation.CFBridgingRelease
import platform.Foundation.CFBridgingRetain
import platform.CoreGraphics.CGBitmapContextCreate
import platform.CoreGraphics.CGColorSpaceCreateDeviceRGB
import platform.CoreGraphics.CGColorSpaceRelease
import platform.CoreGraphics.CGContextDrawImage
import platform.CoreGraphics.CGContextRelease
import platform.CoreGraphics.CGImageAlphaInfo
import platform.CoreGraphics.CGImageGetHeight
import platform.CoreGraphics.CGImageGetWidth
import platform.CoreGraphics.CGImageRelease
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.kCGBitmapByteOrder32Big
import platform.Foundation.NSData
import platform.Foundation.NSDate
import platform.Foundation.NSFileManager
import platform.Foundation.NSNumber
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSUUID
import platform.Foundation.dataWithContentsOfFile
import platform.Foundation.timeIntervalSince1970
import platform.Foundation.writeToFile
import platform.ImageIO.CGImageSourceCopyPropertiesAtIndex
import platform.ImageIO.CGImageSourceCreateThumbnailAtIndex
import platform.ImageIO.CGImageSourceCreateWithData
import platform.ImageIO.kCGImagePropertyExifAuxDictionary
import platform.ImageIO.kCGImagePropertyExifAuxLensInfo
import platform.ImageIO.kCGImagePropertyExifAuxLensModel
import platform.ImageIO.kCGImagePropertyExifDateTimeOriginal
import platform.ImageIO.kCGImagePropertyExifDictionary
import platform.ImageIO.kCGImagePropertyExifExposureTime
import platform.ImageIO.kCGImagePropertyExifFNumber
import platform.ImageIO.kCGImagePropertyExifFocalLenIn35mmFilm
import platform.ImageIO.kCGImagePropertyExifFocalLength
import platform.ImageIO.kCGImagePropertyExifISOSpeedRatings
import platform.ImageIO.kCGImagePropertyExifLensModel
import platform.ImageIO.kCGImagePropertyOrientation
import platform.ImageIO.kCGImagePropertyPixelHeight
import platform.ImageIO.kCGImagePropertyPixelWidth
import platform.ImageIO.kCGImagePropertyTIFFDateTime
import platform.ImageIO.kCGImagePropertyTIFFDictionary
import platform.ImageIO.kCGImagePropertyTIFFMake
import platform.ImageIO.kCGImagePropertyTIFFModel
import platform.ImageIO.kCGImageSourceCreateThumbnailFromImageAlways
import platform.ImageIO.kCGImageSourceCreateThumbnailWithTransform
import platform.ImageIO.kCGImageSourceThumbnailMaxPixelSize
import platform.Photos.PHAccessLevelAddOnly
import platform.Photos.PHAssetCreationRequest
import platform.Photos.PHAssetResourceCreationOptions
import platform.Photos.PHAssetResourceTypePhoto
import platform.Photos.PHAuthorizationStatusAuthorized
import platform.Photos.PHAuthorizationStatusLimited
import platform.Photos.PHPhotoLibrary
import platform.PhotosUI.PHPickerConfiguration
import platform.PhotosUI.PHPickerFilter
import platform.PhotosUI.PHPickerResult
import platform.PhotosUI.PHPickerViewController
import platform.PhotosUI.PHPickerViewControllerDelegateProtocol
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerViewController
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene
import platform.UIKit.popoverPresentationController
import platform.UniformTypeIdentifiers.UTTypeImage
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import kotlin.coroutines.resume

@OptIn(ExperimentalForeignApi::class)
class IosMediaBridge : MediaBridge {
    private var activeDelegate: NSObject? = null

    private fun importsDir(): String {
        val dir = "${NSTemporaryDirectory()}pixframe-imports"
        NSFileManager.defaultManager.createDirectoryAtPath(dir, true, null, null)
        return dir
    }

    private fun exportsDir(): String {
        val dir = "${NSTemporaryDirectory()}pixframe-exports"
        NSFileManager.defaultManager.createDirectoryAtPath(dir, true, null, null)
        return dir
    }

    override suspend fun pickFromPhotos(): List<PhotoItem> {
        val pickedPaths = suspendCancellableCoroutine<List<Pair<String, String>>> { cont ->
            dispatch_async(dispatch_get_main_queue()) {
                val presenter = findTopViewController()
                if (presenter == null) {
                    cont.resume(emptyList())
                    return@dispatch_async
                }
                val config = PHPickerConfiguration().apply {
                    selectionLimit = 0
                    filter = PHPickerFilter.imagesFilter
                }
                val picker = PHPickerViewController(configuration = config)
                val delegate = object : NSObject(), PHPickerViewControllerDelegateProtocol {
                    override fun picker(picker: PHPickerViewController, didFinishPicking: List<*>) {
                        picker.dismissViewControllerAnimated(true, completion = null)
                        val results = didFinishPicking.filterIsInstance<PHPickerResult>()
                        if (results.isEmpty()) {
                            activeDelegate = null
                            if (cont.isActive) cont.resume(emptyList())
                            return
                        }
                        val dir = importsDir()
                        val collected = arrayOfNulls<Pair<String, String>>(results.size)
                        var remaining = results.size
                        results.forEachIndexed { index, result ->
                            val provider = result.itemProvider
                            val suggested = provider.suggestedName?.takeIf { it.isNotBlank() } ?: "photo_${index + 1}"
                            val typeId = UTTypeImage.identifier
                            if (!provider.hasItemConformingToTypeIdentifier(typeId)) {
                                remaining -= 1
                                if (remaining == 0) {
                                    activeDelegate = null
                                    if (cont.isActive) cont.resume(collected.filterNotNull())
                                }
                                return@forEachIndexed
                            }
                            provider.loadFileRepresentationForTypeIdentifier(typeId) { url, _ ->
                                if (url != null) {
                                    val srcPath = url.path
                                    val ext = url.pathExtension?.takeIf { it.isNotBlank() } ?: "jpg"
                                    val displayName = if (suggested.contains('.')) suggested else "$suggested.$ext"
                                    val destPath = "$dir/${NSUUID().UUIDString}.$ext"
                                    if (srcPath != null) {
                                        val ok = NSFileManager.defaultManager.copyItemAtPath(srcPath, destPath, null)
                                        if (ok) {
                                            collected[index] = destPath to displayName
                                        }
                                    }
                                }
                                dispatch_async(dispatch_get_main_queue()) {
                                    remaining -= 1
                                    if (remaining == 0) {
                                        activeDelegate = null
                                        if (cont.isActive) cont.resume(collected.filterNotNull())
                                    }
                                }
                            }
                        }
                    }
                }
                activeDelegate = delegate
                picker.delegate = delegate
                presenter.presentViewController(picker, animated = true, completion = null)
            }
        }

        return withContext(Dispatchers.IO) {
            pickedPaths.mapNotNull { (path, displayName) ->
                inspectLocalFileWithName(path, displayName)
            }
        }
    }

    override suspend fun pickFromFiles(): List<PhotoItem> {
        val pickedPaths = suspendCancellableCoroutine<List<Pair<String, String>>> { cont ->
            dispatch_async(dispatch_get_main_queue()) {
                val presenter = findTopViewController()
                if (presenter == null) {
                    cont.resume(emptyList())
                    return@dispatch_async
                }
                val picker = UIDocumentPickerViewController(
                    forOpeningContentTypes = listOf(UTTypeImage),
                    asCopy = true,
                ).apply {
                    allowsMultipleSelection = true
                }
                val delegate = object : NSObject(), UIDocumentPickerDelegateProtocol {
                    override fun documentPicker(
                        controller: UIDocumentPickerViewController,
                        didPickDocumentsAtURLs: List<*>,
                    ) {
                        activeDelegate = null
                        val dir = importsDir()
                        val out = mutableListOf<Pair<String, String>>()
                        didPickDocumentsAtURLs.filterIsInstance<NSURL>().forEach { url ->
                            val accessed = url.startAccessingSecurityScopedResource()
                            try {
                                val srcPath = url.path ?: return@forEach
                                val name = url.lastPathComponent ?: "photo.jpg"
                                val ext = url.pathExtension?.takeIf { it.isNotBlank() } ?: "jpg"
                                val destPath = "$dir/${NSUUID().UUIDString}.$ext"
                                if (NSFileManager.defaultManager.copyItemAtPath(srcPath, destPath, null)) {
                                    out += destPath to name
                                }
                            } finally {
                                if (accessed) url.stopAccessingSecurityScopedResource()
                            }
                        }
                        if (cont.isActive) cont.resume(out)
                    }

                    override fun documentPickerWasCancelled(controller: UIDocumentPickerViewController) {
                        activeDelegate = null
                        if (cont.isActive) cont.resume(emptyList())
                    }
                }
                activeDelegate = delegate
                picker.delegate = delegate
                presenter.presentViewController(picker, animated = true, completion = null)
            }
        }

        return withContext(Dispatchers.IO) {
            pickedPaths.mapNotNull { (path, displayName) ->
                inspectLocalFileWithName(path, displayName)
            }
        }
    }

    override suspend fun inspectLocalFile(path: String): PhotoItem? = withContext(Dispatchers.IO) {
        val name = path.substringAfterLast('/').ifBlank { "photo.jpg" }
        inspectLocalFileWithName(path, name)
    }

    private fun inspectLocalFileWithName(path: String, displayName: String): PhotoItem? {
        val nsData = NSData.dataWithContentsOfFile(path) ?: return null
        val bytes = nsData.toByteArray()
        if (bytes.isEmpty()) return null
        val cfData = CFBridgingRetain(nsData) as? CFDataRef ?: return null
        val source = CGImageSourceCreateWithData(cfData, null)
        CFRelease(cfData)
        if (source == null) return null

        var width = 0
        var height = 0
        var exif = ExifMetadata()
        try {
            val propsRef = CGImageSourceCopyPropertiesAtIndex(source, 0u, null)
            val props = propsRef?.let { CFBridgingRelease(it) as? Map<*, *> }
            if (props != null) {
                val rawW = (props[cfKey(kCGImagePropertyPixelWidth)] as? NSNumber)?.intValue ?: 0
                val rawH = (props[cfKey(kCGImagePropertyPixelHeight)] as? NSNumber)?.intValue ?: 0
                val orientation = (props[cfKey(kCGImagePropertyOrientation)] as? NSNumber)?.intValue ?: 1
                if (orientation in 5..8) {
                    width = rawH
                    height = rawW
                } else {
                    width = rawW
                    height = rawH
                }

                val tiff = props[cfKey(kCGImagePropertyTIFFDictionary)] as? Map<*, *>
                val exifDict = props[cfKey(kCGImagePropertyExifDictionary)] as? Map<*, *>
                val auxDict = props[cfKey(kCGImagePropertyExifAuxDictionary)] as? Map<*, *>
                val (xmpUpright, xmpLens) = ExifParser.extractXmpHints(bytes)

                val isoList = exifDict?.get(cfKey(kCGImagePropertyExifISOSpeedRatings)) as? List<*>
                val isoFirst = isoList?.firstOrNull()?.toString()
                val expSeconds = (exifDict?.get(cfKey(kCGImagePropertyExifExposureTime)) as? NSNumber)?.doubleValue

                exif = ExifParser.fromRawFields(
                    rawMake = tiff?.get(cfKey(kCGImagePropertyTIFFMake)) as? String,
                    rawModel = tiff?.get(cfKey(kCGImagePropertyTIFFModel)) as? String,
                    rawLensCandidates = listOf(
                        exifDict?.get(cfKey(kCGImagePropertyExifLensModel)) as? String,
                        auxDict?.get(cfKey(kCGImagePropertyExifAuxLensModel)) as? String,
                        auxDict?.get(cfKey(kCGImagePropertyExifAuxLensInfo)) as? String,
                        xmpLens,
                    ),
                    focalLengthValue = (exifDict?.get(cfKey(kCGImagePropertyExifFocalLength)) as? NSNumber)?.doubleValue,
                    focalLength35mmFilmValue = (exifDict?.get(cfKey(kCGImagePropertyExifFocalLenIn35mmFilm)) as? NSNumber)?.doubleValue,
                    uprightFocalLength35mmValue = xmpUpright,
                    fNumberValue = (exifDict?.get(cfKey(kCGImagePropertyExifFNumber)) as? NSNumber)?.doubleValue,
                    isoRaw = isoFirst,
                    exposureTimeRaw = expSeconds?.toString(),
                    dateTimeOriginalRaw = (exifDict?.get(cfKey(kCGImagePropertyExifDateTimeOriginal)) as? String)
                        ?: (tiff?.get(cfKey(kCGImagePropertyTIFFDateTime)) as? String),
                )
            }
        } finally {
            CFRelease(source)
        }

        if (width <= 0 || height <= 0) return null
        val ext = displayName.substringAfterLast('.', "").lowercase()
        val mime = when (ext) {
            "png" -> "image/png"
            "heic", "heif" -> "image/heic"
            "webp" -> "image/webp"
            else -> "image/jpeg"
        }

        return PhotoItem(
            id = NSUUID().UUIDString,
            localPath = path,
            fileName = displayName,
            mimeType = mime,
            sourceSizeBytes = bytes.size.toLong(),
            width = width,
            height = height,
            exif = exif,
        )
    }

    override suspend fun decodeSkiaImage(localPath: String, maxLongEdge: Int): Image? = withContext(Dispatchers.IO) {
        val nsData = NSData.dataWithContentsOfFile(localPath) ?: return@withContext null
        val cfData = CFBridgingRetain(nsData) as? CFDataRef ?: return@withContext null
        val source = CGImageSourceCreateWithData(cfData, null)
        CFRelease(cfData)
        if (source == null) return@withContext null

        val optionsMap: Map<Any?, Any?> = mapOf(
            cfKey(kCGImageSourceCreateThumbnailFromImageAlways) to true,
            cfKey(kCGImageSourceCreateThumbnailWithTransform) to true,
            cfKey(kCGImageSourceThumbnailMaxPixelSize) to maxLongEdge.coerceIn(64, 4096),
        )
        val cfOptions = CFBridgingRetain(optionsMap) as? CFDictionaryRef
        val cgImage = try {
            CGImageSourceCreateThumbnailAtIndex(source, 0u, cfOptions)
        } finally {
            if (cfOptions != null) CFRelease(cfOptions)
            CFRelease(source)
        } ?: return@withContext null

        try {
            val w = CGImageGetWidth(cgImage).toInt()
            val h = CGImageGetHeight(cgImage).toInt()
            if (w <= 0 || h <= 0) return@withContext null
            val bytesPerRow = w * 4
            val pixels = ByteArray(bytesPerRow * h)
            val colorSpace = CGColorSpaceCreateDeviceRGB() ?: return@withContext null
            val bitmapInfo = CGImageAlphaInfo.kCGImageAlphaPremultipliedLast.value or kCGBitmapByteOrder32Big
            val rendered = pixels.usePinned { pinned ->
                val ctx = CGBitmapContextCreate(
                    data = pinned.addressOf(0),
                    width = w.toULong(),
                    height = h.toULong(),
                    bitsPerComponent = 8u,
                    bytesPerRow = bytesPerRow.toULong(),
                    space = colorSpace,
                    bitmapInfo = bitmapInfo,
                )
                if (ctx != null) {
                    CGContextDrawImage(ctx, CGRectMake(0.0, 0.0, w.toDouble(), h.toDouble()), cgImage)
                    CGContextRelease(ctx)
                    true
                } else {
                    false
                }
            }
            CGColorSpaceRelease(colorSpace)
            if (!rendered) return@withContext null

            val info = ImageInfo(w, h, ColorType.RGBA_8888, ColorAlphaType.PREMUL)
            Image.makeRaster(info, pixels, bytesPerRow)
        } finally {
            CGImageRelease(cgImage)
        }
    }

    override suspend fun readSourceBytes(localPath: String): ByteArray? = withContext(Dispatchers.IO) {
        NSData.dataWithContentsOfFile(localPath)?.toByteArray()
    }

    override suspend fun saveToPhotos(fileName: String, mimeType: String, bytes: ByteArray): Boolean {
        val authorized = suspendCancellableCoroutine<Boolean> { cont ->
            PHPhotoLibrary.requestAuthorizationForAccessLevel(PHAccessLevelAddOnly) { status ->
                val ok = status == PHAuthorizationStatusAuthorized || status == PHAuthorizationStatusLimited
                if (cont.isActive) cont.resume(ok)
            }
        }
        if (!authorized) return false

        val data = bytes.toNSData()
        return suspendCancellableCoroutine { cont ->
            PHPhotoLibrary.sharedPhotoLibrary().performChanges(
                changeBlock = {
                    val request = PHAssetCreationRequest.creationRequestForAsset()
                    val options = PHAssetResourceCreationOptions().apply {
                        originalFilename = fileName
                    }
                    request.addResourceWithType(PHAssetResourceTypePhoto, data = data, options = options)
                },
                completionHandler = { success, _ ->
                    if (cont.isActive) cont.resume(success)
                },
            )
        }
    }

    override suspend fun shareFiles(files: List<ExportFilePayload>): Boolean {
        if (files.isEmpty()) return false
        val urls = withContext(Dispatchers.IO) {
            val dir = exportsDir()
            files.mapNotNull { payload ->
                val cleanName = payload.fileName.substringAfterLast('/').ifBlank { "pixframe.jpg" }
                val destPath = "$dir/$cleanName"
                if (payload.bytes.toNSData().writeToFile(destPath, atomically = true)) {
                    NSURL.fileURLWithPath(destPath)
                } else {
                    null
                }
            }
        }
        if (urls.isEmpty()) return false

        return suspendCancellableCoroutine { cont ->
            dispatch_async(dispatch_get_main_queue()) {
                val presenter = findTopViewController()
                if (presenter == null) {
                    if (cont.isActive) cont.resume(false)
                    return@dispatch_async
                }
                val sheet = UIActivityViewController(activityItems = urls, applicationActivities = null)
                sheet.popoverPresentationController?.let { pop ->
                    pop.sourceView = presenter.view
                    presenter.view.bounds.useContents {
                        pop.sourceRect = CGRectMake(size.width / 2.0, size.height / 2.0, 1.0, 1.0)
                    }
                }
                presenter.presentViewController(sheet, animated = true) {
                    if (cont.isActive) cont.resume(true)
                }
            }
        }
    }

    override fun cleanupTempFiles(paths: List<String>) {
        val fm = NSFileManager.defaultManager
        paths.forEach { path ->
            if (path.contains("pixframe-imports")) {
                fm.removeItemAtPath(path, null)
            }
        }
    }

    override fun currentTimeMillis(): Long = (NSDate().timeIntervalSince1970 * 1000.0).toLong()

    private fun cfKey(ref: platform.CoreFoundation.CFStringRef?): Any? =
        ref?.let { CFBridgingRelease(platform.CoreFoundation.CFRetain(it)) }
}

internal fun findTopViewController(): UIViewController? {
    val scenes = UIApplication.sharedApplication.connectedScenes
    val windowScene = scenes.filterIsInstance<UIWindowScene>().firstOrNull()
    val window = windowScene?.windows?.filterIsInstance<UIWindow>()?.firstOrNull { it.isKeyWindow() }
        ?: windowScene?.windows?.filterIsInstance<UIWindow>()?.firstOrNull()
    var top = window?.rootViewController
    while (top?.presentedViewController != null) {
        top = top.presentedViewController
    }
    return top
}
