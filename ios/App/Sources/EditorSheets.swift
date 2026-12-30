import SwiftUI
import PixframeKit

struct EditorSheetHost: View {
    @ObservedObject var store: PixframeStore
    let tab: EditorInspectorTab
    @Environment(\.dismiss) private var dismiss

    private var title: String {
        switch tab {
        case .frame: return store.activeTheme.id
        case .exif: return store.strings.sheetExifTitle
        case .export: return store.strings.sheetExportTitle
        case .settings: return store.strings.sheetAppSettingsTitle
        }
    }

    var body: some View {
        NavigationStack {
            Group {
                switch tab {
                case .frame:
                    FrameOptionsFormContent(store: store)
                case .exif:
                    ExifSettingsFormContent(store: store)
                case .export:
                    ExportSettingsFormContent(store: store)
                case .settings:
                    AppSettingsFormContent(store: store)
                }
            }
            .navigationTitle(title)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                if tab == .frame {
                    ToolbarItem(placement: .topBarLeading) {
                        Button(store.strings.actionReset) {
                            store.resetThemeOptions(themeId: store.activeTheme.id)
                        }
                    }
                }
                ToolbarItem(placement: .topBarTrailing) {
                    Button {
                        store.haptic("collapse")
                        dismiss()
                    } label: {
                        Image(systemName: "xmark")
                            .font(.system(size: 14, weight: .semibold))
                    }
                    .accessibilityLabel(store.strings.actionClose)
                }
            }
        }
        .tint(store.accentColor)
    }
}

struct FrameOptionsFormContent: View {
    @ObservedObject var store: PixframeStore

    var body: some View {
        let theme = store.activeTheme
        Form {
            if theme.supportsDarkMode {
                Section {
                    Toggle(store.strings.themeDarkFrame, isOn: Binding(
                        get: { store.settings.themeDarkMode },
                        set: { next in
                            store.haptic("tick")
                            store.updateSettings { $0.themeDarkMode = next }
                        }
                    ))
                }
            }

            let visibleOptions = theme.supportsDarkMode
                ? theme.options.filter { $0.id != "DARK_MODE" }
                : theme.options

            if visibleOptions.isEmpty {
                Section {
                    Text(store.strings.themeNoOptions)
                        .foregroundStyle(.secondary)
                }
            } else {
                Section {
                    ForEach(visibleOptions, id: \.id) { option in
                        ThemeOptionRow(store: store, themeId: theme.id, option: option)
                    }
                }
            }
        }
        .pixSoftScrollEdge()
    }
}

private struct ThemeOptionRow: View {
    @ObservedObject var store: PixframeStore
    let themeId: String
    let option: ThemeOption

