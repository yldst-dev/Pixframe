package com.yldst.pixframe.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.yldst.pixframe.R
import com.yldst.pixframe.data.update.UpdateFailureReason
import com.yldst.pixframe.data.update.UpdateInfo
import com.yldst.pixframe.data.update.UpdateUiState
import com.yldst.pixframe.ui.haptics.LocalPixHaptics
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun UpdateModal(
    state: UpdateUiState,
    onStartDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onSkipVersion: () -> Unit,
    onDismiss: () -> Unit,
    onOpenInstallSettings: () -> Unit,
    onInstallNow: () -> Unit,
    onOpenReleasePage: () -> Unit,
) {
    if (state is UpdateUiState.Hidden) return

    val haptics = LocalPixHaptics.current
    val info = when (state) {
        UpdateUiState.Hidden -> return
        is UpdateUiState.Available -> state.info
        is UpdateUiState.Downloading -> state.info
        is UpdateUiState.Verifying -> state.info
        is UpdateUiState.NeedsInstallPermission -> state.info
        is UpdateUiState.ReadyToInstall -> state.info
        is UpdateUiState.Failed -> state.info
    }
    val canDismiss = state !is UpdateUiState.Downloading && state !is UpdateUiState.Verifying

    BasicAlertDialog(
        onDismissRequest = {
            if (canDismiss) {
                haptics.collapse()
                onDismiss()
            }
        },
        properties = DialogProperties(
            dismissOnBackPress = canDismiss,
            dismissOnClickOutside = canDismiss,
        ),
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shadowElevation = 0.dp,
            tonalElevation = 0.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                UpdateModalHeader(state = state, info = info)

                when (state) {
                    is UpdateUiState.Available -> {
                        ReleaseNotesCard(info.releaseNotes)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(
                                onClick = {
                                    haptics.expand()
                                    onStartDownload()
                                },
                                shape = RoundedCornerShape(50),
                                elevation = zeroButtonElevation(),
                                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.action_update_now),
                                    style = MaterialTheme.typography.titleSmall,
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                TextButton(
                                    onClick = {
                                        haptics.click()
                                        onSkipVersion()
                                    },
                                ) {
                                    Text(stringResource(R.string.action_skip_version))
                                }
                                TextButton(
                                    onClick = {
                                        haptics.collapse()
                                        onDismiss()
                                    },
                                ) {
                                    Text(stringResource(R.string.action_later))
                                }
                            }
                        }
                    }

                    is UpdateUiState.Downloading -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(R.string.update_downloading),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = formatDownloadProgress(state.downloadedBytes, state.totalBytes),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            if (state.totalBytes > 0L) {
                                val fraction = (state.downloadedBytes.toFloat() / state.totalBytes.toFloat()).coerceIn(0f, 1f)
                                LinearWavyProgressIndicator(
                                    progress = { fraction },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            } else {
                                LinearWavyProgressIndicator(modifier = Modifier.fillMaxWidth())
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    haptics.click()
                                    onCancelDownload()
                                },
                                shape = RoundedCornerShape(50),
                                elevation = zeroButtonElevation(),
                            ) {
                                Text(stringResource(R.string.action_cancel))
                            }
                        }
                    }

                    is UpdateUiState.Verifying -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = stringResource(R.string.update_verifying),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            LinearWavyProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                    }

                    is UpdateUiState.NeedsInstallPermission -> {
                        Text(
                            text = stringResource(R.string.update_permission_message),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(
                                onClick = {
                                    haptics.click()
                                    onOpenInstallSettings()
                                },
                                shape = RoundedCornerShape(50),
                                elevation = zeroButtonElevation(),
                                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(Icons.Rounded.Security, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.action_allow_install))
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                            ) {
                                TextButton(
                                    onClick = {
                                        haptics.collapse()
                                        onDismiss()
                                    },
                                ) {
                                    Text(stringResource(R.string.action_close))
                                }
                            }
                        }
                    }

                    is UpdateUiState.ReadyToInstall -> {
                        Text(
                            text = stringResource(R.string.update_ready_message),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(
                                onClick = {
                                    haptics.click()
                                    onInstallNow()
                                },
                                shape = RoundedCornerShape(50),
                                elevation = zeroButtonElevation(),
                                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(Icons.Rounded.InstallMobile, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.action_install_now))
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                            ) {
                                TextButton(
                                    onClick = {
                                        haptics.collapse()
                                        onDismiss()
                                    },
                                ) {
                                    Text(stringResource(R.string.action_close))
                                }
                            }
                        }
                    }

                    is UpdateUiState.Failed -> {
                        val messageRes = when (state.reason) {
                            UpdateFailureReason.DOWNLOAD_FAILED -> R.string.update_error_download
                            UpdateFailureReason.INTEGRITY_MISMATCH -> R.string.update_error_integrity
                            UpdateFailureReason.INSTALL_FAILED -> R.string.update_error_install
                        }
                        Text(
                            text = stringResource(messageRes),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    haptics.click()
                                    onStartDownload()
                                },
                                shape = RoundedCornerShape(50),
                                elevation = zeroButtonElevation(),
                                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 13.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.action_retry))
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                FilledTonalButton(
                                    onClick = {
                                        haptics.click()
                                        onOpenReleasePage()
                                    },
                                    shape = RoundedCornerShape(50),
                                    elevation = zeroButtonElevation(),
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.action_open_release_page))
                                }
                                TextButton(
                                    onClick = {
                                        haptics.collapse()
                                        onDismiss()
                                    },
                                ) {
                                    Text(stringResource(R.string.action_close))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UpdateModalHeader(
    state: UpdateUiState,
    info: UpdateInfo,
) {
    val isError = state is UpdateUiState.Failed
    val badgeBg = if (isError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer
    val badgeFg = if (isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer
    val icon = when (state) {
        is UpdateUiState.Failed -> Icons.Rounded.ErrorOutline
        is UpdateUiState.NeedsInstallPermission -> Icons.Rounded.Security
        is UpdateUiState.ReadyToInstall -> Icons.Rounded.InstallMobile
        else -> Icons.Rounded.SystemUpdate
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = badgeBg,
            contentColor = badgeFg,
            shadowElevation = 0.dp,
            tonalElevation = 0.dp,
            modifier = Modifier.size(48.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(24.dp))
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(R.string.update_available_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shadowElevation = 0.dp,
                    tonalElevation = 0.dp,
                ) {
                    Text(
                        text = "v${info.currentVersionName}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp),
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shadowElevation = 0.dp,
                    tonalElevation = 0.dp,
                ) {
                    Text(
                        text = "v${info.versionName}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
                if (info.apkSizeBytes > 0L) {
                    Text(
                        text = formatMegabytes(info.apkSizeBytes),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun ReleaseNotesCard(notes: String) {
    val display = notes.ifBlank { stringResource(R.string.update_default_notes) }
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shadowElevation = 0.dp,
        tonalElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 160.dp),
    ) {
        Text(
            text = display,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
        )
    }
}

private fun formatMegabytes(bytes: Long): String {
    val mb = bytes.toDouble() / (1024.0 * 1024.0)
    return String.format(Locale.US, "%.1f MB", mb)
}

private fun formatDownloadProgress(downloaded: Long, total: Long): String =
    if (total > 0L) {
        "${formatMegabytes(downloaded)} / ${formatMegabytes(total)}"
    } else {
        formatMegabytes(downloaded)
    }
