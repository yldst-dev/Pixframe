package com.yldst.pixframe.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AutoAwesomeMosaic
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.SplitButtonLayout
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.yldst.pixframe.R
import com.yldst.pixframe.data.update.UpdateCheckFeedback
import com.yldst.pixframe.domain.AppSettings
import com.yldst.pixframe.domain.ExportProgress
import com.yldst.pixframe.domain.MetadataPreset
import com.yldst.pixframe.domain.PhotoItem
import com.yldst.pixframe.engine.render.FrameTheme
import com.yldst.pixframe.engine.render.ThemeRegistry
import com.yldst.pixframe.ui.adaptive.DevicePosture
import com.yldst.pixframe.ui.adaptive.LayoutMode
import com.yldst.pixframe.ui.adaptive.rememberDevicePosture
import com.yldst.pixframe.ui.components.ConnectedToggleGroup
import com.yldst.pixframe.ui.components.FabMenuAction
import com.yldst.pixframe.ui.components.PhotoLightboxModal
import com.yldst.pixframe.ui.components.ShadowlessDialog
import com.yldst.pixframe.ui.components.ShadowlessFabMenu
import com.yldst.pixframe.ui.components.ShadowlessSnackbarHost
import com.yldst.pixframe.ui.components.horizontalScreenTransition
import com.yldst.pixframe.ui.components.zeroButtonElevation
import com.yldst.pixframe.ui.haptics.LocalPixHaptics
import com.yldst.pixframe.ui.sheets.AppSettingsSheetContent
import com.yldst.pixframe.ui.sheets.DisplayExifSheetContent
import com.yldst.pixframe.ui.sheets.ExportSettingsSheetContent
import com.yldst.pixframe.ui.sheets.ThemeOptionsSheetContent