    var body: some View {
        let label = store.strings.optionName(option.id)
        let current = store.themeOptionValue(themeId: themeId, option: option)

        if let toggleOpt = option as? ThemeOptionToggle {
            let isOn = (current.lowercased() == "true") || (current.isEmpty && toggleOpt.defaultBool)
            Toggle(label, isOn: Binding(
                get: { isOn },
                set: { next in
                    store.haptic("tick")
                    store.setThemeOption(themeId: themeId, optionId: option.id, value: next ? "true" : "false")
                }
            ))
        } else if let numOpt = option as? ThemeOptionNumber {
            let value = Int(current) ?? Int(numOpt.defaultInt)
            let step = numOpt.isPx ? 25 : 1
            Stepper(value: Binding(
                get: { value },
                set: { next in
                    store.haptic("tick")
                    store.setThemeOption(themeId: themeId, optionId: option.id, value: "\(next)")
                }
            ), in: Int(numOpt.min)...Int(numOpt.max), step: step) {
                HStack {
                    Text(label)
                    Spacer()
                    Text(numOpt.isPx ? "\(value) px" : "\(value)")
                        .foregroundStyle(.secondary)
                        .monospacedDigit()
                }
            }
        } else if let sliderOpt = option as? ThemeOptionSlider {
            let value = Double(current) ?? Double(sliderOpt.defaultFloat)
            VStack(alignment: .leading, spacing: 6) {
                HStack {
                    Text(label)
                    Spacer()
                    Text(sliderOpt.step < 1 ? String(format: "%.2f", value) : "\(Int(value.rounded()))")
                        .foregroundStyle(.secondary)
                        .monospacedDigit()
                }
                Slider(
                    value: Binding(
                        get: { value },
                        set: { next in
                            store.setThemeOption(themeId: themeId, optionId: option.id, value: sliderOpt.step < 1 ? String(format: "%.2f", next) : "\(Int(next.rounded()))")
                        }
                    ),
                    in: Double(sliderOpt.min)...Double(sliderOpt.max),
                    step: Double(sliderOpt.step)
                )
            }
        } else if let selectOpt = option as? ThemeOptionSelect {
            Picker(label, selection: Binding(
                get: { current },
                set: { next in
                    store.haptic("tick")
                    store.setThemeOption(themeId: themeId, optionId: option.id, value: next)
                }
            )) {
                ForEach(selectOpt.options, id: \.self) { opt in
                    Text(localizedSelectOption(opt)).tag(opt)
                }
            }
        } else if option is ThemeOptionColor {
            VStack(alignment: .leading, spacing: 10) {
                HStack {
                    Text(label)
                    Spacer()
                    Text(current)
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 10) {
                        ForEach(store.colorPresets, id: \.self) { hex in
                            let selected = current.lowercased() == hex.lowercased()
                            Button {
                                store.haptic("tick")
                                store.setThemeOption(themeId: themeId, optionId: option.id, value: hex)
                            } label: {
                                Circle()
                                    .fill(Color(hex: hex))
                                    .frame(width: 28, height: 28)
                                    .overlay {
                                        Circle().strokeBorder(Color.primary.opacity(0.22), lineWidth: 1)
                                    }
                                    .overlay {
                                        if selected {
                                            Image(systemName: "checkmark")
                                                .font(.system(size: 12, weight: .bold))
                                                .foregroundStyle(hex.lowercased() == "#ffffff" || hex.lowercased() == "#f4f4f5" ? Color.black : Color.white)
                                        }
                                    }
                            }
                            .buttonStyle(.plain)
                        }
                    }
                }
            }
            .padding(.vertical, 4)
        } else if let textOpt = option as? ThemeOptionText {
            VStack(alignment: .leading, spacing: 8) {
                Text(label)
                    .font(.subheadline)
                    .foregroundStyle(.secondary)
                TextField(textOpt.defaultValue, text: Binding(
                    get: { current },
                    set: { next in
                        store.setThemeOption(themeId: themeId, optionId: option.id, value: next)
                    }
                ))
                .textFieldStyle(.roundedBorder)

                if textOpt.isTemplate {
                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack(spacing: 6) {
                            ForEach(store.templateTags, id: \.self) { tag in
                                let token = "{\(tag)}"
                                let active = current.contains(token)
                                Button {
                                    store.haptic("tick")
                                    let updated = active ? current.replacingOccurrences(of: token, with: "") : current + token
                                    store.setThemeOption(themeId: themeId, optionId: option.id, value: updated)
                                } label: {
                                    Text(tag)
                                        .font(.caption.weight(.semibold))
                                        .padding(.horizontal, 10)
                                        .padding(.vertical, 5)
                                        .background(active ? store.accentColor : Color(.tertiarySystemFill), in: Capsule())
                                        .foregroundStyle(active ? .white : .primary)
                                }
                                .buttonStyle(.plain)
                            }
                        }
                    }
                }
            }
            .padding(.vertical, 2)
        }
    }

    private func localizedSelectOption(_ value: String) -> String {
        switch value {
        case "left": return store.strings.alignLeft
        case "center": return store.strings.alignCenter
        case "right": return store.strings.alignRight
        case "normal": return store.strings.styleNormal
        case "italic": return store.strings.styleItalic
        default: return value
        }
    }
}

struct ExifSettingsFormContent: View {
    @ObservedObject var store: PixframeStore
    @State private var showAddPreset = false
    @State private var draftName = ""
    @State private var draftMake = ""
    @State private var draftModel = ""
    @State private var draftLens = ""

