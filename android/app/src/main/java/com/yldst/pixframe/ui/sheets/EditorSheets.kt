package com.yldst.pixframe.ui.sheets

import android.os.Build
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import com.yldst.pixframe.BuildConfig
import com.yldst.pixframe.R
import com.yldst.pixframe.data.update.UpdateCheckFeedback
import com.yldst.pixframe.domain.AppSettings
import com.yldst.pixframe.domain.AppThemeMode
import com.yldst.pixframe.domain.ExportFormat
import com.yldst.pixframe.domain.FocalLengthMode
import com.yldst.pixframe.domain.MetadataPreset
import com.yldst.pixframe.domain.SupportedValues
import com.yldst.pixframe.domain.ThemeOption
import com.yldst.pixframe.engine.render.ThemeRegistry
import com.yldst.pixframe.ui.components.ConnectedToggleGroup
import com.yldst.pixframe.ui.components.ExpressiveColorRow
import com.yldst.pixframe.ui.components.ExpressiveNumberStepper
import com.yldst.pixframe.ui.components.ExpressiveSliderRow
import com.yldst.pixframe.ui.components.ExpressiveSwitchRow
import com.yldst.pixframe.ui.components.SectionCard
import com.yldst.pixframe.ui.components.ShadowlessDialog
import com.yldst.pixframe.ui.components.zeroButtonElevation
import com.yldst.pixframe.ui.haptics.LocalPixHaptics
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThemeOptionsSheetContent(
    settings: AppSettings,
    onSetOption: (String, String) -> Unit,
    onToggleThemeDarkMode: (Boolean) -> Unit,
    onReset: () -> Unit,
    embedded: Boolean = false,
) {
    val haptics = LocalPixHaptics.current
    val theme = remember(settings.selectedThemeId) { ThemeRegistry.findById(settings.selectedThemeId) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = if (embedded) 14.dp else 20.dp)
            .let { if (embedded) it else it.navigationBarsPadding() }
            .padding(bottom = if (embedded) 16.dp else 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = theme.id,
                style = if (embedded) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall,
            )
            if (theme.options.isNotEmpty()) {
                FilledTonalButton(
                    elevation = zeroButtonElevation(),
                    onClick = {
                        haptics.click()
                        onReset()
                    },
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.action_reset))
                }
            }
        }

        if (theme.supportsDarkMode) {
            SectionCard {
                ExpressiveSwitchRow(
                    label = stringResource(R.string.theme_dark_frame),
                    checked = settings.themeDarkMode,
                    onCheckedChange = onToggleThemeDarkMode,
                )
            }
        }

        if (theme.options.isEmpty()) {
            SectionCard {
                Text(
                    text = stringResource(R.string.theme_no_options),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            SectionCard {
                theme.options.forEach { option ->
                    val current = settings.themeOptions[option.id] ?: option.defaultValue
                    val label = optionDisplayName(option.id)
                    when (option) {
                        is ThemeOption.Toggle -> {
                            ExpressiveSwitchRow(
                                label = label,
                                checked = current.toBooleanStrictOrNull() ?: option.defaultBool,
                                onCheckedChange = { onSetOption(option.id, it.toString()) },
                            )
                        }

                        is ThemeOption.Color -> {
                            ExpressiveColorRow(
                                label = label,
                                value = current,
                                onValueChange = { onSetOption(option.id, it) },
                            )
                        }

                        is ThemeOption.Number -> {
                            val intVal = current.toFloatOrNull()?.roundToInt() ?: option.defaultInt
                            ExpressiveNumberStepper(
                                label = label,
                                value = intVal,
                                min = option.min,
                                max = option.max,
                                step = if (option.max <= 100) 2 else 25,
                                suffix = if (option.isPx) "px" else "",
                                onValueChange = { onSetOption(option.id, it.toString()) },
                            )
                        }

                        is ThemeOption.Slider -> {
                            val floatVal = current.toFloatOrNull() ?: option.defaultFloat
                            val formatted = if (option.step < 1f) {
                                String.format(Locale.US, "%.2f", floatVal)
                            } else {
                                floatVal.roundToInt().toString()
                            }
                            ExpressiveSliderRow(
                                label = label,
                                value = floatVal,
                                min = option.min,
                                max = option.max,
                                step = option.step,
                                valueLabel = formatted,
                                onValueChange = { onSetOption(option.id, it.toString()) },
                            )
                        }

                        is ThemeOption.Select -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(text = label, style = MaterialTheme.typography.bodyLarge)
                                if (option.options.size <= 3) {
                                    ConnectedToggleGroup(
                                        items = option.options.map { it to selectOptionDisplay(it) },
                                        selected = current,
                                        onSelect = { onSetOption(option.id, it) },
                                    )
                                } else {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        option.options.forEach { choice ->
                                            FilterChip(
                                                selected = current.equals(choice, ignoreCase = true),
                                                elevation = FilterChipDefaults.filterChipElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                                                onClick = {
                                                    haptics.click()
                                                    onSetOption(option.id, choice)
                                                },
                                                label = { Text(selectOptionDisplay(choice)) },
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        is ThemeOption.Text -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = current,
                                    onValueChange = { onSetOption(option.id, it) },
                                    label = { Text(label) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                if (option.isTemplate) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        SupportedValues.TEMPLATE_TAGS.forEach { tag ->
                                            val token = "{$tag}"
                                            AssistChip(
                                                elevation = AssistChipDefaults.assistChipElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                                                onClick = {
                                                    haptics.tick()
                                                    onSetOption(option.id, current + token)
                                                },
                                                label = { Text(tag, style = MaterialTheme.typography.labelSmall) },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DisplayExifSheetContent(
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onAddPreset: (MetadataPreset) -> Unit,
    onDeletePreset: (String) -> Unit,
    onSelectPreset: (String?) -> Unit,
    embedded: Boolean = false,
) {
    val haptics = LocalPixHaptics.current
    var showAddPreset by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = if (embedded) 14.dp else 20.dp)
            .let { if (embedded) it else it.navigationBarsPadding() }
            .padding(bottom = if (embedded) 16.dp else 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (!embedded) {
            Text(text = stringResource(R.string.sheet_exif_title), style = MaterialTheme.typography.headlineSmall)
        }

        SectionCard(title = stringResource(R.string.section_presets)) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = settings.activePresetId == null,
                    elevation = FilterChipDefaults.filterChipElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                    onClick = {
                        haptics.click()
                        onSelectPreset(null)
                    },
                    label = { Text(stringResource(R.string.preset_photo_original)) },
                )
                settings.presets.forEach { preset ->
                    FilterChip(
                        selected = settings.activePresetId == preset.id,
                        elevation = FilterChipDefaults.filterChipElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                        onClick = {
                            haptics.click()
                            onSelectPreset(preset.id)
                        },
                        label = { Text(preset.name) },
                        trailingIcon = {
                            IconButton(
                                onClick = {
                                    haptics.delete()
                                    onDeletePreset(preset.id)
                                },
                                modifier = Modifier.size(18.dp),
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        },
                    )
                }
                AssistChip(
                    elevation = AssistChipDefaults.assistChipElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                    onClick = {
                        haptics.expand()
                        showAddPreset = true
                    },
                    leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(stringResource(R.string.preset_add)) },
                )
            }
        }

        SectionCard(title = stringResource(R.string.section_camera_info)) {
            ExpressiveSwitchRow(
                label = stringResource(R.string.label_camera_maker),
                checked = settings.showCameraMaker,
                onCheckedChange = { v -> onUpdateSettings { it.copy(showCameraMaker = v) } },
            )
            ExpressiveSwitchRow(
                label = stringResource(R.string.label_camera_model),
                checked = settings.showCameraModel,
                onCheckedChange = { v -> onUpdateSettings { it.copy(showCameraModel = v) } },
            )
            ExpressiveSwitchRow(
                label = stringResource(R.string.label_lens_model),
                checked = settings.showLensModel,
                onCheckedChange = { v -> onUpdateSettings { it.copy(showLensModel = v) } },
            )
            OutlinedTextField(
                value = settings.overrideCameraMaker,
                onValueChange = { v -> onUpdateSettings { it.copy(overrideCameraMaker = v) } },
                label = { Text(stringResource(R.string.override_maker)) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = settings.overrideCameraModel,
                onValueChange = { v -> onUpdateSettings { it.copy(overrideCameraModel = v) } },
                label = { Text(stringResource(R.string.override_model)) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = settings.overrideLensModel,
                onValueChange = { v -> onUpdateSettings { it.copy(overrideLensModel = v) } },
                label = { Text(stringResource(R.string.override_lens)) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        SectionCard(title = stringResource(R.string.section_exposure)) {
            ConnectedToggleGroup(
                items = listOf(
                    FocalLengthMode.EQUIVALENT_35MM to stringResource(R.string.focal_35mm),
                    FocalLengthMode.ACTUAL to stringResource(R.string.focal_actual),
                    FocalLengthMode.CROP_FACTOR to stringResource(R.string.focal_crop),
                ),
                selected = settings.focalLengthMode,
                onSelect = { m -> onUpdateSettings { it.copy(focalLengthMode = m) } },
            )
            if (settings.focalLengthMode == FocalLengthMode.CROP_FACTOR) {
                ExpressiveSliderRow(
                    label = stringResource(R.string.label_crop_factor),
                    value = settings.focalLengthRatio.toFloat(),
                    min = 0.5f,
                    max = 3.0f,
                    step = 0.1f,
                    valueLabel = String.format(Locale.US, "%.1f×", settings.focalLengthRatio),
                    onValueChange = { v -> onUpdateSettings { it.copy(focalLengthRatio = v.toDouble()) } },
                )
            }
            ExpressiveSwitchRow(
                label = stringResource(R.string.label_hide_exposure),
                checked = settings.hideExposureMeter,
                onCheckedChange = { v -> onUpdateSettings { it.copy(hideExposureMeter = v) } },
            )
        }

        SectionCard(title = stringResource(R.string.section_date)) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SupportedValues.DATE_NOTATIONS.forEach { notation ->
                    val label = if (notation == "empty") stringResource(R.string.date_none) else notation
                    FilterChip(
                        selected = settings.dateNotation == notation,
                        elevation = FilterChipDefaults.filterChipElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                        onClick = {
                            haptics.click()
                            onUpdateSettings { it.copy(dateNotation = notation) }
                        },
                        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                    )
                }
            }
        }
    }

    if (showAddPreset) {
        AddPresetDialog(
            onDismiss = { showAddPreset = false },
            onConfirm = {
                onAddPreset(it)
                showAddPreset = false
            },
        )
    }
}

@Composable
private fun AddPresetDialog(
    onDismiss: () -> Unit,
    onConfirm: (MetadataPreset) -> Unit,
) {
    val haptics = LocalPixHaptics.current
    var name by remember { mutableStateOf("") }
    var make by remember { mutableStateOf("") }
    var model by remember { mutableStateOf("") }
    var lens by remember { mutableStateOf("") }
    var focal by remember { mutableStateOf("") }
    var fNumber by remember { mutableStateOf("") }
    var iso by remember { mutableStateOf("") }
    var shutter by remember { mutableStateOf("") }

    ShadowlessDialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.preset_add_title),
        actions = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
            Spacer(Modifier.width(8.dp))
            FilledTonalButton(
                enabled = name.isNotBlank() || model.isNotBlank(),
                elevation = zeroButtonElevation(),
                onClick = {
                    haptics.confirm()
                    onConfirm(
                        MetadataPreset(
                            id = "",
                            name = name.trim().ifBlank { model.trim() },
                            make = make.trim(),
                            model = model.trim(),
                            lensModel = lens.trim(),
                            focalLength = focal.trim(),
                            focalLengthIn35mm = focal.trim(),
                            fNumber = fNumber.trim(),
                            iso = iso.trim(),
                            exposureTime = shutter.trim(),
                        ),
                    )
                },
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
    ) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(stringResource(R.string.preset_name)) }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = make, onValueChange = { make = it }, label = { Text(stringResource(R.string.label_camera_maker)) }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = model, onValueChange = { model = it }, label = { Text(stringResource(R.string.label_camera_model)) }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = lens, onValueChange = { lens = it }, label = { Text(stringResource(R.string.label_lens_model)) }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = focal, onValueChange = { focal = it }, label = { Text("mm") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f))
                OutlinedTextField(value = fNumber, onValueChange = { fNumber = it }, label = { Text("F") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = iso, onValueChange = { iso = it }, label = { Text("ISO") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f))
                OutlinedTextField(value = shutter, onValueChange = { shutter = it }, label = { Text("s") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExportSettingsSheetContent(
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    embedded: Boolean = false,
) {
    val haptics = LocalPixHaptics.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = if (embedded) 14.dp else 20.dp)
            .let { if (embedded) it else it.navigationBarsPadding() }
            .padding(bottom = if (embedded) 16.dp else 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (!embedded) {
            Text(text = stringResource(R.string.sheet_export_title), style = MaterialTheme.typography.headlineSmall)
        }

        SectionCard(title = stringResource(R.string.section_format)) {
            ConnectedToggleGroup(
                items = listOf(ExportFormat.JPEG to "JPEG", ExportFormat.PNG to "PNG"),
                selected = settings.exportFormat,
                onSelect = { f -> onUpdateSettings { it.copy(exportFormat = f) } },
            )
            if (settings.exportFormat == ExportFormat.JPEG) {
                ExpressiveSliderRow(
                    label = stringResource(R.string.label_quality),
                    value = settings.jpegQuality.toFloat(),
                    min = 10f,
                    max = 100f,
                    step = 5f,
                    valueLabel = "${settings.jpegQuality}%",
                    onValueChange = { v -> onUpdateSettings { it.copy(jpegQuality = v.roundToInt()) } },
                )
            }
            ExpressiveSwitchRow(
                label = stringResource(R.string.label_keep_exif),
                checked = settings.maintainExif,
                onCheckedChange = { v -> onUpdateSettings { it.copy(maintainExif = v) } },
            )
        }

        SectionCard(title = stringResource(R.string.section_frame_size)) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SupportedValues.ASPECT_RATIOS.forEach { r ->
                    FilterChip(
                        selected = settings.aspectRatio == r,
                        elevation = FilterChipDefaults.filterChipElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                        onClick = {
                            haptics.click()
                            onUpdateSettings { it.copy(aspectRatio = r) }
                        },
                        label = { Text(if (r == "free") stringResource(R.string.ratio_original) else r) },
                    )
                }
            }
            if (settings.aspectRatio != "free") {
                ExpressiveSwitchRow(
                    label = stringResource(R.string.label_crop_to_fill),
                    checked = settings.cropToFill,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(cropToFill = v) } },
                )
            }
            ExpressiveSwitchRow(
                label = stringResource(R.string.label_fixed_width),
                checked = settings.enableFixedWidth,
                onCheckedChange = { v -> onUpdateSettings { it.copy(enableFixedWidth = v) } },
            )
            if (settings.enableFixedWidth) {
                ConnectedToggleGroup(
                    items = SupportedValues.WIDTH_PRESETS.map { it to it.toString() },
                    selected = settings.fixedImageWidth,
                    onSelect = { w -> onUpdateSettings { it.copy(fixedImageWidth = w) } },
                )
                ExpressiveNumberStepper(
                    label = stringResource(R.string.label_long_edge),
                    value = settings.fixedImageWidth,
                    min = 100,
                    max = 4096,
                    step = 100,
                    suffix = "px",
                    onValueChange = { w -> onUpdateSettings { it.copy(fixedImageWidth = w) } },
                )
            }
        }

        SectionCard(title = stringResource(R.string.section_watermark)) {
            ExpressiveSwitchRow(
                label = stringResource(R.string.label_watermark),
                checked = settings.enableWatermark,
                onCheckedChange = { v -> onUpdateSettings { it.copy(enableWatermark = v) } },
            )
            if (settings.enableWatermark) {
                OutlinedTextField(
                    value = settings.watermarkText,
                    onValueChange = { v -> onUpdateSettings { it.copy(watermarkText = v) } },
                    label = { Text(stringResource(R.string.label_watermark_text)) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppSettingsSheetContent(
    settings: AppSettings,
    isCheckingUpdate: Boolean,
    updateCheckFeedback: UpdateCheckFeedback?,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onCheckForUpdates: () -> Unit,
    embedded: Boolean = false,
) {
    val haptics = LocalPixHaptics.current
    val languages = listOf(
        "" to stringResource(R.string.lang_system),
        "ko" to "한국어",
        "en" to "English",
        "ja" to "日本語",
        "zh-CN" to "简体中文",
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = if (embedded) 14.dp else 20.dp)
            .let { if (embedded) it else it.navigationBarsPadding() }
            .padding(bottom = if (embedded) 16.dp else 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (!embedded) {
            Text(text = stringResource(R.string.sheet_app_settings_title), style = MaterialTheme.typography.headlineSmall)
        }

        SectionCard(title = stringResource(R.string.section_appearance)) {
            ConnectedToggleGroup(
                items = listOf(
                    AppThemeMode.SYSTEM to stringResource(R.string.theme_system),
                    AppThemeMode.LIGHT to stringResource(R.string.theme_light),
                    AppThemeMode.DARK to stringResource(R.string.theme_dark),
                ),
                selected = settings.themeMode,
                onSelect = { m -> onUpdateSettings { it.copy(themeMode = m) } },
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                ExpressiveSwitchRow(
                    label = stringResource(R.string.label_dynamic_color),
                    checked = settings.useDynamicColor,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(useDynamicColor = v) } },
                )
            }
            ExpressiveSwitchRow(
                label = stringResource(R.string.label_haptics),
                checked = settings.enableHaptics,
                onCheckedChange = { v ->
                    onUpdateSettings { it.copy(enableHaptics = v) }
                    if (v) {
                        haptics.enabled = true
                        haptics.confirm()
                    }
                },
            )
        }

        SectionCard(title = stringResource(R.string.section_language)) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                languages.forEach { (tag, name) ->
                    FilterChip(
                        selected = settings.languageTag == tag,
                        elevation = FilterChipDefaults.filterChipElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                        onClick = {
                            haptics.click()
                            onUpdateSettings { it.copy(languageTag = tag) }
                            val locales = if (tag.isEmpty()) {
                                LocaleListCompat.getEmptyLocaleList()
                            } else {
                                LocaleListCompat.forLanguageTags(tag)
                            }
                            AppCompatDelegate.setApplicationLocales(locales)
                        },
                        label = { Text(name) },
                    )
                }
            }
        }

        SectionCard(title = stringResource(R.string.section_updates)) {
            ExpressiveSwitchRow(
                label = stringResource(R.string.label_auto_check_updates),
                checked = settings.autoCheckUpdates,
                onCheckedChange = { v -> onUpdateSettings { it.copy(autoCheckUpdates = v) } },
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Pixframe v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FilledTonalButton(
                    onClick = {
                        haptics.click()
                        onCheckForUpdates()
                    },
                    enabled = !isCheckingUpdate,
                    shape = RoundedCornerShape(50),
                    elevation = zeroButtonElevation(),
                ) {
                    if (isCheckingUpdate) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.update_checking))
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.action_check_updates))
                    }
                }
            }
            when (updateCheckFeedback) {
                UpdateCheckFeedback.UP_TO_DATE -> Text(
                    text = stringResource(R.string.update_up_to_date, BuildConfig.VERSION_NAME),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )

                UpdateCheckFeedback.FAILED -> Text(
                    text = stringResource(R.string.update_check_failed),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )

                null -> Unit
            }
        }
        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun optionDisplayName(id: String): String = when (id) {
    "BACKGROUND_COLOR" -> stringResource(R.string.opt_background_color)
    "TEXT_COLOR" -> stringResource(R.string.opt_text_color)
    "TEXT_ALPHA" -> stringResource(R.string.opt_text_alpha)
    "TEXT_ALIGN" -> stringResource(R.string.opt_text_align)
    "PADDING_INSIDE" -> stringResource(R.string.opt_padding_inside)
    "PADDING_TOP" -> stringResource(R.string.opt_padding_top)
    "PADDING_BOTTOM" -> stringResource(R.string.opt_padding_bottom)
    "PADDING_LEFT" -> stringResource(R.string.opt_padding_left)
    "PADDING_RIGHT" -> stringResource(R.string.opt_padding_right)
    "FONT_STYLE" -> stringResource(R.string.opt_font_style)
    "FONT_WEIGHT" -> stringResource(R.string.opt_font_weight)
    "FONT_SIZE" -> stringResource(R.string.opt_font_size)
    "FONT_FAMILY" -> stringResource(R.string.opt_font_family)
    "SECONDARY_TEXT_FONT_WEIGHT" -> stringResource(R.string.opt_secondary_weight)
    "DARK_MODE" -> stringResource(R.string.theme_dark_frame)
    "COMPACT" -> stringResource(R.string.opt_compact)
    "ARTIST" -> stringResource(R.string.opt_artist)
    "LABEL" -> stringResource(R.string.opt_label)
    "TOP_LABEL" -> stringResource(R.string.opt_top_label)
    "DIVIDER" -> stringResource(R.string.opt_divider)
    "HIDE_TEXT" -> stringResource(R.string.opt_hide_text)
    "SHADOW_SIZE" -> stringResource(R.string.opt_shadow_size)
    else -> id.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }
}

@Composable
private fun selectOptionDisplay(value: String): String = when (value.lowercase()) {
    "left" -> stringResource(R.string.align_left)
    "center" -> stringResource(R.string.align_center)
    "right" -> stringResource(R.string.align_right)
    "normal" -> stringResource(R.string.style_normal)
    "italic" -> stringResource(R.string.style_italic)
    else -> value
}