private enum class InspectorTab {
    THEME_OPTIONS,
    DISPLAY_EXIF,
    EXPORT_SETTINGS,
    APP_SETTINGS,
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun WorkspaceScreen(
    photos: List<PhotoItem>,
    selectedPhotoId: String?,
    settings: AppSettings,
    showHome: Boolean,
    onShowHomeChange: (Boolean) -> Unit,
    previewBitmap: Bitmap?,
    previewBitmaps: Map<String, Bitmap>,
    isRenderingPreview: Boolean,
    previewError: Boolean,
    isImporting: Boolean,
    importProgress: Pair<Int, Int>,
    exportProgress: ExportProgress?,
    isCheckingUpdate: Boolean,
    updateCheckFeedback: UpdateCheckFeedback?,
    snackbarHostState: SnackbarHostState,
    onPickFromGallery: () -> Unit,
    onPickFromFiles: () -> Unit,
    onSelectPhoto: (String) -> Unit,
    onRemovePhoto: (String) -> Unit,
    onClearAll: () -> Unit,
    onRetryPreview: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onSetThemeOption: (String, String) -> Unit,
    onResetThemeOptions: () -> Unit,
    onAddPreset: (MetadataPreset) -> Unit,
    onDeletePreset: (String) -> Unit,
    onSelectPreset: (String?) -> Unit,
    onSaveCurrent: () -> Unit,
    onSaveAll: () -> Unit,
    onSaveAllToFolder: () -> Unit,
    onSaveAllToZip: () -> Unit,
    onShareCurrent: () -> Unit,
    onShareAll: () -> Unit,
    onCancelExport: () -> Unit,
    onOpenCollage: () -> Unit,
    onCheckForUpdates: () -> Unit,
) {
    val haptics = LocalPixHaptics.current
    val posture = rememberDevicePosture()

    var activeSheet by remember { mutableStateOf<InspectorTab?>(null) }
    var inlineTab by rememberSaveable { mutableStateOf(InspectorTab.THEME_OPTIONS) }
    var showClearDialog by remember { mutableStateOf(false) }
    var fabMenuExpanded by rememberSaveable { mutableStateOf(false) }
    var showLightbox by remember { mutableStateOf(false) }

    val selectedIndex = photos.indexOfFirst { it.id == selectedPhotoId }.coerceAtLeast(0)
    val selectedPhoto = photos.getOrNull(selectedIndex)
    val activeTheme = remember(settings.selectedThemeId) { ThemeRegistry.findById(settings.selectedThemeId) }

    BackHandler(enabled = !showHome && photos.isNotEmpty() && !fabMenuExpanded) {
        haptics.collapse()
        onShowHomeChange(true)
    }

    BackHandler(enabled = fabMenuExpanded) {
        haptics.collapse()
        fabMenuExpanded = false
    }

    val fabActions = listOf(
        FabMenuAction(stringResource(R.string.action_gallery), Icons.Rounded.PhotoLibrary, onPickFromGallery),
        FabMenuAction(stringResource(R.string.action_files), Icons.Rounded.FolderOpen, onPickFromFiles),
        FabMenuAction(stringResource(R.string.action_collage), Icons.Rounded.AutoAwesomeMosaic, onOpenCollage),
    )

    Scaffold(
        snackbarHost = { ShadowlessSnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.surface,
    ) { innerPadding ->
        val bottomInset = PaddingValues(bottom = innerPadding.calculateBottomPadding())
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottomInset)
                .consumeWindowInsets(bottomInset),
        ) {
            val showingHome = photos.isEmpty() || showHome
            AnimatedContent(
                targetState = showingHome,
                transitionSpec = { horizontalScreenTransition(forward = !targetState) },
                label = "workspaceStage",
                modifier = Modifier.fillMaxSize(),
            ) { isHome ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surface),
                ) {
                    if (isHome) {
                        EmptyHeroContent(
                            posture = posture,
                            existingPhotoCount = photos.size,
                            onResumeEditing = {
                                haptics.expand()
                                onShowHomeChange(false)
                            },
                            onPickFromGallery = {
                                haptics.click()
                                onPickFromGallery()
                            },
                            onPickFromFiles = {
                                haptics.click()
                                onPickFromFiles()
                            },
                            onOpenCollage = {
                                haptics.click()
                                onOpenCollage()
                            },
                            onOpenSettings = {
                                haptics.expand()
                                activeSheet = InspectorTab.APP_SETTINGS
                            },
                        )
                    } else {
                val onBackToHome = {
                    haptics.collapse()
                    fabMenuExpanded = false
                    onShowHomeChange(true)
                }
                when (posture.mode) {
                    LayoutMode.COMPACT_PORTRAIT -> {
                        CompactPortraitWorkspace(
                            posture = posture,
                            photos = photos,
                            selectedIndex = selectedIndex,
                            selectedPhoto = selectedPhoto,
                            settings = settings,
                            activeTheme = activeTheme,
                            previewBitmap = previewBitmap,
                            previewBitmaps = previewBitmaps,
                            isRenderingPreview = isRenderingPreview,
                            previewError = previewError,
                            isExporting = exportProgress != null,
                            fabMenuExpanded = fabMenuExpanded,
                            fabActions = fabActions,
                            onToggleFabMenu = { fabMenuExpanded = it },
                            onBackToHome = onBackToHome,
                            onSelectPhoto = onSelectPhoto,
                            onRemoveCurrent = {
                                selectedPhoto?.let {
                                    haptics.delete()
                                    onRemovePhoto(it.id)
                                }
                            },
                            onClearAll = {
                                haptics.click()
                                showClearDialog = true
                            },
                            onRetryPreview = {
                                haptics.click()
                                onRetryPreview()
                            },
                            onOpenLightbox = {
                                if (previewBitmap != null && !previewBitmap.isRecycled) {
                                    haptics.expand()
                                    showLightbox = true
                                }
                            },
                            onSelectTheme = { id ->
                                if (id != settings.selectedThemeId) {
                                    haptics.click()
                                    onUpdateSettings { it.copy(selectedThemeId = id) }
                                }
                            },
                            onToggleDarkFrame = { dark ->
                                haptics.click()
                                onUpdateSettings { it.copy(themeDarkMode = dark) }
                            },
                            onOpenSheet = { tab ->
                                haptics.expand()
                                activeSheet = tab
                            },
                            onSavePrimary = {
                                haptics.click()
                                if (photos.size == 1) onSaveCurrent() else onSaveAll()
                            },
                            onSaveCurrent = {
                                haptics.click()
                                onSaveCurrent()
                            },
                            onSaveAll = {
                                haptics.click()
                                onSaveAll()
                            },
                            onShareCurrent = {
                                haptics.click()
                                onShareCurrent()
                            },
                            onShareAll = {
                                haptics.click()
                                onShareAll()
                            },
                            onSaveZip = {
                                haptics.click()
                                onSaveAllToZip()
                            },
                            onSaveFolder = {
                                haptics.click()
                                onSaveAllToFolder()
                            },
                        )
                    }

                    LayoutMode.COMPACT_LANDSCAPE -> {
                        CompactLandscapeWorkspace(
                            photos = photos,
                            selectedIndex = selectedIndex,
                            selectedPhoto = selectedPhoto,
                            settings = settings,
                            activeTheme = activeTheme,
                            previewBitmap = previewBitmap,
                            previewBitmaps = previewBitmaps,
                            isRenderingPreview = isRenderingPreview,
                            previewError = previewError,
                            isExporting = exportProgress != null,
                            onBackToHome = onBackToHome,
                            onSelectPhoto = onSelectPhoto,
                            onRemoveCurrent = {
                                selectedPhoto?.let {
                                    haptics.delete()
                                    onRemovePhoto(it.id)
                                }
                            },
                            onClearAll = {
                                haptics.click()
                                showClearDialog = true
                            },
                            onRetryPreview = {
                                haptics.click()
                                onRetryPreview()
                            },
                            onOpenLightbox = {
                                if (previewBitmap != null && !previewBitmap.isRecycled) {
                                    haptics.expand()
                                    showLightbox = true
                                }
                            },
                            onSelectTheme = { id ->
                                if (id != settings.selectedThemeId) {
                                    haptics.click()
                                    onUpdateSettings { it.copy(selectedThemeId = id) }
                                }
                            },
                            onToggleDarkFrame = { dark ->
                                haptics.click()
                                onUpdateSettings { it.copy(themeDarkMode = dark) }
                            },
                            onOpenSheet = { tab ->
                                haptics.expand()
                                activeSheet = tab
                            },
                            onPickFromGallery = {
                                haptics.click()
                                onPickFromGallery()
                            },
                            onPickFromFiles = {
                                haptics.click()
                                onPickFromFiles()
                            },
                            onOpenCollage = {
                                haptics.click()
                                onOpenCollage()
                            },
                            onSavePrimary = {
                                haptics.click()
                                if (photos.size == 1) onSaveCurrent() else onSaveAll()
                            },
                            onSaveCurrent = {
                                haptics.click()
                                onSaveCurrent()
                            },
                            onSaveAll = {
                                haptics.click()
                                onSaveAll()
                            },
                            onShareCurrent = {
                                haptics.click()
                                onShareCurrent()
                            },
                            onShareAll = {
                                haptics.click()
                                onShareAll()
                            },
                            onSaveZip = {
                                haptics.click()
                                onSaveAllToZip()
                            },
                            onSaveFolder = {
                                haptics.click()
                                onSaveAllToFolder()
                            },
                        )
                    }

                    LayoutMode.EXPANDED_TWO_PANE, LayoutMode.FOLD_BOOK -> {
                        ExpandedFoldBookWorkspace(
                            posture = posture,
                            photos = photos,
                            selectedIndex = selectedIndex,
                            selectedPhoto = selectedPhoto,
                            settings = settings,
                            activeTheme = activeTheme,
                            previewBitmap = previewBitmap,
                            previewBitmaps = previewBitmaps,
                            isRenderingPreview = isRenderingPreview,
                            previewError = previewError,
                            isExporting = exportProgress != null,
                            isCheckingUpdate = isCheckingUpdate,
                            updateCheckFeedback = updateCheckFeedback,
                            inlineTab = inlineTab,
                            onSelectInlineTab = { inlineTab = it },
                            onBackToHome = onBackToHome,
                            onSelectPhoto = onSelectPhoto,
                            onRemoveCurrent = {
                                selectedPhoto?.let {
                                    haptics.delete()
                                    onRemovePhoto(it.id)
                                }
                            },
                            onClearAll = {
                                haptics.click()
                                showClearDialog = true
                            },
                            onRetryPreview = {
                                haptics.click()
                                onRetryPreview()
                            },
                            onOpenLightbox = {
                                if (previewBitmap != null && !previewBitmap.isRecycled) {
                                    haptics.expand()
                                    showLightbox = true
                                }
                            },
                            onSelectTheme = { id ->
                                if (id != settings.selectedThemeId) {
                                    haptics.click()
                                    onUpdateSettings { it.copy(selectedThemeId = id) }
                                }
                            },
                            onToggleDarkFrame = { dark ->
                                haptics.click()
                                onUpdateSettings { it.copy(themeDarkMode = dark) }
                            },
                            onUpdateSettings = onUpdateSettings,
                            onSetThemeOption = onSetThemeOption,
                            onResetThemeOptions = onResetThemeOptions,
                            onAddPreset = onAddPreset,
                            onDeletePreset = onDeletePreset,
                            onSelectPreset = onSelectPreset,
                            onPickFromGallery = {
                                haptics.click()
                                onPickFromGallery()
                            },
                            onPickFromFiles = {
                                haptics.click()
                                onPickFromFiles()
                            },
                            onOpenCollage = {
                                haptics.click()
                                onOpenCollage()
                            },
                            onSavePrimary = {
                                haptics.click()
                                if (photos.size == 1) onSaveCurrent() else onSaveAll()
                            },
                            onSaveCurrent = {
                                haptics.click()
                                onSaveCurrent()
                            },
                            onSaveAll = {
                                haptics.click()
                                onSaveAll()
                            },
                            onShareCurrent = {
                                haptics.click()
                                onShareCurrent()
                            },
                            onShareAll = {
                                haptics.click()
                                onShareAll()
                            },
                            onSaveZip = {
                                haptics.click()
                                onSaveAllToZip()
                            },
                            onSaveFolder = {
                                haptics.click()
                                onSaveAllToFolder()
                            },
                            onCheckForUpdates = onCheckForUpdates,
                        )
                    }

                    LayoutMode.FOLD_TABLETOP -> {
                        FoldTabletopWorkspace(
                            posture = posture,
                            photos = photos,
                            selectedIndex = selectedIndex,
                            selectedPhoto = selectedPhoto,
                            settings = settings,
                            activeTheme = activeTheme,
                            previewBitmap = previewBitmap,
                            previewBitmaps = previewBitmaps,
                            isRenderingPreview = isRenderingPreview,
                            previewError = previewError,
                            isExporting = exportProgress != null,
                            isCheckingUpdate = isCheckingUpdate,
                            updateCheckFeedback = updateCheckFeedback,
                            inlineTab = inlineTab,
                            onSelectInlineTab = { inlineTab = it },
                            onBackToHome = onBackToHome,
                            onSelectPhoto = onSelectPhoto,
                            onRemoveCurrent = {
                                selectedPhoto?.let {
                                    haptics.delete()
                                    onRemovePhoto(it.id)
                                }
                            },
                            onClearAll = {
                                haptics.click()
                                showClearDialog = true
                            },
                            onRetryPreview = {
                                haptics.click()
                                onRetryPreview()
                            },
                            onOpenLightbox = {
                                if (previewBitmap != null && !previewBitmap.isRecycled) {
                                    haptics.expand()
                                    showLightbox = true
                                }
                            },
                            onSelectTheme = { id ->
                                if (id != settings.selectedThemeId) {
                                    haptics.click()
                                    onUpdateSettings { it.copy(selectedThemeId = id) }
                                }
                            },
                            onToggleDarkFrame = { dark ->
                                haptics.click()
                                onUpdateSettings { it.copy(themeDarkMode = dark) }
                            },
                            onUpdateSettings = onUpdateSettings,
                            onSetThemeOption = onSetThemeOption,
                            onResetThemeOptions = onResetThemeOptions,
                            onAddPreset = onAddPreset,
                            onDeletePreset = onDeletePreset,
                            onSelectPreset = onSelectPreset,
                            onPickFromGallery = {
                                haptics.click()
                                onPickFromGallery()
                            },
                            onPickFromFiles = {
                                haptics.click()
                                onPickFromFiles()
                            },
                            onOpenCollage = {
                                haptics.click()
                                onOpenCollage()
                            },
                            onSavePrimary = {
                                haptics.click()
                                if (photos.size == 1) onSaveCurrent() else onSaveAll()
                            },
                            onSaveCurrent = {
                                haptics.click()
                                onSaveCurrent()
                            },
                            onSaveAll = {
                                haptics.click()
                                onSaveAll()
                            },
                            onShareCurrent = {
                                haptics.click()
                                onShareCurrent()
                            },
                            onShareAll = {
                                haptics.click()
                                onShareAll()
                            },
                            onSaveZip = {
                                haptics.click()
                                onSaveAllToZip()
                            },
                            onSaveFolder = {
                                haptics.click()
                                onSaveAllToFolder()
                            },
                            onCheckForUpdates = onCheckForUpdates,
                        )
                    }
                }
                    }
                }
            }

