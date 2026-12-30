import SwiftUI
import UIKit
import PixframeKit

struct SwiftMetadataPreset: Codable, Equatable, Identifiable {
    var id: String
    var name: String
    var make: String = ""
    var model: String = ""
    var lensModel: String = ""
    var focalLength: String = ""
    var focalLengthIn35mm: String = ""
    var fNumber: String = ""
    var iso: String = ""
    var exposureTime: String = ""
    var takenAt: String = ""
}

struct SwiftAppSettings: Codable, Equatable {
    var themeMode: String = "SYSTEM"
    var accent: String = "COBALT"
    var enableHaptics: Bool = true
    var autoCheckUpdates: Bool = true
    var languageTag: String = ""
    var selectedThemeId: String = "Strap"
    var themeDarkMode: Bool = false
    var exportFormat: String = "JPEG"
    var jpegQuality: Int = 95
    var maintainExif: Bool = true
    var enableFixedWidth: Bool = false
    var fixedImageWidth: Int = 1920
    var aspectRatio: String = "free"
    var cropToFill: Bool = true
    var showCameraMaker: Bool = true
    var showCameraModel: Bool = true
    var showLensModel: Bool = true
    var overrideCameraMaker: String = ""
    var overrideCameraModel: String = ""
    var overrideLensModel: String = ""
    var focalLengthMode: String = "EQUIVALENT_35MM"
    var focalLengthRatio: Double = 1.0
    var hideExposureMeter: Bool = false
    var dateNotation: String = "2001/01/01 01:01:01"
    var enableWatermark: Bool = false
    var watermarkText: String = ""
    var activePresetId: String? = nil
    var presets: [SwiftMetadataPreset] = []
    var themeOptions: [String: String] = [:]

    init() {}

    init(from decoder: Decoder) throws {
        let c = try decoder.container(keyedBy: CodingKeys.self)
        themeMode = try c.decodeIfPresent(String.self, forKey: .themeMode) ?? "SYSTEM"
        accent = try c.decodeIfPresent(String.self, forKey: .accent) ?? "COBALT"
        enableHaptics = try c.decodeIfPresent(Bool.self, forKey: .enableHaptics) ?? true
        autoCheckUpdates = try c.decodeIfPresent(Bool.self, forKey: .autoCheckUpdates) ?? true
        languageTag = try c.decodeIfPresent(String.self, forKey: .languageTag) ?? ""
        selectedThemeId = try c.decodeIfPresent(String.self, forKey: .selectedThemeId) ?? "Strap"
        themeDarkMode = try c.decodeIfPresent(Bool.self, forKey: .themeDarkMode) ?? false
        exportFormat = try c.decodeIfPresent(String.self, forKey: .exportFormat) ?? "JPEG"
        jpegQuality = try c.decodeIfPresent(Int.self, forKey: .jpegQuality) ?? 95
        maintainExif = try c.decodeIfPresent(Bool.self, forKey: .maintainExif) ?? true
        enableFixedWidth = try c.decodeIfPresent(Bool.self, forKey: .enableFixedWidth) ?? false
        fixedImageWidth = try c.decodeIfPresent(Int.self, forKey: .fixedImageWidth) ?? 1920
        aspectRatio = try c.decodeIfPresent(String.self, forKey: .aspectRatio) ?? "free"
        cropToFill = try c.decodeIfPresent(Bool.self, forKey: .cropToFill) ?? true
        showCameraMaker = try c.decodeIfPresent(Bool.self, forKey: .showCameraMaker) ?? true
        showCameraModel = try c.decodeIfPresent(Bool.self, forKey: .showCameraModel) ?? true
        showLensModel = try c.decodeIfPresent(Bool.self, forKey: .showLensModel) ?? true
        overrideCameraMaker = try c.decodeIfPresent(String.self, forKey: .overrideCameraMaker) ?? ""
        overrideCameraModel = try c.decodeIfPresent(String.self, forKey: .overrideCameraModel) ?? ""
        overrideLensModel = try c.decodeIfPresent(String.self, forKey: .overrideLensModel) ?? ""
        focalLengthMode = try c.decodeIfPresent(String.self, forKey: .focalLengthMode) ?? "EQUIVALENT_35MM"
        focalLengthRatio = try c.decodeIfPresent(Double.self, forKey: .focalLengthRatio) ?? 1.0
        hideExposureMeter = try c.decodeIfPresent(Bool.self, forKey: .hideExposureMeter) ?? false
        dateNotation = try c.decodeIfPresent(String.self, forKey: .dateNotation) ?? "2001/01/01 01:01:01"
        enableWatermark = try c.decodeIfPresent(Bool.self, forKey: .enableWatermark) ?? false
        watermarkText = try c.decodeIfPresent(String.self, forKey: .watermarkText) ?? ""
        activePresetId = try c.decodeIfPresent(String.self, forKey: .activePresetId)
        presets = try c.decodeIfPresent([SwiftMetadataPreset].self, forKey: .presets) ?? []
        themeOptions = try c.decodeIfPresent([String: String].self, forKey: .themeOptions) ?? [:]
    }
}

