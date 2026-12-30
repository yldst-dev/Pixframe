package com.yldst.pixframe.ui.haptics

import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.runtime.staticCompositionLocalOf

class PixHaptics(context: Context) {
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    @Volatile
    var enabled: Boolean = true

    private var lastTickMs: Long = 0L

    private val supported: Set<Int> by lazy {
        val v = vibrator
        if (v == null || !v.hasVibrator() || Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            emptySet()
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val flags = v.arePrimitivesSupported(
                VibrationEffect.Composition.PRIMITIVE_CLICK,
                VibrationEffect.Composition.PRIMITIVE_TICK,
                VibrationEffect.Composition.PRIMITIVE_QUICK_RISE,
                VibrationEffect.Composition.PRIMITIVE_QUICK_FALL,
                VibrationEffect.Composition.PRIMITIVE_LOW_TICK,
                VibrationEffect.Composition.PRIMITIVE_THUD,
            )
            val ids = intArrayOf(
                VibrationEffect.Composition.PRIMITIVE_CLICK,
                VibrationEffect.Composition.PRIMITIVE_TICK,
                VibrationEffect.Composition.PRIMITIVE_QUICK_RISE,
                VibrationEffect.Composition.PRIMITIVE_QUICK_FALL,
                VibrationEffect.Composition.PRIMITIVE_LOW_TICK,
                VibrationEffect.Composition.PRIMITIVE_THUD,
            )
            buildSet { ids.forEachIndexed { idx, prim -> if (flags.getOrNull(idx) == true) add(prim) } }
        } else {
            val flags = v.arePrimitivesSupported(
                VibrationEffect.Composition.PRIMITIVE_CLICK,
                VibrationEffect.Composition.PRIMITIVE_TICK,
                VibrationEffect.Composition.PRIMITIVE_QUICK_RISE,
                VibrationEffect.Composition.PRIMITIVE_QUICK_FALL,
            )
            val ids = intArrayOf(
                VibrationEffect.Composition.PRIMITIVE_CLICK,
                VibrationEffect.Composition.PRIMITIVE_TICK,
                VibrationEffect.Composition.PRIMITIVE_QUICK_RISE,
                VibrationEffect.Composition.PRIMITIVE_QUICK_FALL,
            )
            buildSet { ids.forEachIndexed { idx, prim -> if (flags.getOrNull(idx) == true) add(prim) } }
        }
    }

    fun tick() {
        if (!canVibrate()) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastTickMs < 22L) return
        lastTickMs = now

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && VibrationEffect.Composition.PRIMITIVE_LOW_TICK in supported) {
            playComposition { addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.45f) }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && VibrationEffect.Composition.PRIMITIVE_TICK in supported) {
            playComposition { addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.32f) }
        } else {
            playPredefined(VibrationEffect.EFFECT_TICK)
        }
    }

    fun click() {
        if (!canVibrate()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && VibrationEffect.Composition.PRIMITIVE_CLICK in supported) {
            playComposition { addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.72f) }
        } else {
            playPredefined(VibrationEffect.EFFECT_CLICK)
        }
    }

    fun expand() {
        if (!canVibrate()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            VibrationEffect.Composition.PRIMITIVE_QUICK_RISE in supported &&
            VibrationEffect.Composition.PRIMITIVE_TICK in supported
        ) {
            playComposition {
                addPrimitive(VibrationEffect.Composition.PRIMITIVE_QUICK_RISE, 0.45f)
                addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.35f, 18)
            }
        } else {
            playPredefined(VibrationEffect.EFFECT_CLICK)
        }
    }

    fun collapse() {
        if (!canVibrate()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && VibrationEffect.Composition.PRIMITIVE_QUICK_FALL in supported) {
            playComposition { addPrimitive(VibrationEffect.Composition.PRIMITIVE_QUICK_FALL, 0.42f) }
        } else {
            playPredefined(VibrationEffect.EFFECT_TICK)
        }
    }

    fun confirm() {
        if (!canVibrate()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            VibrationEffect.Composition.PRIMITIVE_CLICK in supported &&
            VibrationEffect.Composition.PRIMITIVE_QUICK_RISE in supported &&
            VibrationEffect.Composition.PRIMITIVE_TICK in supported
        ) {
            playComposition {
                addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.65f)
                addPrimitive(VibrationEffect.Composition.PRIMITIVE_QUICK_RISE, 0.55f, 45)
                addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.85f, 35)
            }
        } else {
            playPredefined(VibrationEffect.EFFECT_DOUBLE_CLICK)
        }
    }

    fun delete() {
        if (!canVibrate()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && VibrationEffect.Composition.PRIMITIVE_THUD in supported) {
            playComposition { addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 0.78f) }
        } else {
            playPredefined(VibrationEffect.EFFECT_HEAVY_CLICK)
        }
    }

    fun error() {
        if (!canVibrate()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && VibrationEffect.Composition.PRIMITIVE_THUD in supported) {
            playComposition {
                addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 0.6f)
                addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 0.88f, 75)
            }
        } else {
            playPredefined(VibrationEffect.EFFECT_DOUBLE_CLICK)
        }
    }

    fun boundary() {
        if (!canVibrate()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && VibrationEffect.Composition.PRIMITIVE_LOW_TICK in supported) {
            playComposition { addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.65f) }
        } else {
            playPredefined(VibrationEffect.EFFECT_TICK)
        }
    }

    private fun canVibrate(): Boolean = enabled && vibrator?.hasVibrator() == true

    private fun playComposition(block: VibrationEffect.Composition.() -> Unit) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
        val effect = VibrationEffect.startComposition().apply(block).compose()
        runCatching { vibrator?.vibrate(effect) }
    }

    private fun playPredefined(effectId: Int) {
        runCatching { vibrator?.vibrate(VibrationEffect.createPredefined(effectId)) }
    }
}

val LocalPixHaptics = staticCompositionLocalOf<PixHaptics> {
    error("PixHaptics not provided")
}