            if (isImporting) {
                ImportProgressOverlay(
                    current = importProgress.first,
                    total = importProgress.second,
                )
            }

            exportProgress?.let { progress ->
                ExportProgressOverlay(
                    progress = progress,
                    onCancel = {
                        haptics.click()
                        onCancelExport()
                    },
                )
            }
        }
    }

    if (showLightbox && photos.isNotEmpty()) {
        PhotoLightboxModal(
            photos = photos,
            selectedIndex = selectedIndex,
            previewBitmaps = previewBitmaps,
            activePreviewBitmap = previewBitmap,
            onSelectPhoto = onSelectPhoto,
            onDismiss = { showLightbox = false },
            onSave = onSaveCurrent,
            onShare = onShareCurrent,
        )
    }

    activeSheet?.let { sheet ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = {
                haptics.collapse()
                activeSheet = null
            },
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 0.dp,
        ) {
            InspectorTabContent(
                tab = sheet,
                settings = settings,
                isCheckingUpdate = isCheckingUpdate,
                updateCheckFeedback = updateCheckFeedback,
                embedded = false,
                onUpdateSettings = onUpdateSettings,
                onSetThemeOption = onSetThemeOption,
                onResetThemeOptions = onResetThemeOptions,
                onAddPreset = onAddPreset,
                onDeletePreset = onDeletePreset,
                onSelectPreset = onSelectPreset,
                onCheckForUpdates = onCheckForUpdates,
            )
        }
    }

    if (showClearDialog) {
        ShadowlessDialog(
            onDismissRequest = { showClearDialog = false },
            title = stringResource(R.string.dialog_clear_title),
            actions = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
                Spacer(Modifier.width(8.dp))
                FilledTonalButton(
                    elevation = zeroButtonElevation(),
                    onClick = {
                        haptics.delete()
                        showClearDialog = false
                        onClearAll()
                    },
                ) {
                    Text(stringResource(R.string.action_clear))
                }
            },
        ) {
            Text(
                text = stringResource(R.string.dialog_clear_body, photos.size),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun InspectorTabContent(
    tab: InspectorTab,
    settings: AppSettings,
    isCheckingUpdate: Boolean,
    updateCheckFeedback: UpdateCheckFeedback?,
    embedded: Boolean,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onSetThemeOption: (String, String) -> Unit,
    onResetThemeOptions: () -> Unit,
    onAddPreset: (MetadataPreset) -> Unit,
    onDeletePreset: (String) -> Unit,
    onSelectPreset: (String?) -> Unit,
    onCheckForUpdates: () -> Unit,
) {
    when (tab) {
        InspectorTab.THEME_OPTIONS -> ThemeOptionsSheetContent(
            settings = settings,
            onSetOption = onSetThemeOption,
            onToggleThemeDarkMode = { dark -> onUpdateSettings { it.copy(themeDarkMode = dark) } },
            onReset = onResetThemeOptions,
            embedded = embedded,
        )

        InspectorTab.DISPLAY_EXIF -> DisplayExifSheetContent(
            settings = settings,
            onUpdateSettings = onUpdateSettings,
            onAddPreset = onAddPreset,
            onDeletePreset = onDeletePreset,
            onSelectPreset = onSelectPreset,
            embedded = embedded,
        )

        InspectorTab.EXPORT_SETTINGS -> ExportSettingsSheetContent(
            settings = settings,
            onUpdateSettings = onUpdateSettings,
            embedded = embedded,
        )

        InspectorTab.APP_SETTINGS -> AppSettingsSheetContent(
            settings = settings,
            isCheckingUpdate = isCheckingUpdate,
            updateCheckFeedback = updateCheckFeedback,
            onUpdateSettings = onUpdateSettings,
            onCheckForUpdates = onCheckForUpdates,
            embedded = embedded,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CompactPortraitWorkspace(
    posture: DevicePosture,
    photos: List<PhotoItem>,
    selectedIndex: Int,
    selectedPhoto: PhotoItem?,
    settings: AppSettings,
    activeTheme: FrameTheme,
    previewBitmap: Bitmap?,
    previewBitmaps: Map<String, Bitmap>,
    isRenderingPreview: Boolean,
    previewError: Boolean,
    isExporting: Boolean,
    fabMenuExpanded: Boolean,
    fabActions: List<FabMenuAction>,
    onToggleFabMenu: (Boolean) -> Unit,
    onBackToHome: () -> Unit,
    onSelectPhoto: (String) -> Unit,
    onRemoveCurrent: () -> Unit,
    onClearAll: () -> Unit,
    onRetryPreview: () -> Unit,
    onOpenLightbox: () -> Unit,
    onSelectTheme: (String) -> Unit,
    onToggleDarkFrame: (Boolean) -> Unit,
    onOpenSheet: (InspectorTab) -> Unit,
    onSavePrimary: () -> Unit,
    onSaveCurrent: () -> Unit,
    onSaveAll: () -> Unit,
    onShareCurrent: () -> Unit,
    onShareAll: () -> Unit,
    onSaveZip: () -> Unit,
    onSaveFolder: () -> Unit,
) {
    val haptics = LocalPixHaptics.current
    val horizontalPad = if (posture.isCoverNarrow) 10.dp else 16.dp

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
        ) {
            EditorTopBar(
                currentIndex = selectedIndex,
                totalCount = photos.size,
                isExporting = isExporting,
                horizontalPad = horizontalPad,
                onBackToHome = onBackToHome,
                onRemoveCurrent = onRemoveCurrent,
                onClearAll = onClearAll,
                onSavePrimary = onSavePrimary,
                onSaveCurrent = onSaveCurrent,
                onSaveAll = onSaveAll,
                onShareCurrent = onShareCurrent,
                onShareAll = onShareAll,
                onSaveZip = onSaveZip,
                onSaveFolder = onSaveFolder,
            )

            PreviewStage(
                photos = photos,
                selectedIndex = selectedIndex,
                previewBitmap = previewBitmap,
                previewBitmaps = previewBitmaps,
                isRendering = isRenderingPreview,
                hasError = previewError,
                onSelectPhoto = onSelectPhoto,
                onRetry = onRetryPreview,
                onTapExpand = onOpenLightbox,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = if (posture.isCoverNarrow) 8.dp else 12.dp),
            )

            if (photos.size > 1) {
                PhotoThumbnailStrip(
                    photos = photos,
                    selectedPhotoId = selectedPhoto?.id,
                    horizontalPad = horizontalPad,
                    onSelect = { id ->
                        if (id != selectedPhoto?.id) {
                            haptics.tick()
                            onSelectPhoto(id)
                        }
                    },
                )
            } else {
                Spacer(Modifier.height(8.dp))
            }

            ThemeSelectorStrip(
                themes = ThemeRegistry.all,
                selectedThemeId = settings.selectedThemeId,
                themeDarkMode = settings.themeDarkMode,
                supportsDarkMode = activeTheme.supportsDarkMode,
                horizontalPad = horizontalPad,
                onSelectTheme = onSelectTheme,
                onToggleDarkFrame = onToggleDarkFrame,
            )

            Spacer(Modifier.height(76.dp))
        }

        AnimatedVisibility(
            visible = fabMenuExpanded,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.28f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {
                        haptics.collapse()
                        onToggleFabMenu(false)
                    },
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = horizontalPad, vertical = 8.dp),
        ) {
            ShadowlessFloatingToolBar(
                onOpenSheet = onOpenSheet,
                modifier = Modifier.align(Alignment.BottomStart),
            )

            ShadowlessFabMenu(
                expanded = fabMenuExpanded,
                onToggle = onToggleFabMenu,
                contentDescription = stringResource(R.string.action_add_photos),
                actions = fabActions,
                modifier = Modifier.align(Alignment.BottomEnd),
            )
        }
    }
}

@Composable
private fun ShadowlessFloatingToolBar(
    onOpenSheet: (InspectorTab) -> Unit,
    modifier: Modifier = Modifier,
    fillWidth: Boolean = false,
) {
    Surface(
        modifier = modifier.height(56.dp),
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        shadowElevation = 0.dp,
        tonalElevation = 0.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = if (fillWidth) {
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
            } else {
                Modifier.padding(horizontal = 6.dp)
            },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (fillWidth) Arrangement.SpaceEvenly else Arrangement.spacedBy(2.dp),
        ) {
            IconButton(onClick = { onOpenSheet(InspectorTab.THEME_OPTIONS) }) {
                Icon(Icons.Rounded.Tune, contentDescription = stringResource(R.string.tool_theme_options))
            }
            IconButton(onClick = { onOpenSheet(InspectorTab.DISPLAY_EXIF) }) {
                Icon(Icons.Rounded.CameraAlt, contentDescription = stringResource(R.string.tool_exif))
            }
            IconButton(onClick = { onOpenSheet(InspectorTab.EXPORT_SETTINGS) }) {
                Icon(Icons.Rounded.AspectRatio, contentDescription = stringResource(R.string.tool_export))
            }
            IconButton(onClick = { onOpenSheet(InspectorTab.APP_SETTINGS) }) {
                Icon(Icons.Rounded.Settings, contentDescription = stringResource(R.string.tool_settings))
            }
        }
    }
}