struct SwiftCollageSettings: Codable, Equatable {
    var backgroundColor: String = "#ffffff"
    var ratio: String = "4:5"
    var rows: Int = 2
    var columns: Int = 2
    var paddingTop: Int = 100
    var paddingBottom: Int = 100
    var paddingLeft: Int = 100
    var paddingRight: Int = 100
    var spacing: Int = 50

    init() {}

    init(from decoder: Decoder) throws {
        let c = try decoder.container(keyedBy: CodingKeys.self)
        backgroundColor = try c.decodeIfPresent(String.self, forKey: .backgroundColor) ?? "#ffffff"
        ratio = try c.decodeIfPresent(String.self, forKey: .ratio) ?? "4:5"
        rows = try c.decodeIfPresent(Int.self, forKey: .rows) ?? 2
        columns = try c.decodeIfPresent(Int.self, forKey: .columns) ?? 2
        paddingTop = try c.decodeIfPresent(Int.self, forKey: .paddingTop) ?? 100
        paddingBottom = try c.decodeIfPresent(Int.self, forKey: .paddingBottom) ?? 100
        paddingLeft = try c.decodeIfPresent(Int.self, forKey: .paddingLeft) ?? 100
        paddingRight = try c.decodeIfPresent(Int.self, forKey: .paddingRight) ?? 100
        spacing = try c.decodeIfPresent(Int.self, forKey: .spacing) ?? 50
    }
}

struct ExportProgressState: Equatable {
    var current: Int
    var total: Int
    var fileName: String
    var isCancelling: Bool = false
}

enum UpdateFeedbackState: Equatable {
    case upToDate(String)
    case failed
}

enum EditorInspectorTab: String, CaseIterable, Identifiable {
    case frame
    case exif
    case export
    case settings

    var id: String { rawValue }
}

@MainActor
final class PixframeStore: ObservableObject {
    let engine = PixframeEngine()
    let themes: [ThemeDescriptor]

    @Published var settings: SwiftAppSettings
    @Published var collageSettings: SwiftCollageSettings
    @Published var photos: [PhotoItem] = []
    @Published var selectedPhotoId: String? = nil
    @Published var thumbnails: [String: UIImage] = [:]
    @Published var previews: [String: UIImage] = [:]
    @Published var isRenderingPreview: Bool = false
    @Published var previewError: Bool = false
    @Published var isImporting: Bool = false
    @Published var exportProgress: ExportProgressState? = nil
    @Published var showWorkspace: Bool = false
    @Published var showCollage: Bool = false
    @Published var collagePhotos: [PhotoItem] = []
    @Published var collagePreview: UIImage? = nil
    @Published var isRenderingCollage: Bool = false
    @Published var pendingUpdate: UpdateInfo? = nil
    @Published var isCheckingUpdate: Bool = false
    @Published var updateFeedback: UpdateFeedbackState? = nil
    @Published var toastMessage: String? = nil

    private var previewRenderGeneration: Int = 0
    private var previewDebounceTask: Task<Void, Never>? = nil
    private var collageDebounceTask: Task<Void, Never>? = nil
    private var toastTask: Task<Void, Never>? = nil
    private let encoder = JSONEncoder()
    private let decoder = JSONDecoder()

    init() {
        self.themes = engine.allThemes()

        let rawSettings = engine.loadSettingsJson()
        if let data = rawSettings.data(using: .utf8),
           let decoded = try? decoder.decode(SwiftAppSettings.self, from: data) {
            self.settings = decoded
        } else {
            self.settings = SwiftAppSettings()
        }

        let rawCollage = engine.loadCollageSettingsJson()
        if let data = rawCollage.data(using: .utf8),
           let decoded = try? decoder.decode(SwiftCollageSettings.self, from: data) {
            self.collageSettings = decoded
        } else {
            self.collageSettings = SwiftCollageSettings()
        }

        scheduleAutoUpdateCheck()
    }

