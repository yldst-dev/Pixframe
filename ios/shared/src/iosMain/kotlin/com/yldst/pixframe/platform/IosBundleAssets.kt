package com.yldst.pixframe.platform

import com.yldst.pixframe.data.AssetLoader
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.Foundation.NSBundle
import platform.Foundation.NSData
import platform.Foundation.create
import platform.Foundation.dataWithContentsOfFile
import platform.posix.memcpy

@OptIn(ExperimentalForeignApi::class)
class IosBundleAssets : AssetLoader {
    override fun loadBytes(relativePath: String): ByteArray? {
        val root = NSBundle.mainBundle.resourcePath ?: return null
        val normalized = relativePath.trimStart('/')
        val fullPath = "$root/$normalized"
        val data = NSData.dataWithContentsOfFile(fullPath) ?: return null
        return data.toByteArray()
    }
}

@OptIn(ExperimentalForeignApi::class)
internal fun NSData.toByteArray(): ByteArray {
    val size = length.toInt()
    if (size <= 0) return ByteArray(0)
    val result = ByteArray(size)
    result.usePinned { pinned ->
        memcpy(pinned.addressOf(0), bytes, length)
    }
    return result
}

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
internal fun ByteArray.toNSData(): NSData {
    if (isEmpty()) return NSData()
    return usePinned { pinned ->
        platform.Foundation.NSData.create(bytes = pinned.addressOf(0), length = size.toULong())
    }
}