@Composable
private fun CompactLandscapeWorkspace(
    photos: List<PhotoItem>,
    selectedIndex: Int,
    selectedPhoto: PhotoItem?,
    settings: AppSettings,
    activeTheme: FrameTheme,
    previewBitmap: Bitmap?,
    previewBitmaps: Map<String, Bitmap>,
    isRenderingPreview: Boolean,
    previewError: Boolean,
    isExporting: Boolean,
    onBackToHome: () -> Unit,
    onSelectPhoto: (String) -> Unit,
    onRemoveCurrent: () -> Unit,
    onClearAll: () -> Unit,
    onRetryPreview: () -> Unit,
    onOpenLightbox: () -> Unit,
    onSelectTheme: (String) -> Unit,
    onToggleDarkFrame: (Boolean) -> Unit,
    onOpenSheet: (InspectorTab) -> Unit,
    onPickFromGallery: () -> Unit,
    onPickFromFiles: () -> Unit,
    onOpenCollage: () -> Unit,
    onSavePrimary: () -> Unit,
    onSaveCurrent: () -> Unit,
    onSaveAll: () -> Unit,
    onShareCurrent: () -> Unit,
    onShareAll: () -> Unit,
    onSaveZip: () -> Unit,
    onSaveFolder: () -> Unit,
) {
    val haptics = LocalPixHaptics.current

    Row(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PreviewStage(
            photos = photos,
            selectedIndex = selectedIndex,
            previewBitmap = previewBitmap,
            previewBitmaps = previewBitmaps,
            isRendering = isRenderingPreview,
            hasError = previewError,
            onSelectPhoto = onSelectPhoto,
            onRetry = onRetryPreview,
            onTapExpand = onOpenLightbox,
            modifier = Modifier
                .weight(0.56f)
                .fillMaxHeight(),
        )

        Surface(
            modifier = Modifier
                .weight(0.44f)
                .fillMaxHeight(),
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shadowElevation = 0.dp,
            tonalElevation = 0.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    WorkspaceCounterGroup(
                        currentIndex = selectedIndex,
                        totalCount = photos.size,
                        onBackToHome = onBackToHome,
                        onRemoveCurrent = onRemoveCurrent,
                        onClearAll = onClearAll,
                    )
                    SaveSplitButton(
                        totalCount = photos.size,
                        isExporting = isExporting,
                        onSavePrimary = onSavePrimary,
                        onSaveCurrent = onSaveCurrent,
                        onSaveAll = onSaveAll,
                        onShareCurrent = onShareCurrent,
                        onShareAll = onShareAll,
                        onSaveZip = onSaveZip,
                        onSaveFolder = onSaveFolder,
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (photos.size > 1) {
                        PhotoThumbnailStrip(
                            photos = photos,
                            selectedPhotoId = selectedPhoto?.id,
                            horizontalPad = 2.dp,
                            thumbSize = 44.dp,
                            onSelect = { id ->
                                if (id != selectedPhoto?.id) {
                                    haptics.tick()
                                    onSelectPhoto(id)
                                }
                            },
                        )
                    }
                    ThemeSelectorStrip(
                        themes = ThemeRegistry.all,
                        selectedThemeId = settings.selectedThemeId,
                        themeDarkMode = settings.themeDarkMode,
                        supportsDarkMode = activeTheme.supportsDarkMode,
                        horizontalPad = 2.dp,
                        onSelectTheme = onSelectTheme,
                        onToggleDarkFrame = onToggleDarkFrame,
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilledTonalButton(
                            elevation = zeroButtonElevation(),
                            onClick = onPickFromGallery,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.action_gallery), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        FilledTonalButton(
                            elevation = zeroButtonElevation(),
                            onClick = onPickFromFiles,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.action_files), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        FilledTonalIconButton(onClick = onOpenCollage) {
                            Icon(Icons.Rounded.AutoAwesomeMosaic, contentDescription = stringResource(R.string.action_collage))
                        }
                    }

                    ShadowlessFloatingToolBar(
                        onOpenSheet = onOpenSheet,
                        modifier = Modifier.fillMaxWidth(),
                        fillWidth = true,
                    )
                }
            }
        }
    }
}