    var strings: PixStrings {
        engine.stringsFor(languageTag: settings.languageTag)
    }

    var appVersionName: String {
        engine.appVersionName
    }

    var activeTheme: ThemeDescriptor {
        themes.first(where: { $0.id == settings.selectedThemeId }) ?? themes.first!
    }

    var accentColor: Color {
        (PixAccent(rawValue: settings.accent) ?? .cobalt).color
    }

    var preferredColorScheme: ColorScheme? {
        switch settings.themeMode {
        case "LIGHT": return .light
        case "DARK": return .dark
        default: return nil
        }
    }

    var selectedIndex: Int {
        guard let id = selectedPhotoId,
              let idx = photos.firstIndex(where: { $0.id == id }) else {
            return 0
        }
        return idx
    }

    var selectedPhoto: PhotoItem? {
        guard !photos.isEmpty else { return nil }
        return photos[min(selectedIndex, photos.count - 1)]
    }

    var aspectRatios: [String] { engine.aspectRatios }
    var widthPresets: [Int] { engine.widthPresets.map { $0.intValue } }
    var templateTags: [String] { engine.templateTags }
    var fontFamilies: [String] { engine.fontFamilies }
    var dateNotations: [String] { engine.dateNotations }
    var colorPresets: [String] { engine.colorPresets }

    func haptic(_ kind: String) {
        engine.triggerHaptic(kind: kind)
    }

    func updateSettings(_ mutate: (inout SwiftAppSettings) -> Void, rerenderPreview: Bool = true) {
        var next = settings
        mutate(&next)
        guard next != settings else { return }
        let renderChanged = hasRenderImpact(old: settings, new: next)
        settings = next
        persistSettings()
        if rerenderPreview && renderChanged {
            previews.removeAll()
            schedulePreviewRender(debounceMs: 90)
        }
    }

    func updateCollageSettings(_ mutate: (inout SwiftCollageSettings) -> Void) {
        var next = collageSettings
        mutate(&next)
        guard next != collageSettings else { return }
        collageSettings = next
        persistCollageSettings()
        scheduleCollageRender(debounceMs: 90)
    }

    func themeOptionValue(themeId: String, option: ThemeOption) -> String {
        settings.themeOptions[option.id] ?? option.defaultValue
    }

    func setThemeOption(themeId: String, optionId: String, value: String) {
        updateSettings { cfg in
            cfg.themeOptions[optionId] = value
        }
    }

    func resetThemeOptions(themeId: String) {
        haptic("click")
        let optionIds = Set(themes.first(where: { $0.id == themeId })?.options.map(\.id) ?? [])
        updateSettings { cfg in
            cfg.themeOptions = cfg.themeOptions.filter { !optionIds.contains($0.key) }
            cfg.themeDarkMode = false
        }
    }

    func addPreset(_ preset: SwiftMetadataPreset) {
        haptic("confirm")
        updateSettings { cfg in
            cfg.presets.append(preset)
            cfg.activePresetId = preset.id
        }
    }

    func deletePreset(id: String) {
        haptic("delete")
        updateSettings { cfg in
            cfg.presets.removeAll { $0.id == id }
            if cfg.activePresetId == id {
                cfg.activePresetId = nil
            }
        }
    }

    func selectPhoto(id: String) {
        guard selectedPhotoId != id else { return }
        selectedPhotoId = id
        if previews[id] == nil {
            schedulePreviewRender(debounceMs: 15)
        }
    }

    func pickFromPhotos(forCollage: Bool = false) {
        haptic("click")
        isImporting = true
        engine.pickFromPhotos { [weak self] items in
            guard let self else { return }
            self.isImporting = false
            self.handlePickedItems(items, forCollage: forCollage)
        }
    }

    func pickFromFiles(forCollage: Bool = false) {
        haptic("click")
        isImporting = true
        engine.pickFromFiles { [weak self] items in
            guard let self else { return }
            self.isImporting = false
            self.handlePickedItems(items, forCollage: forCollage)
        }
    }

