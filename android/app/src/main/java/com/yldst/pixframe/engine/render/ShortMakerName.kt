package com.yldst.pixframe.engine.render

import java.util.Locale

object ShortMakerName {
    private val MAP = linkedMapOf(
        "RICOH IMAGING COMPANY, LTD." to "RICOH",
        "RICOH IMAGING COMPANY" to "RICOH",
        "RICOH" to "RICOH",
        "SONY CORPORATION" to "SONY",
        "SONY" to "SONY",
        "CANON INC." to "CANON",
        "CANON" to "CANON",
        "NIKON CORPORATION" to "NIKON",
        "NIKON" to "NIKON",
        "FUJIFILM CORPORATION" to "FUJIFILM",
        "FUJIFILM" to "FUJIFILM",
        "FUJI" to "FUJIFILM",
        "OLYMPUS CORPORATION" to "OLYMPUS",
        "OLYMPUS IMAGING CORP." to "OLYMPUS",
        "OLYMPUS" to "OLYMPUS",
        "OM DIGITAL SOLUTIONS" to "OM SYSTEM",
        "OM SYSTEM" to "OM SYSTEM",
        "PANASONIC CORPORATION" to "PANASONIC",
        "PANASONIC" to "PANASONIC",
        "LUMIX" to "LUMIX",
        "SAMSUNG ELECTRONICS" to "SAMSUNG",
        "SAMSUNG TECHWIN" to "SAMSUNG",
        "SAMSUNG" to "SAMSUNG",
        "PENTAX CORPORATION" to "PENTAX",
        "PENTAX" to "PENTAX",
        "SIGMA CORPORATION" to "SIGMA",
        "SIGMA" to "SIGMA",
        "LEICA CAMERA AG" to "LEICA",
        "LEICA" to "LEICA",
        "HASSELBLAD" to "HASSELBLAD",
        "PHASE ONE A/S" to "PHASE ONE",
        "PHASE ONE" to "PHASE ONE",
        "DJI" to "DJI",
        "APPLE" to "APPLE",
        "LG ELECTRONICS" to "LG",
        "LG" to "LG",
        "SEIKO EPSON CORP." to "EPSON",
        "EPSON" to "EPSON",
        "MAMIYA-OP CO.,LTD." to "MAMIYA",
        "MAMIYA" to "MAMIYA",
        "CONTAX" to "CONTAX",
        "GOLDSTAR" to "GOLDSTAR",
    )

    fun shorten(make: String): String {
        if (make.isBlank()) return ""
        val upper = make.uppercase(Locale.US).trim()
        MAP[upper]?.let { return it }
        for ((key, shortName) in MAP) {
            if (upper.contains(key) || key.contains(upper)) return shortName
        }
        return make.trim().split(Regex("""[\s,]+""")).firstOrNull()?.uppercase(Locale.US).orEmpty()
    }
}