@Composable
private fun ExpandedFoldBookWorkspace(
    posture: DevicePosture,
    photos: List<PhotoItem>,
    selectedIndex: Int,
    selectedPhoto: PhotoItem?,
    settings: AppSettings,
    activeTheme: FrameTheme,
    previewBitmap: Bitmap?,
    previewBitmaps: Map<String, Bitmap>,
    isRenderingPreview: Boolean,
    previewError: Boolean,
    isExporting: Boolean,
    isCheckingUpdate: Boolean,
    updateCheckFeedback: UpdateCheckFeedback?,
    inlineTab: InspectorTab,
    onSelectInlineTab: (InspectorTab) -> Unit,
    onBackToHome: () -> Unit,
    onSelectPhoto: (String) -> Unit,
    onRemoveCurrent: () -> Unit,
    onClearAll: () -> Unit,
    onRetryPreview: () -> Unit,
    onOpenLightbox: () -> Unit,
    onSelectTheme: (String) -> Unit,
    onToggleDarkFrame: (Boolean) -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onSetThemeOption: (String, String) -> Unit,
    onResetThemeOptions: () -> Unit,
    onAddPreset: (MetadataPreset) -> Unit,
    onDeletePreset: (String) -> Unit,
    onSelectPreset: (String?) -> Unit,
    onPickFromGallery: () -> Unit,
    onPickFromFiles: () -> Unit,
    onOpenCollage: () -> Unit,
    onSavePrimary: () -> Unit,
    onSaveCurrent: () -> Unit,
    onSaveAll: () -> Unit,
    onShareCurrent: () -> Unit,
    onShareAll: () -> Unit,
    onSaveZip: () -> Unit,
    onSaveFolder: () -> Unit,
    onCheckForUpdates: () -> Unit,
) {
    val haptics = LocalPixHaptics.current
    val leftWeight = posture.hingeRatio.coerceIn(0.45f, 0.62f)
    val rightWeight = (1f - leftWeight).coerceAtLeast(0.38f)

    Row(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Column(
            modifier = Modifier
                .weight(leftWeight)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                WorkspaceCounterGroup(
                    currentIndex = selectedIndex,
                    totalCount = photos.size,
                    onBackToHome = onBackToHome,
                    onRemoveCurrent = onRemoveCurrent,
                    onClearAll = onClearAll,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilledTonalIconButton(onClick = onPickFromGallery) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = stringResource(R.string.action_gallery))
                    }
                    FilledTonalIconButton(onClick = onPickFromFiles) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = stringResource(R.string.action_files))
                    }
                    FilledTonalIconButton(onClick = onOpenCollage) {
                        Icon(Icons.Rounded.AutoAwesomeMosaic, contentDescription = stringResource(R.string.action_collage))
                    }
                }
            }

            PreviewStage(
                photos = photos,
                selectedIndex = selectedIndex,
                previewBitmap = previewBitmap,
                previewBitmaps = previewBitmaps,
                isRendering = isRenderingPreview,
                hasError = previewError,
                onSelectPhoto = onSelectPhoto,
                onRetry = onRetryPreview,
                onTapExpand = onOpenLightbox,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )

            if (photos.size > 1) {
                PhotoThumbnailStrip(
                    photos = photos,
                    selectedPhotoId = selectedPhoto?.id,
                    horizontalPad = 2.dp,
                    onSelect = { id ->
                        if (id != selectedPhoto?.id) {
                            haptics.tick()
                            onSelectPhoto(id)
                        }
                    },
                )
            }

            ThemeSelectorStrip(
                themes = ThemeRegistry.all,
                selectedThemeId = settings.selectedThemeId,
                themeDarkMode = settings.themeDarkMode,
                supportsDarkMode = activeTheme.supportsDarkMode,
                horizontalPad = 2.dp,
                onSelectTheme = onSelectTheme,
                onToggleDarkFrame = onToggleDarkFrame,
            )
        }

        Spacer(Modifier.width(posture.hingeGapDp.coerceAtLeast(14.dp)))

        Surface(
            modifier = Modifier
                .weight(rightWeight)
                .fillMaxHeight(),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shadowElevation = 0.dp,
            tonalElevation = 0.dp,
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    SaveSplitButton(
                        totalCount = photos.size,
                        isExporting = isExporting,
                        onSavePrimary = onSavePrimary,
                        onSaveCurrent = onSaveCurrent,
                        onSaveAll = onSaveAll,
                        onShareCurrent = onShareCurrent,
                        onShareAll = onShareAll,
                        onSaveZip = onSaveZip,
                        onSaveFolder = onSaveFolder,
                    )
                }

                ConnectedToggleGroup(
                    items = listOf(
                        InspectorTab.THEME_OPTIONS to stringResource(R.string.tab_frame),
                        InspectorTab.DISPLAY_EXIF to stringResource(R.string.tab_exif),
                        InspectorTab.EXPORT_SETTINGS to stringResource(R.string.tab_export),
                        InspectorTab.APP_SETTINGS to stringResource(R.string.tab_settings),
                    ),
                    selected = inlineTab,
                    onSelect = onSelectInlineTab,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                )

                Spacer(Modifier.height(8.dp))

                Box(modifier = Modifier.weight(1f)) {
                    InspectorTabContent(
                        tab = inlineTab,
                        settings = settings,
                        isCheckingUpdate = isCheckingUpdate,
                        updateCheckFeedback = updateCheckFeedback,
                        embedded = true,
                        onUpdateSettings = onUpdateSettings,
                        onSetThemeOption = onSetThemeOption,
                        onResetThemeOptions = onResetThemeOptions,
                        onAddPreset = onAddPreset,
                        onDeletePreset = onDeletePreset,
                        onSelectPreset = onSelectPreset,
                        onCheckForUpdates = onCheckForUpdates,
                    )
                }
            }
        }
    }
}

