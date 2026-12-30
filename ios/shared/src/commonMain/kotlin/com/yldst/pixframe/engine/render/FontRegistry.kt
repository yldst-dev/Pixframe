package com.yldst.pixframe.engine.render

import com.yldst.pixframe.data.AssetLoader
import org.jetbrains.skia.Data
import org.jetbrains.skia.FontMgr
import org.jetbrains.skia.FontStyle
import org.jetbrains.skia.FontVariation
import org.jetbrains.skia.Typeface

class FontRegistry(private val assets: AssetLoader) {
    private val cache = HashMap<String, Typeface>()
    private val baseAssets = HashMap<String, Typeface?>()

    fun get(family: String, weight: Int = 400, italic: Boolean = false): Typeface {
        val clampedWeight = ((weight + 50) / 100 * 100).coerceIn(100, 900)
        val normalized = family.trim().lowercase()
        val key = "$normalized:$clampedWeight:$italic"
        cache[key]?.let { return it }

        val loaded = when (normalized) {
            "barlow" -> loadBarlow(clampedWeight, italic)
            "digital-7" -> loadSingleAsset("fonts/digital-7.ttf", clampedWeight, italic)
            "poxel" -> loadSingleAsset("fonts/poxel.ttf", clampedWeight, italic)
            "din-alternate-bold" -> loadSingleAsset("fonts/din-alternate-bold.ttf", clampedWeight, italic)
            "pretendard" -> loadVariableAsset("fonts/pretendard.ttf", clampedWeight, italic)
            else -> systemTypeface(clampedWeight, italic)
        }
        cache[key] = loaded
        return loaded
    }

    private fun loadBarlow(weight: Int, italic: Boolean): Typeface {
        val style = if (italic) "italic" else "normal"
        val path = "fonts/barlow/barlow_${weight}_$style.ttf"
        return loadRawTypeface(path) ?: systemTypeface(weight, italic)
    }

    private fun loadSingleAsset(path: String, weight: Int, italic: Boolean): Typeface =
        loadRawTypeface(path) ?: systemTypeface(weight, italic)

    private fun loadVariableAsset(path: String, weight: Int, italic: Boolean): Typeface {
        val base = loadRawTypeface(path) ?: return systemTypeface(weight, italic)
        return runCatching {
            base.makeClone(FontVariation("wght", weight.toFloat()))
        }.getOrElse { base }
    }

    private fun loadRawTypeface(path: String): Typeface? {
        if (baseAssets.containsKey(path)) return baseAssets[path]
        val bytes = assets.loadBytes(path)
        val tf = bytes?.let { raw ->
            runCatching { FontMgr.default.makeFromData(Data.makeFromBytes(raw)) }.getOrNull()
        }
        baseAssets[path] = tf
        return tf
    }

    private fun systemTypeface(weight: Int, italic: Boolean): Typeface {
        val style = when {
            weight >= 600 && italic -> FontStyle.BOLD_ITALIC
            weight >= 600 -> FontStyle.BOLD
            italic -> FontStyle.ITALIC
            else -> FontStyle.NORMAL
        }
        return FontMgr.default.matchFamilyStyle(null, style)
            ?: FontMgr.default.matchFamilyStyle("Helvetica Neue", style)
            ?: Typeface.makeEmpty()
    }
}
