package com.yldst.pixframe.engine.render

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import java.util.Locale

data class MakerLogoSpec(
    val key: String,
    val file: String,
    val pattern: Regex,
)

class MakerLogoRegistry(private val assets: AssetManager) {
    private val cache = LruCache<String, Bitmap>(24)

    fun loadLogo(maker: String?, model: String?, darkMode: Boolean): Bitmap? {
        val spec = findMakerLogo(maker, model) ?: return null
        val mode = if (darkMode) "dark" else "light"
        val cacheKey = "${spec.key}_$mode"
        cache.get(cacheKey)?.takeIf { !it.isRecycled }?.let { return it }
        val bitmap = runCatching {
            assets.open("maker/$mode/${spec.file}.png").use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        }.getOrNull() ?: return null
        cache.put(cacheKey, bitmap)
        return bitmap
    }

    companion object {
        val LOGOS_ASCENDING_PRIORITY = listOf(
            MakerLogoSpec("APPLE", "apple", Regex("^APPLE")),
            MakerLogoSpec("CANON", "canon", Regex("^CANON")),
            MakerLogoSpec("CONTAX", "contax", Regex("^CONTAX")),
            MakerLogoSpec("DJI", "dji", Regex("^DJI")),
            MakerLogoSpec("EPSON", "epson", Regex("^EPSON")),
            MakerLogoSpec("FUJI", "fujifilm", Regex("^FUJI")),
            MakerLogoSpec("GOLDSTAR", "goldstar", Regex("^GOLDSTAR")),
            MakerLogoSpec("HASSELBLAD", "hasselblad", Regex("^HASSELBLAD")),
            MakerLogoSpec("LEICA", "leica", Regex("^LEICA")),
            MakerLogoSpec("LG", "lg", Regex("^LG")),
            MakerLogoSpec("MAMIYA", "mamiya", Regex("^MAMIYA")),
            MakerLogoSpec("NIKON", "nikon", Regex("^NIKON")),
            MakerLogoSpec("OLYMPUS", "olympus", Regex("^OLYMPUS")),
            MakerLogoSpec("OM", "om", Regex("^OM$")),
            MakerLogoSpec("PANASONIC", "lumix", Regex("^PANASONIC")),
            MakerLogoSpec("PHASEONE", "phaseone", Regex("^PHASE")),
            MakerLogoSpec("RICOH", "ricoh", Regex("^RICOH")),
            MakerLogoSpec("PENTAX", "pentax", Regex("^PENTAX")),
            MakerLogoSpec("SIGMA", "sigma", Regex("^SIGMA")),
            MakerLogoSpec("SONY", "sony", Regex("^SONY")),
            MakerLogoSpec("SAMSUNG", "samsung", Regex("^SAMSUNG")),
        )

        fun findMakerLogo(maker: String?, model: String?): MakerLogoSpec? {
            val words = "${maker.orEmpty()} ${model.orEmpty()}"
                .uppercase(Locale.US)
                .split(Regex("[^A-Z0-9]+"))
                .filter { it.isNotEmpty() }
            return LOGOS_ASCENDING_PRIORITY.lastOrNull { spec ->
                words.any { spec.pattern.containsMatchIn(it) }
            }
        }
    }
}