@Composable
private fun FoldTabletopWorkspace(
    posture: DevicePosture,
    photos: List<PhotoItem>,
    selectedIndex: Int,
    selectedPhoto: PhotoItem?,
    settings: AppSettings,
    activeTheme: FrameTheme,
    previewBitmap: Bitmap?,
    previewBitmaps: Map<String, Bitmap>,
    isRenderingPreview: Boolean,
    previewError: Boolean,
    isExporting: Boolean,
    isCheckingUpdate: Boolean,
    updateCheckFeedback: UpdateCheckFeedback?,
    inlineTab: InspectorTab,
    onSelectInlineTab: (InspectorTab) -> Unit,
    onBackToHome: () -> Unit,
    onSelectPhoto: (String) -> Unit,
    onRemoveCurrent: () -> Unit,
    onClearAll: () -> Unit,
    onRetryPreview: () -> Unit,
    onOpenLightbox: () -> Unit,
    onSelectTheme: (String) -> Unit,
    onToggleDarkFrame: (Boolean) -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onSetThemeOption: (String, String) -> Unit,
    onResetThemeOptions: () -> Unit,
    onAddPreset: (MetadataPreset) -> Unit,
    onDeletePreset: (String) -> Unit,
    onSelectPreset: (String?) -> Unit,
    onPickFromGallery: () -> Unit,
    onPickFromFiles: () -> Unit,
    onOpenCollage: () -> Unit,
    onSavePrimary: () -> Unit,
    onSaveCurrent: () -> Unit,
    onSaveAll: () -> Unit,
    onShareCurrent: () -> Unit,
    onShareAll: () -> Unit,
    onSaveZip: () -> Unit,
    onSaveFolder: () -> Unit,
    onCheckForUpdates: () -> Unit,
) {
    val haptics = LocalPixHaptics.current
    val topWeight = posture.hingeRatio.coerceIn(0.4f, 0.6f)
    val bottomWeight = (1f - topWeight).coerceAtLeast(0.4f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(topWeight),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            EditorTopBar(
                currentIndex = selectedIndex,
                totalCount = photos.size,
                isExporting = isExporting,
                horizontalPad = 2.dp,
                onBackToHome = onBackToHome,
                onRemoveCurrent = onRemoveCurrent,
                onClearAll = onClearAll,
                onSavePrimary = onSavePrimary,
                onSaveCurrent = onSaveCurrent,
                onSaveAll = onSaveAll,
                onShareCurrent = onShareCurrent,
                onShareAll = onShareAll,
                onSaveZip = onSaveZip,
                onSaveFolder = onSaveFolder,
            )
            PreviewStage(
                photos = photos,
                selectedIndex = selectedIndex,
                previewBitmap = previewBitmap,
                previewBitmaps = previewBitmaps,
                isRendering = isRenderingPreview,
                hasError = previewError,
                onSelectPhoto = onSelectPhoto,
                onRetry = onRetryPreview,
                onTapExpand = onOpenLightbox,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )
        }

        Spacer(Modifier.height(posture.hingeGapDp.coerceAtLeast(12.dp)))

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(bottomWeight),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shadowElevation = 0.dp,
            tonalElevation = 0.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ConnectedToggleGroup(
                        items = listOf(
                            InspectorTab.THEME_OPTIONS to stringResource(R.string.tab_frame),
                            InspectorTab.DISPLAY_EXIF to stringResource(R.string.tab_exif),
                            InspectorTab.EXPORT_SETTINGS to stringResource(R.string.tab_export),
                            InspectorTab.APP_SETTINGS to stringResource(R.string.tab_settings),
                        ),
                        selected = inlineTab,
                        onSelect = onSelectInlineTab,
                        modifier = Modifier.weight(1f),
                    )
                    FilledTonalIconButton(onClick = onPickFromGallery) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = stringResource(R.string.action_gallery))
                    }
                    FilledTonalIconButton(onClick = onPickFromFiles) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = stringResource(R.string.action_files))
                    }
                    FilledTonalIconButton(onClick = onOpenCollage) {
                        Icon(Icons.Rounded.AutoAwesomeMosaic, contentDescription = stringResource(R.string.action_collage))
                    }
                }

                ThemeSelectorStrip(
                    themes = ThemeRegistry.all,
                    selectedThemeId = settings.selectedThemeId,
                    themeDarkMode = settings.themeDarkMode,
                    supportsDarkMode = activeTheme.supportsDarkMode,
                    horizontalPad = 12.dp,
                    onSelectTheme = onSelectTheme,
                    onToggleDarkFrame = onToggleDarkFrame,
                )

                if (photos.size > 1) {
                    PhotoThumbnailStrip(
                        photos = photos,
                        selectedPhotoId = selectedPhoto?.id,
                        horizontalPad = 12.dp,
                        thumbSize = 44.dp,
                        onSelect = { id ->
                            if (id != selectedPhoto?.id) {
                                haptics.tick()
                                onSelectPhoto(id)
                            }
                        },
                    )
                }

                Box(modifier = Modifier.weight(1f)) {
                    InspectorTabContent(
                        tab = inlineTab,
                        settings = settings,
                        isCheckingUpdate = isCheckingUpdate,
                        updateCheckFeedback = updateCheckFeedback,
                        embedded = true,
                        onUpdateSettings = onUpdateSettings,
                        onSetThemeOption = onSetThemeOption,
                        onResetThemeOptions = onResetThemeOptions,
                        onAddPreset = onAddPreset,
                        onDeletePreset = onDeletePreset,
                        onSelectPreset = onSelectPreset,
                        onCheckForUpdates = onCheckForUpdates,
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyHeroContent(
    posture: DevicePosture,
    existingPhotoCount: Int,
    onResumeEditing: () -> Unit,
    onPickFromGallery: () -> Unit,
    onPickFromFiles: () -> Unit,
    onOpenCollage: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding(),
    ) {
        FilledTonalIconButton(
            onClick = onOpenSettings,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(16.dp),
        ) {
            Icon(Icons.Rounded.Settings, contentDescription = stringResource(R.string.tool_settings))
        }

        if (posture.mode == LayoutMode.COMPACT_LANDSCAPE || posture.mode == LayoutMode.FOLD_BOOK) {
            Row(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .padding(horizontal = 36.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(posture.hingeGapDp.coerceAtLeast(32.dp)),
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    HeroBrandHeader()
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    HeroActionButtons(
                        existingPhotoCount = existingPhotoCount,
                        onResumeEditing = onResumeEditing,
                        onPickFromGallery = onPickFromGallery,
                        onPickFromFiles = onPickFromFiles,
                        onOpenCollage = onOpenCollage,
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .widthIn(max = 460.dp)
                    .fillMaxWidth()
                    .padding(horizontal = if (posture.isCoverNarrow) 20.dp else 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                HeroBrandHeader()
                Spacer(Modifier.height(6.dp))
                HeroActionButtons(
                    existingPhotoCount = existingPhotoCount,
                    onResumeEditing = onResumeEditing,
                    onPickFromGallery = onPickFromGallery,
                    onPickFromFiles = onPickFromFiles,
                    onOpenCollage = onOpenCollage,
                )
            }
        }
    }
}

@Composable
private fun HeroBrandHeader() {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        shadowElevation = 0.dp,
        tonalElevation = 0.dp,
        modifier = Modifier.size(88.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(R.drawable.ic_pixframe_logo),
                contentDescription = stringResource(R.string.app_name),
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(46.dp),
            )
        }
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = stringResource(R.string.hero_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun HeroActionButtons(
    existingPhotoCount: Int,
    onResumeEditing: () -> Unit,
    onPickFromGallery: () -> Unit,
    onPickFromFiles: () -> Unit,
    onOpenCollage: () -> Unit,
) {
    Button(
        onClick = onPickFromGallery,
        shape = RoundedCornerShape(50),
        elevation = zeroButtonElevation(),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 18.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(10.dp))
        Text(text = stringResource(R.string.action_pick_gallery), style = MaterialTheme.typography.titleMedium)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        FilledTonalButton(
            onClick = onPickFromFiles,
            shape = RoundedCornerShape(50),
            elevation = zeroButtonElevation(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            modifier = Modifier.weight(1f),
        ) {
            Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.action_files), maxLines = 1)
        }
        FilledTonalButton(
            onClick = onOpenCollage,
            shape = RoundedCornerShape(50),
            elevation = zeroButtonElevation(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            modifier = Modifier.weight(1f),
        ) {
            Icon(Icons.Rounded.AutoAwesomeMosaic, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.action_collage), maxLines = 1)
        }
    }

    if (existingPhotoCount > 0) {
        FilledTonalButton(
            onClick = onResumeEditing,
            shape = RoundedCornerShape(50),
            elevation = zeroButtonElevation(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(R.string.action_resume_editing, existingPhotoCount),
                style = MaterialTheme.typography.titleSmall,
            )
            Spacer(Modifier.width(8.dp))
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun WorkspaceCounterGroup(
    currentIndex: Int,
    totalCount: Int,
    onBackToHome: () -> Unit,
    onRemoveCurrent: () -> Unit,
    onClearAll: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        IconButton(onClick = onBackToHome, modifier = Modifier.size(38.dp)) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.action_back),
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
        val safeTotal = totalCount.coerceAtLeast(1)
        val safeCurrent = (currentIndex + 1).coerceIn(1, safeTotal)
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shadowElevation = 0.dp,
            tonalElevation = 0.dp,
        ) {
            Text(
                text = "$safeCurrent / $safeTotal",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            )
        }
        IconButton(onClick = onRemoveCurrent, modifier = Modifier.size(36.dp)) {
            Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = stringResource(R.string.action_remove_photo),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (totalCount > 1) {
            IconButton(onClick = onClearAll, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = Icons.Rounded.DeleteSweep,
                    contentDescription = stringResource(R.string.action_clear),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun EditorTopBar(
    currentIndex: Int,
    totalCount: Int,
    isExporting: Boolean,
    horizontalPad: androidx.compose.ui.unit.Dp,
    onBackToHome: () -> Unit,
    onRemoveCurrent: () -> Unit,
    onClearAll: () -> Unit,
    onSavePrimary: () -> Unit,
    onSaveCurrent: () -> Unit,
    onSaveAll: () -> Unit,
    onShareCurrent: () -> Unit,
    onShareAll: () -> Unit,
    onSaveZip: () -> Unit,
    onSaveFolder: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPad, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        WorkspaceCounterGroup(
            currentIndex = currentIndex,
            totalCount = totalCount,
            onBackToHome = onBackToHome,
            onRemoveCurrent = onRemoveCurrent,
            onClearAll = onClearAll,
        )
        SaveSplitButton(
            totalCount = totalCount,
            isExporting = isExporting,
            onSavePrimary = onSavePrimary,
            onSaveCurrent = onSaveCurrent,
            onSaveAll = onSaveAll,
            onShareCurrent = onShareCurrent,
            onShareAll = onShareAll,
            onSaveZip = onSaveZip,
            onSaveFolder = onSaveFolder,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SaveSplitButton(
    totalCount: Int,
    isExporting: Boolean,
    onSavePrimary: () -> Unit,
    onSaveCurrent: () -> Unit,
    onSaveAll: () -> Unit,
    onShareCurrent: () -> Unit,
    onShareAll: () -> Unit,
    onSaveZip: () -> Unit,
    onSaveFolder: () -> Unit,
) {
    val haptics = LocalPixHaptics.current
    var saveMenuOpen by remember { mutableStateOf(false) }

    Box {
        SplitButtonLayout(
            leadingButton = {
                SplitButtonDefaults.LeadingButton(
                    onClick = onSavePrimary,
                    enabled = !isExporting,
                    elevation = zeroButtonElevation(),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        modifier = Modifier.size(SplitButtonDefaults.LeadingIconSize),
                    )
                    Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                    Text(
                        text = if (totalCount == 1) {
                            stringResource(R.string.action_save)
                        } else {
                            stringResource(R.string.action_save_count, totalCount)
                        },
                        maxLines = 1,
                    )
                }
            },
            trailingButton = {
                SplitButtonDefaults.TrailingButton(
                    checked = saveMenuOpen,
                    onCheckedChange = { open ->
                        if (open) haptics.expand() else haptics.collapse()
                        saveMenuOpen = open
                    },
                    enabled = !isExporting,
                    elevation = zeroButtonElevation(),
                ) {
                    val rotation by animateFloatAsState(
                        targetValue = if (saveMenuOpen) 180f else 0f,
                        label = "splitChevron",
                    )
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = stringResource(R.string.action_more_save_options),
                        modifier = Modifier
                            .size(SplitButtonDefaults.TrailingIconSize)
                            .graphicsLayer { rotationZ = rotation },
                    )
                }
            },
        )

        DropdownMenu(
            expanded = saveMenuOpen,
            onDismissRequest = { saveMenuOpen = false },
            shape = RoundedCornerShape(20.dp),
            shadowElevation = 0.dp,
            tonalElevation = 0.dp,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        ) {
            if (totalCount > 1) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.save_current_only)) },
                    leadingIcon = { Icon(Icons.Rounded.SaveAlt, contentDescription = null) },
                    onClick = {
                        saveMenuOpen = false
                        onSaveCurrent()
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.save_all_gallery)) },
                    leadingIcon = { Icon(Icons.Rounded.PhotoLibrary, contentDescription = null) },
                    onClick = {
                        saveMenuOpen = false
                        onSaveAll()
                    },
                )
            }
            DropdownMenuItem(
                text = { Text(stringResource(R.string.action_share_current)) },
                leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null) },
                onClick = {
                    saveMenuOpen = false
                    onShareCurrent()
                },
            )
            if (totalCount > 1) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.action_share_all)) },
                    leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null) },
                    onClick = {
                        saveMenuOpen = false
                        onShareAll()
                    },
                )
            }
            DropdownMenuItem(
                text = { Text(stringResource(R.string.save_to_folder)) },
                leadingIcon = { Icon(Icons.Rounded.FolderOpen, contentDescription = null) },
                onClick = {
                    saveMenuOpen = false
                    onSaveFolder()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.save_as_zip)) },
                leadingIcon = { Icon(Icons.Rounded.FolderZip, contentDescription = null) },
                onClick = {
                    saveMenuOpen = false
                    onSaveZip()
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PreviewStage(
    photos: List<PhotoItem>,
    selectedIndex: Int,
    previewBitmap: Bitmap?,
    previewBitmaps: Map<String, Bitmap>,
    isRendering: Boolean,
    hasError: Boolean,
    onSelectPhoto: (String) -> Unit,
    onRetry: () -> Unit,
    onTapExpand: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalPixHaptics.current
    val safeIndex = selectedIndex.coerceIn(0, (photos.size - 1).coerceAtLeast(0))
    val pagerState = rememberPagerState(initialPage = safeIndex) { photos.size }

    LaunchedEffect(safeIndex, photos.size) {
        if (photos.isNotEmpty() && pagerState.currentPage != safeIndex) {
            pagerState.animateScrollToPage(safeIndex)
        }
    }

    LaunchedEffect(pagerState.settledPage, photos) {
        val settled = pagerState.settledPage
        val photo = photos.getOrNull(settled)
        if (photo != null && settled != safeIndex) {
            haptics.tick()
            onSelectPhoto(photo.id)
        }
    }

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
                .clip(RoundedCornerShape(28.dp)),
            contentAlignment = Alignment.Center,
        ) {
            if (photos.isNotEmpty()) {
                HorizontalPager(
                    state = pagerState,
                    pageSpacing = 12.dp,
                    userScrollEnabled = photos.size > 1,
                    key = { photos[it].id },
                    modifier = Modifier.fillMaxSize(),
                ) { pageIndex ->
                    val pagePhoto = photos[pageIndex]
                    val isCurrent = pageIndex == safeIndex
                    val bmp = previewBitmaps[pagePhoto.id]?.takeIf { !it.isRecycled }
                        ?: if (isCurrent) previewBitmap?.takeIf { !it.isRecycled } else null

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(pagePhoto.id, bmp) {
                                detectTapGestures(onTap = { onTapExpand() })
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (bmp != null) {
                            val imageBitmap = remember(bmp) { bmp.asImageBitmap() }
                            Image(
                                bitmap = imageBitmap,
                                contentDescription = pagePhoto.fileName,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(14.dp),
                            )
                        } else if (isCurrent && hasError) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.preview_failed),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                FilledTonalButton(elevation = zeroButtonElevation(), onClick = onRetry) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.action_retry))
                                }
                            }
                        } else {
                            AsyncImage(
                                model = pagePhoto.uriString,
                                contentDescription = pagePhoto.fileName,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(14.dp),
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = isRendering,
                enter = fadeIn() + scaleIn(initialScale = 0.85f),
                exit = fadeOut() + scaleOut(targetScale = 0.85f),
            ) {
                ContainedLoadingIndicator()
            }
        }
    }
}

