package com.yldst.pixframe.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.SplitButtonLayout
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.yldst.pixframe.R
import com.yldst.pixframe.domain.CollageSettings
import com.yldst.pixframe.domain.PhotoItem
import com.yldst.pixframe.ui.adaptive.LayoutMode
import com.yldst.pixframe.ui.adaptive.rememberDevicePosture
import com.yldst.pixframe.ui.components.ExpressiveColorRow
import com.yldst.pixframe.ui.components.ExpressiveNumberStepper
import com.yldst.pixframe.ui.components.ExpressiveSliderRow
import com.yldst.pixframe.ui.components.PreviewLightboxModal
import com.yldst.pixframe.ui.components.SectionCard
import com.yldst.pixframe.ui.components.ShadowlessSnackbarHost
import com.yldst.pixframe.ui.components.zeroButtonElevation
import com.yldst.pixframe.ui.haptics.LocalPixHaptics
import kotlin.math.roundToInt

private val COLLAGE_RATIOS = listOf("1:1", "4:5", "9:16", "5:4", "16:9", "3:2")

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CollageScreen(
    photos: List<PhotoItem>,
    settings: CollageSettings,
    previewBitmap: Bitmap?,
    isRendering: Boolean,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onAddPhotos: () -> Unit,
    onRemovePhoto: (String) -> Unit,
    onUpdateSettings: ((CollageSettings) -> CollageSettings) -> Unit,
    onSaveGallery: () -> Unit,
    onShare: () -> Unit,
) {
    val haptics = LocalPixHaptics.current
    val posture = rememberDevicePosture()
    var showLightbox by remember { mutableStateOf(false) }

    Scaffold(
        snackbarHost = { ShadowlessSnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.surface,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .displayCutoutPadding()
                .padding(bottom = innerPadding.calculateBottomPadding()),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            haptics.collapse()
                            onBack()
                        },
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                    Text(
                        text = stringResource(R.string.action_collage),
                        style = MaterialTheme.typography.titleLarge,
                    )
                }

                SplitButtonLayout(
                    leadingButton = {
                        SplitButtonDefaults.LeadingButton(
                            onClick = {
                                haptics.click()
                                onSaveGallery()
                            },
                            enabled = photos.isNotEmpty(),
                            elevation = zeroButtonElevation(),
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(SplitButtonDefaults.LeadingIconSize))
                            Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                            Text(stringResource(R.string.action_save))
                        }
                    },
                    trailingButton = {
                        SplitButtonDefaults.TrailingButton(
                            onClick = {
                                haptics.click()
                                onShare()
                            },
                            enabled = photos.isNotEmpty(),
                            elevation = zeroButtonElevation(),
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = stringResource(R.string.action_share_current), modifier = Modifier.size(SplitButtonDefaults.TrailingIconSize))
                        }
                    },
                )
            }

            if (posture.isDualPaneSideBySide) {
                val leftWeight = if (posture.mode == LayoutMode.FOLD_BOOK) posture.hingeRatio.coerceIn(0.45f, 0.6f) else 0.52f
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .weight(leftWeight)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CollagePreviewStage(
                            previewBitmap = previewBitmap,
                            isRendering = isRendering,
                            onAddPhotos = onAddPhotos,
                            onTapExpand = {
                                if (previewBitmap != null && !previewBitmap.isRecycled) {
                                    haptics.expand()
                                    showLightbox = true
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                        )
                        CollagePhotoStrip(
                            photos = photos,
                            onAddPhotos = onAddPhotos,
                            onRemovePhoto = onRemovePhoto,
                            horizontalPad = 2.dp,
                        )
                    }
                    Spacer(Modifier.width(posture.hingeGapDp.coerceAtLeast(12.dp)))
                    CollageControlsPane(
                        settings = settings,
                        onUpdateSettings = onUpdateSettings,
                        modifier = Modifier
                            .weight(1f - leftWeight)
                            .fillMaxHeight(),
                    )
                }
            } else {
                val previewWeight = if (posture.mode == LayoutMode.FOLD_TABLETOP) posture.hingeRatio.coerceIn(0.4f, 0.55f) else 0.46f
                CollagePreviewStage(
                    previewBitmap = previewBitmap,
                    isRendering = isRendering,
                    onAddPhotos = onAddPhotos,
                    onTapExpand = {
                        if (previewBitmap != null && !previewBitmap.isRecycled) {
                            haptics.expand()
                            showLightbox = true
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(previewWeight)
                        .padding(horizontal = 12.dp),
                )

                if (posture.mode == LayoutMode.FOLD_TABLETOP && posture.hingeGapDp > 0.dp) {
                    Spacer(Modifier.height(posture.hingeGapDp))
                }

                CollagePhotoStrip(
                    photos = photos,
                    onAddPhotos = onAddPhotos,
                    onRemovePhoto = onRemovePhoto,
                    horizontalPad = 16.dp,
                )

                CollageControlsPane(
                    settings = settings,
                    onUpdateSettings = onUpdateSettings,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f - previewWeight)
                        .padding(horizontal = 16.dp)
                        .navigationBarsPadding(),
                )
            }
        }
    }

    if (showLightbox && previewBitmap != null && !previewBitmap.isRecycled) {
        PreviewLightboxModal(
            bitmap = previewBitmap,
            title = stringResource(R.string.action_collage),
            subtitle = "${settings.rows}×${settings.columns} · ${settings.ratio}",
            onDismiss = { showLightbox = false },
            onSave = onSaveGallery,
            onShare = onShare,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CollagePreviewStage(
    previewBitmap: Bitmap?,
    isRendering: Boolean,
    onAddPhotos: () -> Unit,
    onTapExpand: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalPixHaptics.current
    val stageColor = if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) {
        MaterialTheme.colorScheme.surfaceContainerLowest
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(28.dp),
        color = stageColor,
        shadowElevation = 0.dp,
        tonalElevation = 0.dp,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(28.dp))
                .pointerInput(previewBitmap) {
                    detectTapGestures(onTap = { onTapExpand() })
                },
            contentAlignment = Alignment.Center,
        ) {
            if (previewBitmap != null && !previewBitmap.isRecycled) {
                val img = remember(previewBitmap) { previewBitmap.asImageBitmap() }
                Image(
                    bitmap = img,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp),
                )
            } else if (!isRendering) {
                FilledTonalButton(
                    elevation = zeroButtonElevation(),
                    onClick = {
                        haptics.click()
                        onAddPhotos()
                    },
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.action_add_photos))
                }
            }
            if (isRendering) {
                ContainedLoadingIndicator()
            }
        }
    }
}

