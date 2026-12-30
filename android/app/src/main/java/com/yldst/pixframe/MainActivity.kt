package com.yldst.pixframe

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yldst.pixframe.data.update.AppUpdateParser
import com.yldst.pixframe.ui.PixframeViewModel
import com.yldst.pixframe.ui.UiEvent
import com.yldst.pixframe.ui.components.UpdateModal
import com.yldst.pixframe.ui.components.horizontalScreenTransition
import com.yldst.pixframe.ui.haptics.LocalPixHaptics
import com.yldst.pixframe.ui.screens.CollageScreen
import com.yldst.pixframe.ui.screens.WorkspaceScreen
import com.yldst.pixframe.ui.theme.PixframeTheme
import java.io.File

class MainActivity : AppCompatActivity() {
    private val viewModel: PixframeViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            splashScreen.setOnExitAnimationListener { it.remove() }
        }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingIntent(intent)

        val haptics = (application as PixframeApplication).haptics
        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val photos by viewModel.photos.collectAsStateWithLifecycle()
            val selectedPhotoId by viewModel.selectedPhotoId.collectAsStateWithLifecycle()
            val previewBitmap by viewModel.previewBitmap.collectAsStateWithLifecycle()
            val previewBitmaps by viewModel.previewBitmaps.collectAsStateWithLifecycle()
            val isRenderingPreview by viewModel.isRenderingPreview.collectAsStateWithLifecycle()
            val previewError by viewModel.previewError.collectAsStateWithLifecycle()
            val isImporting by viewModel.isImporting.collectAsStateWithLifecycle()
            val importProgress by viewModel.importProgress.collectAsStateWithLifecycle()
            val exportProgress by viewModel.exportProgress.collectAsStateWithLifecycle()
            val collagePhotos by viewModel.collagePhotos.collectAsStateWithLifecycle()
            val collageSettings by viewModel.collageSettings.collectAsStateWithLifecycle()
            val collagePreview by viewModel.collagePreview.collectAsStateWithLifecycle()
            val isRenderingCollage by viewModel.isRenderingCollage.collectAsStateWithLifecycle()
            val updateState by viewModel.updateState.collectAsStateWithLifecycle()
            val isCheckingUpdate by viewModel.isCheckingUpdate.collectAsStateWithLifecycle()
            val updateCheckFeedback by viewModel.updateCheckFeedback.collectAsStateWithLifecycle()

            var inCollage by rememberSaveable { mutableStateOf(false) }
            var showHome by rememberSaveable { mutableStateOf(false) }
            var previousPhotoCount by rememberSaveable { mutableIntStateOf(photos.size) }
            val snackbarHostState = remember { SnackbarHostState() }

            LaunchedEffect(photos.size) {
                if (photos.isEmpty() || photos.size > previousPhotoCount) {
                    showHome = false
                }
                previousPhotoCount = photos.size
            }

            BackHandler(enabled = inCollage) {
                haptics.collapse()
                inCollage = false
            }

            val galleryPicker = rememberLauncherForActivityResult(
                ActivityResultContracts.PickMultipleVisualMedia(500),
            ) { uris ->
                if (inCollage) viewModel.importCollageUris(uris) else viewModel.importUris(uris)
            }

            val filePicker = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenMultipleDocuments(),
            ) { uris ->
                if (inCollage) viewModel.importCollageUris(uris) else viewModel.importUris(uris)
            }

            val folderPicker = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocumentTree(),
            ) { uri ->
                if (uri != null) viewModel.saveAllToDirectory(uri)
            }

            val zipCreator = rememberLauncherForActivityResult(
                ActivityResultContracts.CreateDocument("application/zip"),
            ) { uri ->
                if (uri != null) viewModel.saveAllToZip(uri)
            }

            val installPermissionLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.StartActivityForResult(),
            ) {
                viewModel.onInstallPermissionResult(packageManager.canRequestPackageInstalls())
            }

            LaunchedEffect(Unit) {
                viewModel.events.collect { event ->
                    when (event) {
                        is UiEvent.Message -> {
                            val text = when {
                                event.argText != null -> getString(event.resId, event.argText)
                                event.arg1 != null -> getString(event.resId, event.arg1)
                                else -> getString(event.resId)
                            }
                            snackbarHostState.showSnackbar(text)
                        }

                        is UiEvent.ShareImages -> launchShareSheet(event.uris, event.mimeType)
                        is UiEvent.RequestInstallApk -> launchApkInstall(event.apkPath)
                        is UiEvent.OpenExternalUrl -> openExternalUrl(event.url)
                        UiEvent.HapticConfirm -> haptics.confirm()
                        UiEvent.HapticError -> haptics.error()
                    }
                }
            }

            CompositionLocalProvider(LocalPixHaptics provides haptics) {
                PixframeTheme(
                    themeMode = settings.themeMode,
                    useDynamicColor = settings.useDynamicColor,
                ) {
                    AnimatedContent(
                        targetState = inCollage,
                        transitionSpec = { horizontalScreenTransition(forward = targetState) },
                        label = "rootScreen",
                    ) { showCollage ->
                        if (showCollage) {
                            CollageScreen(
                                photos = collagePhotos,
                                settings = collageSettings,
                                previewBitmap = collagePreview,
                                isRendering = isRenderingCollage,
                                snackbarHostState = snackbarHostState,
                                onBack = { inCollage = false },
                                onAddPhotos = {
                                    galleryPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                    )
                                },
                                onRemovePhoto = viewModel::removeCollagePhoto,
                                onUpdateSettings = viewModel::updateCollageSettings,
                                onSaveGallery = viewModel::saveCollageToGallery,
                                onShare = viewModel::shareCollage,
                            )
                        } else {
                            WorkspaceScreen(
                                photos = photos,
                                selectedPhotoId = selectedPhotoId,
                                settings = settings,
                                showHome = showHome,
                                onShowHomeChange = { showHome = it },
                                previewBitmap = previewBitmap,
                                previewBitmaps = previewBitmaps,
                                isRenderingPreview = isRenderingPreview,
                                previewError = previewError,
                                isImporting = isImporting,
                                importProgress = importProgress,
                                exportProgress = exportProgress,
                                isCheckingUpdate = isCheckingUpdate,
                                updateCheckFeedback = updateCheckFeedback,
                                snackbarHostState = snackbarHostState,
                                onPickFromGallery = {
                                    galleryPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                    )
                                },
                                onPickFromFiles = {
                                    filePicker.launch(arrayOf("image/*"))
                                },
                                onSelectPhoto = viewModel::selectPhoto,
                                onRemovePhoto = viewModel::removePhoto,
                                onClearAll = viewModel::clearAllPhotos,
                                onRetryPreview = viewModel::retryPreview,
                                onUpdateSettings = viewModel::updateSettings,
                                onSetThemeOption = viewModel::setThemeOption,
                                onResetThemeOptions = viewModel::resetCurrentThemeOptions,
                                onAddPreset = viewModel::addPreset,
                                onDeletePreset = viewModel::deletePreset,
                                onSelectPreset = viewModel::selectPreset,
                                onSaveCurrent = viewModel::saveCurrentToGallery,
                                onSaveAll = viewModel::saveAllToGallery,
                                onSaveAllToFolder = { folderPicker.launch(null) },
                                onSaveAllToZip = {
                                    val slug = settings.selectedThemeId.lowercase().replace(Regex("[^a-z0-9]+"), "_")
                                    zipCreator.launch("pixframe_${slug}_${photos.size}photos.zip")
                                },
                                onShareCurrent = viewModel::shareCurrent,
                                onShareAll = viewModel::shareAll,
                                onCancelExport = viewModel::cancelExport,
                                onOpenCollage = {
                                    viewModel.seedCollageFromWorkspace()
                                    inCollage = true
                                },
                                onCheckForUpdates = {
                                    viewModel.checkForUpdates(manual = true)
                                },
                            )
                        }
                    }

                    UpdateModal(
                        state = updateState,
                        onStartDownload = viewModel::startUpdateDownload,
                        onCancelDownload = viewModel::cancelUpdateDownload,
                        onSkipVersion = viewModel::skipCurrentUpdateVersion,
                        onDismiss = viewModel::dismissUpdateModal,
                        onOpenInstallSettings = {
                            val intent = Intent(
                                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                "package:$packageName".toUri(),
                            )
                            installPermissionLauncher.launch(intent)
                        },
                        onInstallNow = viewModel::retryInstallDownloadedApk,
                        onOpenReleasePage = viewModel::openUpdateReleasePage,
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        val uris = when (intent.action) {
            Intent.ACTION_SEND -> {
                val uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_STREAM)
                }
                listOfNotNull(uri)
            }

            Intent.ACTION_SEND_MULTIPLE -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java).orEmpty()
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM).orEmpty()
                }
            }

            else -> emptyList()
        }
        if (uris.isNotEmpty()) {
            viewModel.importUris(uris)
        }
    }

    private fun launchShareSheet(uris: List<Uri>, mimeType: String) {
        if (uris.isEmpty()) return
        val shareIntent = if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uris.first())
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = mimeType
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        startActivity(Intent.createChooser(shareIntent, getString(R.string.action_share_current)))
    }

    private fun launchApkInstall(apkPath: String) {
        val file = File(apkPath)
        if (!file.exists()) {
            viewModel.markInstallFailed()
            return
        }
        if (!packageManager.canRequestPackageInstalls()) {
            viewModel.markNeedsInstallPermission(apkPath)
            return
        }
        val launched = runCatching {
            val uri = (application as PixframeApplication).updateManager.buildInstallUri(file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(intent)
        }.isSuccess
        if (!launched) {
            viewModel.markInstallFailed()
        }
    }

    private fun openExternalUrl(url: String) {
        if (!AppUpdateParser.isAllowedReleasePageUrl(url)) return
        runCatching {
            startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
        }
    }
}