    func handleIncomingFile(path: String) {
        isImporting = true
        engine.inspectIncomingFile(path: path) { [weak self] item in
            guard let self else { return }
            self.isImporting = false
            guard let item else {
                self.showToast(self.strings.msgImportFailed)
                return
            }
            self.handlePickedItems([item], forCollage: false)
        }
    }

    func removePhoto(id: String) {
        haptic("delete")
        guard let idx = photos.firstIndex(where: { $0.id == id }) else { return }
        let removed = photos.remove(at: idx)
        thumbnails.removeValue(forKey: id)
        previews.removeValue(forKey: id)
        engine.evictPhotos(paths: [removed.localPath])
        if photos.isEmpty {
            selectedPhotoId = nil
            showWorkspace = false
        } else {
            let nextIdx = min(idx, photos.count - 1)
            selectedPhotoId = photos[nextIdx].id
            schedulePreviewRender(debounceMs: 20)
        }
    }

    func clearAllPhotos() {
        haptic("delete")
        let paths = photos.map { $0.localPath }
        photos.removeAll()
        thumbnails.removeAll()
        previews.removeAll()
        selectedPhotoId = nil
        showWorkspace = false
        engine.evictPhotos(paths: paths)
    }

    func removeCollagePhoto(id: String) {
        haptic("delete")
        collagePhotos.removeAll { $0.id == id }
        if collagePhotos.isEmpty {
            collagePreview = nil
        } else {
            scheduleCollageRender(debounceMs: 40)
        }
    }

    func retryPreview() {
        haptic("click")
        if let id = selectedPhotoId {
            previews.removeValue(forKey: id)
        }
        schedulePreviewRender(debounceMs: 0)
    }

    func openCollage() {
        haptic("expand")
        if collagePhotos.isEmpty && !photos.isEmpty {
            collagePhotos = Array(photos.prefix(9))
        }
        showCollage = true
        scheduleCollageRender(debounceMs: 40)
    }

    func saveCurrentPhoto() {
        guard let photo = selectedPhoto else { return }
        saveBatch([photo])
    }

    func saveAllPhotos() {
        guard !photos.isEmpty else { return }
        saveBatch(photos)
    }

    private func saveBatch(_ targets: [PhotoItem]) {
        guard exportProgress == nil else { return }
        haptic("click")
        let rawJson = encodeSettings()
        exportProgress = ExportProgressState(current: 0, total: targets.count, fileName: targets.first?.fileName ?? "")
        engine.saveBatchToLibrary(
            photos: targets,
            settingsJson: rawJson,
            onProgress: { [weak self] current, total, name in
                guard let self else { return }
                self.exportProgress = ExportProgressState(
                    current: current.intValue,
                    total: total.intValue,
                    fileName: name,
                    isCancelling: self.exportProgress?.isCancelling ?? false
                )
            },
            onComplete: { [weak self] outcome in
                guard let self else { return }
                self.exportProgress = nil
                if outcome.cancelled {
                    self.haptic("collapse")
                    self.showToast(self.strings.msgExportCancelled)
                } else if outcome.savedCount > 0 {
                    self.haptic("confirm")
                    if outcome.savedCount == 1 {
                        self.showToast(self.strings.msgSavedSingle)
                    } else {
                        self.showToast(self.strings.msgSavedBatch(KotlinInt(int: outcome.savedCount)))
                    }
                } else {
                    self.haptic("error")
                    self.showToast(self.strings.msgExportFailed)
                }
            }
        )
    }

    func shareCurrentPhoto() {
        guard let photo = selectedPhoto else { return }
        shareTargets([photo], asZip: false)
    }

    func shareAllPhotos(asZip: Bool) {
        guard !photos.isEmpty else { return }
        shareTargets(photos, asZip: asZip)
    }

    private func shareTargets(_ targets: [PhotoItem], asZip: Bool) {
        guard exportProgress == nil else { return }
        haptic("click")
        let rawJson = encodeSettings()
        exportProgress = ExportProgressState(current: 0, total: targets.count, fileName: targets.first?.fileName ?? "")
        engine.sharePhotos(
            photos: targets,
            settingsJson: rawJson,
            asZip: asZip,
            onProgress: { [weak self] current, total, name in
                guard let self else { return }
                self.exportProgress = ExportProgressState(
                    current: current.intValue,
                    total: total.intValue,
                    fileName: name,
                    isCancelling: self.exportProgress?.isCancelling ?? false
                )
            },
            onComplete: { [weak self] ok in
                guard let self else { return }
                self.exportProgress = nil
                if ok.boolValue {
                    self.haptic("confirm")
                } else {
                    self.haptic("error")
                    self.showToast(self.strings.msgExportFailed)
                }
            }
        )
    }

