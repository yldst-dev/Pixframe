package com.yldst.pixframe.engine.render

import com.yldst.pixframe.data.AssetLoader
import org.jetbrains.skia.Image

data class MakerLogoSpec(
    val key: String,
    val file: String,
    val pattern: Regex,
)

class MakerLogoRegistry(private val assets: AssetLoader) {
    private val cache = LinkedHashMap<String, Image>()

    fun loadLogo(maker: String?, model: String?, darkMode: Boolean): Image? {
        val spec = findMakerLogo(maker, model) ?: return null
        val mode = if (darkMode) "dark" else "light"
        val cacheKey = "${spec.key}_$mode"
        cache[cacheKey]?.takeIf { !it.isClosed }?.let { return it }
        val bytes = assets.loadBytes("maker/$mode/${spec.file}.png") ?: return null
        val image = runCatching { Image.makeFromEncoded(bytes) }.getOrNull() ?: return null
        if (cache.size >= 24) {
            val oldest = cache.keys.firstOrNull()
            if (oldest != null) cache.remove(oldest)
        }
        cache[cacheKey] = image
        return image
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
                .uppercase()
                .split(Regex("[^A-Z0-9]+"))
                .filter { it.isNotEmpty() }
            return LOGOS_ASCENDING_PRIORITY.lastOrNull { spec ->
                words.any { spec.pattern.containsMatchIn(it) }
            }
        }
    }
}
