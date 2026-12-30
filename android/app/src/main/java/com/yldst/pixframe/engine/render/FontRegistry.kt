package com.yldst.pixframe.engine.render

import android.content.res.AssetManager
import android.graphics.Typeface
import java.util.concurrent.ConcurrentHashMap

class FontRegistry(private val assets: AssetManager) {
    private val cache = ConcurrentHashMap<String, Typeface>()

    fun get(family: String, weight: Int = 400, italic: Boolean = false): Typeface {
        val clampedWeight = ((weight + 50) / 100 * 100).coerceIn(100, 900)
        val normalized = family.trim().lowercase()
        val key = "$normalized:$clampedWeight:$italic"
        return cache.getOrPut(key) {
            when (normalized) {
                "barlow" -> loadBarlow(clampedWeight, italic)
                "digital-7" -> loadSingleAsset("fonts/digital-7.ttf", clampedWeight, italic)
                "poxel" -> loadSingleAsset("fonts/poxel.ttf", clampedWeight, italic)
                "din-alternate-bold" -> loadSingleAsset("fonts/din-alternate-bold.ttf", clampedWeight, italic)
                "pretendard" -> loadVariableAsset("fonts/pretendard.ttf", clampedWeight, italic)
                else -> Typeface.create(Typeface.SANS_SERIF, clampedWeight, italic)
            }
        }
    }

    private fun loadBarlow(weight: Int, italic: Boolean): Typeface {
        val style = if (italic) "italic" else "normal"
        val path = "fonts/barlow/barlow_${weight}_$style.ttf"
        return runCatching { Typeface.createFromAsset(assets, path) }
            .getOrElse { Typeface.create(Typeface.SANS_SERIF, weight, italic) }
    }

    private fun loadSingleAsset(path: String, weight: Int, italic: Boolean): Typeface {
        val base = runCatching { Typeface.createFromAsset(assets, path) }.getOrNull()
            ?: return Typeface.create(Typeface.SANS_SERIF, weight, italic)
        return Typeface.create(base, weight, italic)
    }

    private fun loadVariableAsset(path: String, weight: Int, italic: Boolean): Typeface {
        val variable = runCatching {
            Typeface.Builder(assets, path)
                .setFontVariationSettings("'wght' $weight")
                .setItalic(italic)
                .setWeight(weight)
                .build()
        }.getOrNull()
        if (variable != null) return variable
        return loadSingleAsset(path, weight, italic)
    }
}