    var body: some View {
        Form {
            Section(store.strings.sectionPresets) {
                Button {
                    store.haptic("tick")
                    store.updateSettings { $0.activePresetId = nil }
                } label: {
                    HStack {
                        Text(store.strings.presetPhotoOriginal)
                            .foregroundStyle(.primary)
                        Spacer()
                        if store.settings.activePresetId == nil {
                            Image(systemName: "checkmark")
                                .foregroundStyle(store.accentColor)
                        }
                    }
                }

                ForEach(store.settings.presets) { preset in
                    Button {
                        store.haptic("tick")
                        store.updateSettings { $0.activePresetId = preset.id }
                    } label: {
                        HStack {
                            VStack(alignment: .leading, spacing: 2) {
                                Text(preset.name)
                                    .foregroundStyle(.primary)
                                let detail = [preset.make, preset.model, preset.lensModel].filter { !$0.isEmpty }.joined(separator: " ")
                                if !detail.isEmpty {
                                    Text(detail)
                                        .font(.caption)
                                        .foregroundStyle(.secondary)
                                }
                            }
                            Spacer()
                            if store.settings.activePresetId == preset.id {
                                Image(systemName: "checkmark")
                                    .foregroundStyle(store.accentColor)
                            }
                        }
                    }
                    .swipeActions {
                        Button(role: .destructive) {
                            store.deletePreset(id: preset.id)
                        } label: {
                            Label(store.strings.actionRemovePhoto, systemImage: "trash")
                        }
                    }
                }

                Button {
                    draftName = ""
                    draftMake = store.selectedPhoto?.exif.make ?? ""
                    draftModel = store.selectedPhoto?.exif.model ?? ""
                    draftLens = store.selectedPhoto?.exif.lensModel ?? ""
                    showAddPreset = true
                } label: {
                    Label(store.strings.presetAdd, systemImage: "plus.circle")
                }
            }

            Section(store.strings.sectionCameraInfo) {
                Toggle(store.strings.labelCameraMaker, isOn: Binding(
                    get: { store.settings.showCameraMaker },
                    set: { v in store.haptic("tick"); store.updateSettings { $0.showCameraMaker = v } }
                ))
                TextField(store.strings.overrideMaker, text: Binding(
                    get: { store.settings.overrideCameraMaker },
                    set: { v in store.updateSettings { $0.overrideCameraMaker = v } }
                ))

                Toggle(store.strings.labelCameraModel, isOn: Binding(
                    get: { store.settings.showCameraModel },
                    set: { v in store.haptic("tick"); store.updateSettings { $0.showCameraModel = v } }
                ))
                TextField(store.strings.overrideModel, text: Binding(
                    get: { store.settings.overrideCameraModel },
                    set: { v in store.updateSettings { $0.overrideCameraModel = v } }
                ))

                Toggle(store.strings.labelLensModel, isOn: Binding(
                    get: { store.settings.showLensModel },
                    set: { v in store.haptic("tick"); store.updateSettings { $0.showLensModel = v } }
                ))
                TextField(store.strings.overrideLens, text: Binding(
                    get: { store.settings.overrideLensModel },
                    set: { v in store.updateSettings { $0.overrideLensModel = v } }
                ))
            }

            Section(store.strings.sectionExposure) {
                Picker("", selection: Binding(
                    get: { store.settings.focalLengthMode },
                    set: { v in store.haptic("tick"); store.updateSettings { $0.focalLengthMode = v } }
                )) {
                    Text(store.strings.focal35mm).tag("EQUIVALENT_35MM")
                    Text(store.strings.focalActual).tag("ACTUAL")
                    Text(store.strings.focalCrop).tag("CROP_FACTOR")
                }
                .pickerStyle(.segmented)

                if store.settings.focalLengthMode == "CROP_FACTOR" {
                    Stepper(value: Binding(
                        get: { store.settings.focalLengthRatio },
                        set: { v in store.haptic("tick"); store.updateSettings { $0.focalLengthRatio = v } }
                    ), in: 0.5...4.0, step: 0.1) {
                        HStack {
                            Text(store.strings.labelCropFactor)
                            Spacer()
                            Text(String(format: "%.1fx", store.settings.focalLengthRatio))
                                .foregroundStyle(.secondary)
                        }
                    }
                }

                Toggle(store.strings.labelHideExposure, isOn: Binding(
                    get: { store.settings.hideExposureMeter },
                    set: { v in store.haptic("tick"); store.updateSettings { $0.hideExposureMeter = v } }
                ))
            }

            Section(store.strings.sectionDate) {
                Picker(store.strings.sectionDate, selection: Binding(
                    get: { store.settings.dateNotation },
                    set: { v in store.haptic("tick"); store.updateSettings { $0.dateNotation = v } }
                )) {
                    ForEach(store.dateNotations, id: \.self) { notation in
                        Text(notation == "empty" ? store.strings.dateNone : notation).tag(notation)
                    }
                }
            }
        }
        .pixSoftScrollEdge()
        .sheet(isPresented: $showAddPreset) {
            NavigationStack {
                Form {
                    TextField(store.strings.presetName, text: $draftName)
                    TextField(store.strings.labelCameraMaker, text: $draftMake)
                    TextField(store.strings.labelCameraModel, text: $draftModel)
                    TextField(store.strings.labelLensModel, text: $draftLens)
                }
                .navigationTitle(store.strings.presetAddTitle)
                .navigationBarTitleDisplayMode(.inline)
                .toolbar {
                    ToolbarItem(placement: .cancellationAction) {
                        Button(store.strings.actionCancel) { showAddPreset = false }
                    }
                    ToolbarItem(placement: .confirmationAction) {
                        Button(store.strings.actionSave) {
                            let name = draftName.trimmingCharacters(in: .whitespacesAndNewlines)
                            let resolvedName = name.isEmpty ? (draftModel.isEmpty ? "Preset" : draftModel) : name
                            store.addPreset(SwiftMetadataPreset(
                                id: UUID().uuidString,
                                name: resolvedName,
                                make: draftMake,
                                model: draftModel,
                                lensModel: draftLens
                            ))
                            showAddPreset = false
                        }
                    }
                }
            }
            .presentationDetents([.medium])
        }
    }
}