    func saveCollage() {
        guard !collagePhotos.isEmpty, exportProgress == nil else { return }
        haptic("click")
        exportProgress = ExportProgressState(current: 1, total: 1, fileName: "pixframe_collage")
        engine.saveCollageToLibrary(
            photos: collagePhotos,
            collageSettingsJson: encodeCollageSettings(),
            settingsJson: encodeSettings()
        ) { [weak self] ok in
            guard let self else { return }
            self.exportProgress = nil
            if ok.boolValue {
                self.haptic("confirm")
                self.showToast(self.strings.msgSavedSingle)
            } else {
                self.haptic("error")
                self.showToast(self.strings.msgExportFailed)
            }
        }
    }

    func shareCollage() {
        guard !collagePhotos.isEmpty, exportProgress == nil else { return }
        haptic("click")
        exportProgress = ExportProgressState(current: 1, total: 1, fileName: "pixframe_collage")
        engine.shareCollage(
            photos: collagePhotos,
            collageSettingsJson: encodeCollageSettings(),
            settingsJson: encodeSettings()
        ) { [weak self] ok in
            guard let self else { return }
            self.exportProgress = nil
            if ok.boolValue {
                self.haptic("confirm")
            } else {
                self.haptic("error")
                self.showToast(self.strings.msgExportFailed)
            }
        }
    }

    func cancelExport() {
        haptic("collapse")
        if var progress = exportProgress {
            progress.isCancelling = true
            exportProgress = progress
        }
        engine.cancelExport()
    }

    func checkForUpdates(manual: Bool) {
        guard !isCheckingUpdate else { return }
        isCheckingUpdate = true
        if manual {
            updateFeedback = nil
        }
        engine.checkForUpdates(manual: manual) { [weak self] outcome in
            guard let self else { return }
            self.isCheckingUpdate = false
            switch outcome.status {
            case "available":
                self.pendingUpdate = outcome.info
            case "up_to_date":
                if manual {
                    self.updateFeedback = .upToDate(outcome.appVersionName)
                }
            default:
                if manual {
                    self.updateFeedback = .failed
                }
            }
        }
    }

    func openAltStoreUpdate() {
        guard let info = pendingUpdate else { return }
        haptic("click")
        _ = engine.openAltStoreOrRelease(info: info)
    }

    func openReleasePage() {
        guard let info = pendingUpdate else { return }
        haptic("click")
        _ = engine.openReleasePage(url: info.releasePageUrl)
    }

    func skipCurrentUpdate() {
        guard let info = pendingUpdate else { return }
        haptic("click")
        engine.dismissUpdateTag(tag: info.tagName)
        pendingUpdate = nil
    }

    func dismissUpdateLater() {
        haptic("collapse")
        pendingUpdate = nil
    }

    func showToast(_ message: String) {
        toastTask?.cancel()
        withAnimation(.snappy(duration: 0.25)) {
            toastMessage = message
        }
        toastTask = Task { [weak self] in
            try? await Task.sleep(nanoseconds: 2_600_000_000)
            guard !Task.isCancelled, let self else { return }
            withAnimation(.snappy(duration: 0.25)) {
                self.toastMessage = nil
            }
        }
    }

    private func handlePickedItems(_ items: [PhotoItem], forCollage: Bool) {
        guard !items.isEmpty else { return }
        haptic("confirm")
        for item in items {
            engine.renderThumbnail(photo: item, maxEdge: 220) { [weak self] image in
                guard let self, let image else { return }
                self.thumbnails[item.id] = image
            }
        }
        if forCollage {
            collagePhotos.append(contentsOf: items)
            scheduleCollageRender(debounceMs: 30)
        } else {
            photos.append(contentsOf: items)
            selectedPhotoId = items.first?.id
            showWorkspace = true
            schedulePreviewRender(debounceMs: 20)
        }
    }

