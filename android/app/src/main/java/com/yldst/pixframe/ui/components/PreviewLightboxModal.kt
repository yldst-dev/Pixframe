package com.yldst.pixframe.ui.components

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import com.yldst.pixframe.R
import com.yldst.pixframe.domain.PhotoItem
import com.yldst.pixframe.ui.haptics.LocalPixHaptics
import java.util.Locale

data class LightboxPage(
    val id: String,
    val title: String,
    val subtitle: String,
    val bitmap: Bitmap?,
    val fallbackUri: String? = null,
)

@Composable
fun PreviewLightboxModal(
    bitmap: Bitmap,
    title: String,
    subtitle: String,
    onDismiss: () -> Unit,
    onSave: (() -> Unit)? = null,
    onShare: (() -> Unit)? = null,
) {
    PreviewLightboxPagerModal(
        pages = listOf(LightboxPage(id = "single", title = title, subtitle = subtitle, bitmap = bitmap)),
        initialPage = 0,
        onPageChanged = {},
        onDismiss = onDismiss,
        onSave = onSave,
        onShare = onShare,
    )
}

@Composable
fun PhotoLightboxModal(
    photos: List<PhotoItem>,
    selectedIndex: Int,
    previewBitmaps: Map<String, Bitmap>,
    activePreviewBitmap: Bitmap?,
    onSelectPhoto: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit,
) {
    if (photos.isEmpty()) return
    val pages = photos.mapIndexed { idx, photo ->
        val bmp = previewBitmaps[photo.id]?.takeIf { !it.isRecycled }
            ?: if (idx == selectedIndex) activePreviewBitmap?.takeIf { !it.isRecycled } else null
        LightboxPage(
            id = photo.id,
            title = photo.fileName,
            subtitle = "${photo.width} × ${photo.height}",
            bitmap = bmp,
            fallbackUri = photo.uriString,
        )
    }
    PreviewLightboxPagerModal(
        pages = pages,
        initialPage = selectedIndex.coerceIn(0, pages.lastIndex),
        onPageChanged = { idx -> photos.getOrNull(idx)?.let { onSelectPhoto(it.id) } },
        onDismiss = onDismiss,
        onSave = onSave,
        onShare = onShare,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PreviewLightboxPagerModal(
    pages: List<LightboxPage>,
    initialPage: Int,
    onPageChanged: (Int) -> Unit,
    onDismiss: () -> Unit,
    onSave: (() -> Unit)?,
    onShare: (() -> Unit)?,
) {
    if (pages.isEmpty()) return
    val haptics = LocalPixHaptics.current
    val pagerState = rememberPagerState(initialPage = initialPage.coerceIn(0, pages.lastIndex)) { pages.size }

    var zoom by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var darkMat by remember { mutableStateOf(true) }
    var chromeVisible by remember { mutableStateOf(true) }

    LaunchedEffect(pagerState.settledPage) {
        val page = pagerState.settledPage
        if (zoom != 1f || offset != Offset.Zero) {
            zoom = 1f
            offset = Offset.Zero
        }
        if (page != initialPage) {
            haptics.tick()
        }
        onPageChanged(page)
    }

    val transformState = rememberTransformableState { zoomChange, panChange, _ ->
        val next = (zoom * zoomChange).coerceIn(1f, 5f)
        if ((next == 1f && zoom > 1f) || (next == 5f && zoom < 5f)) {
            haptics.boundary()
        }
        zoom = next
        offset = if (next > 1f) offset + panChange else Offset.Zero
    }

    val currentPage = pages[pagerState.currentPage.coerceIn(0, pages.lastIndex)]

    Dialog(
        onDismissRequest = {
            haptics.collapse()
            onDismiss()
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
        ),
    ) {
        BackHandler {
            haptics.collapse()
            onDismiss()
        }

        val backdropColor = if (darkMat) Color(0xFF0E1014) else Color(0xFFECEEF3)
        val pillBg = if (darkMat) Color(0xFF1E222B) else Color(0xFFFFFFFF)
        val pillFg = if (darkMat) Color(0xFFF2F4F8) else Color(0xFF16191F)
        val pillBorder = if (darkMat) Color(0xFF343946) else Color(0xFFD5D9E2)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(backdropColor),
        ) {
            HorizontalPager(
                state = pagerState,
                pageSpacing = 16.dp,
                userScrollEnabled = pages.size > 1 && zoom <= 1.05f,
                key = { pages[it].id },
                modifier = Modifier.fillMaxSize(),
            ) { pageIndex ->
                val page = pages[pageIndex]
                val isCurrent = pageIndex == pagerState.currentPage
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .let { mod ->
                            if (isCurrent) {
                                mod.transformable(state = transformState, canPan = { zoom > 1.05f })
                            } else {
                                mod
                            }
                        }
                        .pointerInput(page.id) {
                            detectTapGestures(
                                onTap = {
                                    haptics.tick()
                                    chromeVisible = !chromeVisible
                                },
                                onDoubleTap = {
                                    haptics.click()
                                    if (zoom > 1.15f) {
                                        zoom = 1f
                                        offset = Offset.Zero
                                    } else {
                                        zoom = 2.6f
                                    }
                                },
                            )
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    val bmp = page.bitmap?.takeIf { !it.isRecycled }
                    if (bmp != null) {
                        val imageBitmap = remember(bmp) { bmp.asImageBitmap() }
                        Image(
                            bitmap = imageBitmap,
                            contentDescription = page.title,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp, vertical = 24.dp)
                                .graphicsLayer {
                                    if (isCurrent) {
                                        scaleX = zoom
                                        scaleY = zoom
                                        translationX = offset.x
                                        translationY = offset.y
                                    }
                                },
                        )
                    } else if (page.fallbackUri != null) {
                        AsyncImage(
                            model = page.fallbackUri,
                            contentDescription = page.title,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp, vertical = 24.dp),
                        )
                        ContainedLoadingIndicator()
                    } else {
                        ContainedLoadingIndicator()
                    }
                }
            }

            AnimatedVisibility(
                visible = chromeVisible,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = pillBg,
                        shadowElevation = 0.dp,
                        tonalElevation = 0.dp,
                        border = BorderStroke(1.dp, pillBorder),
                        modifier = Modifier.weight(1f, fill = false),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (pages.size > 1) {
                                Text(
                                    text = "${pagerState.currentPage + 1}/${pages.size}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (darkMat) Color(0xFFADC6FF) else MaterialTheme.colorScheme.primary,
                                )
                            }
                            Text(
                                text = currentPage.title,
                                style = MaterialTheme.typography.labelLarge,
                                color = pillFg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (currentPage.subtitle.isNotBlank()) {
                                Text(
                                    text = currentPage.subtitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = pillFg.copy(alpha = 0.65f),
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    Spacer(Modifier.width(10.dp))

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = pillBg,
                        shadowElevation = 0.dp,
                        tonalElevation = 0.dp,
                        border = BorderStroke(1.dp, pillBorder),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    haptics.click()
                                    darkMat = !darkMat
                                },
                                modifier = Modifier.size(40.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Contrast,
                                    contentDescription = stringResource(R.string.action_toggle_backdrop),
                                    tint = pillFg,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            if (onSave != null) {
                                IconButton(
                                    onClick = {
                                        haptics.click()
                                        onSave()
                                    },
                                    modifier = Modifier.size(40.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Download,
                                        contentDescription = stringResource(R.string.action_save),
                                        tint = pillFg,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                            if (onShare != null) {
                                IconButton(
                                    onClick = {
                                        haptics.click()
                                        onShare()
                                    },
                                    modifier = Modifier.size(40.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Share,
                                        contentDescription = stringResource(R.string.action_share_current),
                                        tint = pillFg,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    haptics.collapse()
                                    onDismiss()
                                },
                                modifier = Modifier.size(40.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.action_close),
                                    tint = pillFg,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = chromeVisible && zoom > 1.05f,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 18.dp),
            ) {
                Surface(
                    onClick = {
                        haptics.click()
                        zoom = 1f
                        offset = Offset.Zero
                    },
                    shape = RoundedCornerShape(50),
                    color = pillBg,
                    shadowElevation = 0.dp,
                    tonalElevation = 0.dp,
                    border = BorderStroke(1.dp, pillBorder),
                ) {
                    Text(
                        text = "${String.format(Locale.US, "%.1f", zoom)}×",
                        style = MaterialTheme.typography.labelLarge,
                        color = pillFg,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }
}