struct ExportSettingsFormContent: View {
    @ObservedObject var store: PixframeStore

    var body: some View {
        Form {
            Section(store.strings.sectionFormat) {
                Picker(store.strings.sectionFormat, selection: Binding(
                    get: { store.settings.exportFormat },
                    set: { v in store.haptic("tick"); store.updateSettings({ $0.exportFormat = v }, rerenderPreview: false) }
                )) {
                    Text("JPEG").tag("JPEG")
                    Text("PNG").tag("PNG")
                }
                .pickerStyle(.segmented)

                if store.settings.exportFormat == "JPEG" {
                    VStack(alignment: .leading, spacing: 6) {
                        HStack {
                            Text(store.strings.labelQuality)
                            Spacer()
                            Text("\(store.settings.jpegQuality)%")
                                .foregroundStyle(.secondary)
                                .monospacedDigit()
                        }
                        Slider(
                            value: Binding(
                                get: { Double(store.settings.jpegQuality) },
                                set: { v in store.updateSettings({ $0.jpegQuality = Int(v.rounded()) }, rerenderPreview: false) }
                            ),
                            in: 60...100,
                            step: 1
                        )
                    }
                }

                Toggle(store.strings.labelKeepExif, isOn: Binding(
                    get: { store.settings.maintainExif },
                    set: { v in store.haptic("tick"); store.updateSettings({ $0.maintainExif = v }, rerenderPreview: false) }
                ))
            }

            Section(store.strings.sectionFrameSize) {
                Picker(store.strings.sectionFrameSize, selection: Binding(
                    get: { store.settings.aspectRatio },
                    set: { v in store.haptic("tick"); store.updateSettings { $0.aspectRatio = v } }
                )) {
                    ForEach(store.aspectRatios, id: \.self) { ratio in
                        Text(ratio == "free" ? store.strings.ratioOriginal : ratio).tag(ratio)
                    }
                }

                if store.settings.aspectRatio != "free" {
                    Toggle(store.strings.labelCropToFill, isOn: Binding(
                        get: { store.settings.cropToFill },
                        set: { v in store.haptic("tick"); store.updateSettings { $0.cropToFill = v } }
                    ))
                }

                Toggle(store.strings.labelFixedWidth, isOn: Binding(
                    get: { store.settings.enableFixedWidth },
                    set: { v in store.haptic("tick"); store.updateSettings({ $0.enableFixedWidth = v }, rerenderPreview: false) }
                ))

                if store.settings.enableFixedWidth {
                    Picker(store.strings.labelLongEdge, selection: Binding(
                        get: { store.settings.fixedImageWidth },
                        set: { v in store.haptic("tick"); store.updateSettings({ $0.fixedImageWidth = v }, rerenderPreview: false) }
                    )) {
                        ForEach(store.widthPresets, id: \.self) { px in
                            Text("\(px) px").tag(px)
                        }
                    }
                    .pickerStyle(.segmented)
                }
            }

            Section(store.strings.sectionWatermark) {
                Toggle(store.strings.labelWatermark, isOn: Binding(
                    get: { store.settings.enableWatermark },
                    set: { v in store.haptic("tick"); store.updateSettings { $0.enableWatermark = v } }
                ))
                if store.settings.enableWatermark {
                    TextField(store.strings.labelWatermarkText, text: Binding(
                        get: { store.settings.watermarkText },
                        set: { v in store.updateSettings { $0.watermarkText = v } }
                    ))
                }
            }
        }
        .pixSoftScrollEdge()
    }
}