@Composable
private fun CollagePhotoStrip(
    photos: List<PhotoItem>,
    onAddPhotos: () -> Unit,
    onRemovePhoto: (String) -> Unit,
    horizontalPad: androidx.compose.ui.unit.Dp,
) {
    val haptics = LocalPixHaptics.current
    LazyRow(
        contentPadding = PaddingValues(horizontal = horizontalPad, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        item(key = "add_collage_photo") {
            FilledTonalIconButton(
                onClick = {
                    haptics.click()
                    onAddPhotos()
                },
                modifier = Modifier.size(50.dp),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.action_add_photos))
            }
        }
        items(photos, key = { it.id }) { photo ->
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(14.dp)),
            ) {
                AsyncImage(
                    model = photo.uriString,
                    contentDescription = photo.fileName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(2.dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f))
                        .clickable {
                            haptics.delete()
                            onRemovePhoto(photo.id)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(12.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CollageControlsPane(
    settings: CollageSettings,
    onUpdateSettings: ((CollageSettings) -> CollageSettings) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalPixHaptics.current
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SectionCard(title = stringResource(R.string.collage_grid)) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                COLLAGE_RATIOS.forEach { r ->
                    FilterChip(
                        selected = settings.ratio == r,
                        elevation = FilterChipDefaults.filterChipElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                        onClick = {
                            haptics.click()
                            onUpdateSettings { it.copy(ratio = r) }
                        },
                        label = { Text(r) },
                    )
                }
            }
            ExpressiveNumberStepper(
                label = stringResource(R.string.collage_rows),
                value = settings.rows,
                min = 1,
                max = 6,
                step = 1,
                onValueChange = { v -> onUpdateSettings { it.copy(rows = v) } },
            )
            ExpressiveNumberStepper(
                label = stringResource(R.string.collage_columns),
                value = settings.columns,
                min = 1,
                max = 6,
                step = 1,
                onValueChange = { v -> onUpdateSettings { it.copy(columns = v) } },
            )
        }

        SectionCard(title = stringResource(R.string.collage_spacing_section)) {
            ExpressiveColorRow(
                label = stringResource(R.string.opt_background_color),
                value = settings.backgroundColor,
                onValueChange = { c -> onUpdateSettings { it.copy(backgroundColor = c) } },
            )
            ExpressiveSliderRow(
                label = stringResource(R.string.collage_gap),
                value = settings.spacing.toFloat(),
                min = 0f,
                max = 200f,
                step = 10f,
                valueLabel = "${settings.spacing}px",
                onValueChange = { v -> onUpdateSettings { it.copy(spacing = v.roundToInt()) } },
            )
            ExpressiveSliderRow(
                label = stringResource(R.string.collage_outer_margin),
                value = settings.paddingTop.toFloat(),
                min = 0f,
                max = 300f,
                step = 20f,
                valueLabel = "${settings.paddingTop}px",
                onValueChange = { v ->
                    val px = v.roundToInt()
                    onUpdateSettings {
                        it.copy(paddingTop = px, paddingBottom = px, paddingLeft = px, paddingRight = px)
                    }
                },
            )
        }
        Spacer(Modifier.height(8.dp))
    }
}