    private func schedulePreviewRender(debounceMs: UInt64) {
        previewDebounceTask?.cancel()
        guard let target = selectedPhoto else {
            isRenderingPreview = false
            return
        }
        previewRenderGeneration += 1
        let generation = previewRenderGeneration
        let settingsJson = encodeSettings()

        previewDebounceTask = Task { [weak self] in
            if debounceMs > 0 {
                try? await Task.sleep(nanoseconds: debounceMs * 1_000_000)
            }
            guard !Task.isCancelled, let self else { return }
            self.isRenderingPreview = true
            self.previewError = false

            self.engine.renderPhotoPreview(photo: target, settingsJson: settingsJson, outputScale: 0.34) { [weak self] image in
                guard let self, self.previewRenderGeneration == generation else { return }
                self.isRenderingPreview = false
                if let image {
                    self.previews[target.id] = image
                    self.previewError = false
                    self.prefetchAdjacentPreviews(around: target.id, settingsJson: settingsJson, generation: generation)
                } else {
                    self.previewError = true
                }
            }
        }
    }

    private func prefetchAdjacentPreviews(around id: String, settingsJson: String, generation: Int) {
        guard let idx = photos.firstIndex(where: { $0.id == id }) else { return }
        let neighbors = [idx - 1, idx + 1].filter { $0 >= 0 && $0 < photos.count }
        for neighborIdx in neighbors {
            let photo = photos[neighborIdx]
            if previews[photo.id] != nil { continue }
            engine.renderPhotoPreview(photo: photo, settingsJson: settingsJson, outputScale: 0.30) { [weak self] image in
                guard let self, self.previewRenderGeneration == generation, let image else { return }
                self.previews[photo.id] = image
            }
        }
    }

    private func scheduleCollageRender(debounceMs: UInt64) {
        collageDebounceTask?.cancel()
        guard !collagePhotos.isEmpty else {
            collagePreview = nil
            isRenderingCollage = false
            return
        }
        let targets = collagePhotos
        let rawCollage = encodeCollageSettings()
        collageDebounceTask = Task { [weak self] in
            if debounceMs > 0 {
                try? await Task.sleep(nanoseconds: debounceMs * 1_000_000)
            }
            guard !Task.isCancelled, let self else { return }
            self.isRenderingCollage = true
            self.engine.renderCollagePreview(photos: targets, collageSettingsJson: rawCollage) { [weak self] image in
                guard let self else { return }
                self.isRenderingCollage = false
                self.collagePreview = image
            }
        }
    }

    private func scheduleAutoUpdateCheck() {
        Task { [weak self] in
            try? await Task.sleep(nanoseconds: 1_500_000_000)
            guard let self else { return }
            if self.engine.shouldAutoCheckUpdates(settingsJson: self.encodeSettings()) {
                self.checkForUpdates(manual: false)
            }
        }
    }

    private func persistSettings() {
        engine.saveSettingsJson(rawJson: encodeSettings())
    }

    private func persistCollageSettings() {
        engine.saveCollageSettingsJson(rawJson: encodeCollageSettings())
    }

    private func encodeSettings() -> String {
        guard let data = try? encoder.encode(settings),
              let str = String(data: data, encoding: .utf8) else {
            return "{}"
        }
        return str
    }

    private func encodeCollageSettings() -> String {
        guard let data = try? encoder.encode(collageSettings),
              let str = String(data: data, encoding: .utf8) else {
            return "{}"
        }
        return str
    }

    private func hasRenderImpact(old: SwiftAppSettings, new: SwiftAppSettings) -> Bool {
        old.selectedThemeId != new.selectedThemeId ||
        old.themeDarkMode != new.themeDarkMode ||
        old.aspectRatio != new.aspectRatio ||
        old.cropToFill != new.cropToFill ||
        old.showCameraMaker != new.showCameraMaker ||
        old.showCameraModel != new.showCameraModel ||
        old.showLensModel != new.showLensModel ||
        old.overrideCameraMaker != new.overrideCameraMaker ||
        old.overrideCameraModel != new.overrideCameraModel ||
        old.overrideLensModel != new.overrideLensModel ||
        old.focalLengthMode != new.focalLengthMode ||
        old.focalLengthRatio != new.focalLengthRatio ||
        old.hideExposureMeter != new.hideExposureMeter ||
        old.dateNotation != new.dateNotation ||
        old.enableWatermark != new.enableWatermark ||
        old.watermarkText != new.watermarkText ||
        old.activePresetId != new.activePresetId ||
        old.presets != new.presets ||
        old.themeOptions != new.themeOptions
    }
}