struct AppSettingsFormContent: View {
    @ObservedObject var store: PixframeStore

    var body: some View {
        Form {
            Section(store.strings.sectionAppearance) {
                Picker("", selection: Binding(
                    get: { store.settings.themeMode },
                    set: { v in store.haptic("tick"); store.updateSettings({ $0.themeMode = v }, rerenderPreview: false) }
                )) {
                    Text(store.strings.themeSystem).tag("SYSTEM")
                    Text(store.strings.themeLight).tag("LIGHT")
                    Text(store.strings.themeDark).tag("DARK")
                }
                .pickerStyle(.segmented)

                VStack(alignment: .leading, spacing: 10) {
                    Text(store.strings.sectionAccent)
                        .font(.subheadline)
                        .foregroundStyle(.secondary)
                    HStack(spacing: 14) {
                        ForEach(PixAccent.allCases) { accent in
                            let selected = store.settings.accent == accent.rawValue
                            Button {
                                store.haptic("tick")
                                store.updateSettings({ $0.accent = accent.rawValue }, rerenderPreview: false)
                            } label: {
                                Circle()
                                    .fill(accent.color)
                                    .frame(width: 32, height: 32)
                                    .overlay {
                                        if selected {
                                            Image(systemName: "checkmark")
                                                .font(.system(size: 13, weight: .bold))
                                                .foregroundStyle(.white)
                                        }
                                    }
                            }
                            .buttonStyle(.plain)
                        }
                    }
                }
                .padding(.vertical, 4)

                Toggle(store.strings.labelHaptics, isOn: Binding(
                    get: { store.settings.enableHaptics },
                    set: { v in
                        store.updateSettings({ $0.enableHaptics = v }, rerenderPreview: false)
                        if v { store.haptic("tick") }
                    }
                ))
            }

            Section(store.strings.sectionLanguage) {
                Picker(store.strings.sectionLanguage, selection: Binding(
                    get: { store.settings.languageTag },
                    set: { v in store.haptic("tick"); store.updateSettings({ $0.languageTag = v }, rerenderPreview: false) }
                )) {
                    Text(store.strings.langSystem).tag("")
                    Text("한국어").tag("ko")
                    Text("English").tag("en")
                    Text("日本語").tag("ja")
                    Text("简体中文").tag("zh-CN")
                }
            }

            Section(store.strings.sectionUpdates) {
                Toggle(store.strings.labelAutoCheckUpdates, isOn: Binding(
                    get: { store.settings.autoCheckUpdates },
                    set: { v in store.haptic("tick"); store.updateSettings({ $0.autoCheckUpdates = v }, rerenderPreview: false) }
                ))

                HStack {
                    Text("Pixframe v\(store.appVersionName)")
                        .foregroundStyle(.secondary)
                    Spacer()
                    Button {
                        store.haptic("click")
                        store.checkForUpdates(manual: true)
                    } label: {
                        if store.isCheckingUpdate {
                            HStack(spacing: 6) {
                                ProgressView().controlSize(.small)
                                Text(store.strings.updateChecking)
                            }
                        } else {
                            Label(store.strings.actionCheckUpdates, systemImage: "arrow.down.circle")
                        }
                    }
                    .disabled(store.isCheckingUpdate)
                }

                if let feedback = store.updateFeedback {
                    switch feedback {
                    case .upToDate(let ver):
                        Text(store.strings.updateUpToDate(ver))
                            .font(.footnote)
                            .foregroundStyle(.secondary)
                    case .failed:
                        Text(store.strings.updateCheckFailed)
                            .font(.footnote)
                            .foregroundStyle(.red)
                    }
                }
            }
        }
        .pixSoftScrollEdge()
    }
}
