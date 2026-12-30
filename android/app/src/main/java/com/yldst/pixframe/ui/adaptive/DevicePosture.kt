package com.yldst.pixframe.ui.adaptive

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import androidx.window.layout.WindowLayoutInfo

enum class LayoutMode {
    COMPACT_PORTRAIT,
    COMPACT_LANDSCAPE,
    EXPANDED_TWO_PANE,
    FOLD_BOOK,
    FOLD_TABLETOP,
}

data class DevicePosture(
    val mode: LayoutMode = LayoutMode.COMPACT_PORTRAIT,
    val hingeGapDp: Dp = 0.dp,
    val hingeRatio: Float = 0.5f,
    val isCoverNarrow: Boolean = false,
    val screenWidthDp: Int = 411,
    val screenHeightDp: Int = 915,
) {
    val isDualPaneSideBySide: Boolean
        get() = mode == LayoutMode.COMPACT_LANDSCAPE || mode == LayoutMode.EXPANDED_TWO_PANE || mode == LayoutMode.FOLD_BOOK

    val usesInlineInspector: Boolean
        get() = mode == LayoutMode.EXPANDED_TWO_PANE || mode == LayoutMode.FOLD_BOOK || mode == LayoutMode.FOLD_TABLETOP
}

@Composable
fun rememberDevicePosture(): DevicePosture {
    val context = LocalContext.current
    val activity = context.findActivity()
    val config = LocalConfiguration.current
    val density = LocalDensity.current

    val layoutInfo by produceState<WindowLayoutInfo?>(initialValue = null, key1 = activity) {
        if (activity != null) {
            WindowInfoTracker.getOrCreate(activity)
                .windowLayoutInfo(activity)
                .collect { value = it }
        }
    }

    val widthDp = config.screenWidthDp
    val heightDp = config.screenHeightDp
    val isLandscape = widthDp > heightDp
    val isCoverNarrow = widthDp < 370

    val foldingFeature = layoutInfo?.displayFeatures?.filterIsInstance<FoldingFeature>()?.firstOrNull()
    if (foldingFeature != null) {
        val isHalfOpened = foldingFeature.state == FoldingFeature.State.HALF_OPENED
        val isSeparating = foldingFeature.isSeparating
        if (isHalfOpened || isSeparating) {
            val bounds = foldingFeature.bounds
            val totalWidthPx = with(density) { widthDp.dp.toPx() }.coerceAtLeast(1f)
            val totalHeightPx = with(density) { heightDp.dp.toPx() }.coerceAtLeast(1f)
            return when (foldingFeature.orientation) {
                FoldingFeature.Orientation.VERTICAL -> {
                    val gapDp = with(density) { bounds.width().toDp() }.coerceAtLeast(12.dp)
                    val ratio = (bounds.left / totalWidthPx).coerceIn(0.35f, 0.65f)
                    DevicePosture(
                        mode = LayoutMode.FOLD_BOOK,
                        hingeGapDp = gapDp,
                        hingeRatio = ratio,
                        isCoverNarrow = false,
                        screenWidthDp = widthDp,
                        screenHeightDp = heightDp,
                    )
                }

                FoldingFeature.Orientation.HORIZONTAL -> {
                    val gapDp = with(density) { bounds.height().toDp() }.coerceAtLeast(12.dp)
                    val ratio = (bounds.top / totalHeightPx).coerceIn(0.35f, 0.65f)
                    DevicePosture(
                        mode = LayoutMode.FOLD_TABLETOP,
                        hingeGapDp = gapDp,
                        hingeRatio = ratio,
                        isCoverNarrow = false,
                        screenWidthDp = widthDp,
                        screenHeightDp = heightDp,
                    )
                }

                else -> fallbackPosture(widthDp, heightDp, isLandscape, isCoverNarrow)
            }
        }
    }

    return fallbackPosture(widthDp, heightDp, isLandscape, isCoverNarrow)
}

private fun fallbackPosture(
    widthDp: Int,
    heightDp: Int,
    isLandscape: Boolean,
    isCoverNarrow: Boolean,
): DevicePosture {
    val mode = when {
        widthDp >= 600 && heightDp >= 520 -> LayoutMode.EXPANDED_TWO_PANE
        isLandscape -> LayoutMode.COMPACT_LANDSCAPE
        else -> LayoutMode.COMPACT_PORTRAIT
    }
    return DevicePosture(
        mode = mode,
        hingeGapDp = 0.dp,
        hingeRatio = 0.56f,
        isCoverNarrow = isCoverNarrow,
        screenWidthDp = widthDp,
        screenHeightDp = heightDp,
    )
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