@Composable
private fun PhotoThumbnailStrip(
    photos: List<PhotoItem>,
    selectedPhotoId: String?,
    horizontalPad: androidx.compose.ui.unit.Dp,
    thumbSize: androidx.compose.ui.unit.Dp = 52.dp,
    onSelect: (String) -> Unit,
) {
    val listState = rememberLazyListState()
    LaunchedEffect(selectedPhotoId, photos.size) {
        val idx = photos.indexOfFirst { it.id == selectedPhotoId }
        if (idx >= 0) {
            listState.animateScrollToItem((idx - 1).coerceAtLeast(0))
        }
    }

    LazyRow(
        state = listState,
        contentPadding = PaddingValues(horizontal = horizontalPad, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(photos, key = { it.id }) { photo ->
            val selected = photo.id == selectedPhotoId
            val scale by animateFloatAsState(targetValue = if (selected) 1.06f else 0.96f, label = "thumbScale")
            val corner by animateDpAsState(targetValue = if (selected) 16.dp else 12.dp, label = "thumbCorner")
            Box(
                modifier = Modifier
                    .size(thumbSize)
                    .scale(scale)
                    .clip(RoundedCornerShape(corner))
                    .border(
                        width = if (selected) 2.5.dp else 0.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                        shape = RoundedCornerShape(corner),
                    )
                    .clickable { onSelect(photo.id) },
            ) {
                AsyncImage(
                    model = photo.uriString,
                    contentDescription = photo.fileName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@Composable
private fun ThemeSelectorStrip(
    themes: List<FrameTheme>,
    selectedThemeId: String,
    themeDarkMode: Boolean,
    supportsDarkMode: Boolean,
    horizontalPad: androidx.compose.ui.unit.Dp,
    onSelectTheme: (String) -> Unit,
    onToggleDarkFrame: (Boolean) -> Unit,
) {
    val listState = rememberLazyListState()
    LaunchedEffect(selectedThemeId, supportsDarkMode) {
        val idx = themes.indexOfFirst { it.id == selectedThemeId }
        if (idx >= 0) {
            val target = if (supportsDarkMode) idx + 1 else idx
            listState.animateScrollToItem((target - 1).coerceAtLeast(0))
        }
    }

    LazyRow(
        state = listState,
        contentPadding = PaddingValues(horizontal = horizontalPad, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (supportsDarkMode) {
            item(key = "__dark_frame_toggle") {
                FilledTonalIconToggleButton(
                    checked = themeDarkMode,
                    onCheckedChange = onToggleDarkFrame,
                    modifier = Modifier.size(44.dp),
                ) {
                    AnimatedContent(
                        targetState = themeDarkMode,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "darkFrameIcon",
                    ) { dark ->
                        Icon(
                            imageVector = if (dark) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                            contentDescription = stringResource(R.string.theme_dark_frame),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }

        items(themes, key = { it.id }) { theme ->
            val selected = theme.id == selectedThemeId
            val corner by animateDpAsState(targetValue = if (selected) 22.dp else 14.dp, label = "themeCorner")
            val containerColor = if (selected) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            }
            val contentColor = if (selected) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurface
            }

            Surface(
                onClick = { onSelectTheme(theme.id) },
                shape = RoundedCornerShape(corner),
                color = containerColor,
                shadowElevation = 0.dp,
                tonalElevation = 0.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ThemeMiniGlyph(themeId = theme.id, tint = contentColor)
                    Text(
                        text = theme.id,
                        style = MaterialTheme.typography.labelLarge,
                        color = contentColor,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemeMiniGlyph(themeId: String, tint: Color) {
    Canvas(modifier = Modifier.size(18.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.6.dp.toPx())
        drawRoundRect(color = tint, cornerRadius = CornerRadius(3.dp.toPx()), style = stroke)
        when (themeId) {
            "No frame" -> Unit
            "Cinema Scope" -> {
                drawRect(color = tint, topLeft = Offset.Zero, size = Size(w, h * 0.22f))
                drawRect(color = tint, topLeft = Offset(0f, h * 0.78f), size = Size(w, h * 0.22f))
            }

            "Strap", "One line", "Shot on one line", "Monitor", "Lightroom" -> {
                drawRect(color = tint.copy(alpha = 0.22f), topLeft = Offset(2f, 2f), size = Size(w - 4f, h * 0.65f))
                drawLine(color = tint, start = Offset(w * 0.2f, h * 0.82f), end = Offset(w * 0.8f, h * 0.82f), strokeWidth = 1.5.dp.toPx())
            }

            "Two line", "Shot on two line", "Simple", "Custom Two Line" -> {
                drawRect(color = tint.copy(alpha = 0.22f), topLeft = Offset(2f, 2f), size = Size(w - 4f, h * 0.56f))
                drawLine(color = tint, start = Offset(w * 0.22f, h * 0.72f), end = Offset(w * 0.78f, h * 0.72f), strokeWidth = 1.3.dp.toPx())
                drawLine(color = tint, start = Offset(w * 0.3f, h * 0.86f), end = Offset(w * 0.7f, h * 0.86f), strokeWidth = 1.3.dp.toPx())
            }

            else -> {
                drawRect(color = tint.copy(alpha = 0.25f), topLeft = Offset(w * 0.16f, h * 0.16f), size = Size(w * 0.68f, h * 0.68f))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ImportProgressOverlay(current: Int, total: Int) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.42f)),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shadowElevation = 0.dp,
            tonalElevation = 0.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
            modifier = Modifier
                .widthIn(max = 380.dp)
                .fillMaxWidth()
                .padding(horizontal = 32.dp),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                LoadingIndicator()
                Text(
                    text = stringResource(R.string.importing_photos, current, total),
                    style = MaterialTheme.typography.titleMedium,
                )
                LinearWavyProgressIndicator(
                    progress = { if (total > 0) current.toFloat() / total.toFloat() else 0f },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ExportProgressOverlay(
    progress: ExportProgress,
    onCancel: () -> Unit,
) {
    val fraction by animateFloatAsState(
        targetValue = if (progress.total > 0) progress.current.toFloat() / progress.total.toFloat() else 0f,
        label = "exportProgress",
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.48f)),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shadowElevation = 0.dp,
            tonalElevation = 0.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
            modifier = Modifier
                .widthIn(max = 380.dp)
                .fillMaxWidth()
                .padding(horizontal = 28.dp),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                LoadingIndicator()
                Text(
                    text = if (progress.isCancelling) {
                        stringResource(R.string.export_cancelling)
                    } else {
                        stringResource(R.string.export_saving_count, progress.current, progress.total)
                    },
                    style = MaterialTheme.typography.titleMedium,
                )
                if (progress.currentFileName.isNotBlank()) {
                    Text(
                        text = progress.currentFileName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                LinearWavyProgressIndicator(
                    progress = { fraction },
                    modifier = Modifier.fillMaxWidth(),
                )
                FilledTonalButton(
                    elevation = zeroButtonElevation(),
                    onClick = onCancel,
                    enabled = !progress.isCancelling,
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        }
    }
}
