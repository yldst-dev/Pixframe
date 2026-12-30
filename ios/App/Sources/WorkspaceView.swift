import SwiftUI
import PixframeKit

struct WorkspaceView: View {
    @ObservedObject var store: PixframeStore
    @Binding var activeSheet: EditorInspectorTab?
    @Binding var showLightbox: Bool

    @Environment(\.colorScheme) private var colorScheme
    @Environment(\.horizontalSizeClass) private var sizeClass

    @State private var showClearAlert = false
    @State private var inlineInspectorTab: EditorInspectorTab = .frame
    @State private var pagedPhotoId: String = ""

    var body: some View {
        Group {
            if sizeClass == .regular {
                regularTwoPaneLayout
            } else {
                compactLayout
            }
        }
        .background(stageOuterBackground.ignoresSafeArea())
        .onAppear {
            pagedPhotoId = store.selectedPhotoId ?? store.photos.first?.id ?? ""
        }
        .onChange(of: store.selectedPhotoId) { _, newValue in
            if let newValue, newValue != pagedPhotoId {
                pagedPhotoId = newValue
            }
        }
        .onChange(of: pagedPhotoId) { _, newValue in
            if !newValue.isEmpty, newValue != store.selectedPhotoId {
                store.haptic("tick")
                store.selectPhoto(id: newValue)
            }
        }
        .alert(store.strings.dialogClearTitle, isPresented: $showClearAlert) {
            Button(store.strings.actionCancel, role: .cancel) {}
            Button(store.strings.actionClear, role: .destructive) {
                store.clearAllPhotos()
            }
        } message: {
            Text(store.strings.dialogClearBody(KotlinInt(int: Int32(store.photos.count))))
        }
    }

    private var stageOuterBackground: Color {
        colorScheme == .dark ? Color(red: 0.055, green: 0.065, blue: 0.085) : Color(.systemGroupedBackground)
    }

    private var stageMatColor: Color {
        colorScheme == .dark ? Color(red: 0.095, green: 0.11, blue: 0.14) : Color(red: 0.91, green: 0.925, blue: 0.945)
    }

    private var compactLayout: some View {
        VStack(spacing: 10) {
            topFloatingBar
                .padding(.horizontal, 16)
                .padding(.top, 6)

            photoPagerStage
                .frame(maxWidth: .infinity, maxHeight: .infinity)
                .padding(.horizontal, 14)

            if store.photos.count > 1 {
                filmstripBar
            }

            themeSelectorStrip

            bottomFloatingDock
                .padding(.horizontal, 16)
                .padding(.bottom, 8)
        }
    }

    private var regularTwoPaneLayout: some View {
        HStack(spacing: 16) {
            VStack(spacing: 12) {
                topFloatingBar
                    .padding(.top, 6)

                photoPagerStage
                    .frame(maxWidth: .infinity, maxHeight: .infinity)

                if store.photos.count > 1 {
                    filmstripBar
                }

                themeSelectorStrip
            }
            .padding(.leading, 18)
            .padding(.bottom, 12)

            VStack(spacing: 0) {
                Picker("", selection: $inlineInspectorTab) {
                    Text(store.strings.tabFrame).tag(EditorInspectorTab.frame)
                    Text(store.strings.tabExif).tag(EditorInspectorTab.exif)
                    Text(store.strings.tabExport).tag(EditorInspectorTab.export)
                    Text(store.strings.tabSettings).tag(EditorInspectorTab.settings)
                }
                .pickerStyle(.segmented)
                .padding(14)

                Group {
                    switch inlineInspectorTab {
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
            }
            .frame(width: 360)
            .background(Color(.secondarySystemGroupedBackground), in: RoundedRectangle(cornerRadius: 24, style: .continuous))
            .padding(.trailing, 18)
            .padding(.vertical, 12)
        }
    }

    private var topFloatingBar: some View {
        LiquidGlassGroup(spacing: 8) {
            HStack(spacing: 6) {
                HStack(spacing: 2) {
                    Button {
                        store.haptic("collapse")
                        withAnimation(.snappy(duration: 0.3)) {
                            store.showWorkspace = false
                        }
                    } label: {
                        Image(systemName: "chevron.left")
                            .font(.system(size: 16, weight: .semibold))
                            .frame(width: 34, height: 38)
                    }
                    .foregroundStyle(.primary)
                    .accessibilityLabel(store.strings.actionBack)

                    if !store.photos.isEmpty {
                        Text("\(store.selectedIndex + 1)/\(store.photos.count)")
                            .font(.system(size: 14, weight: .semibold))
                            .monospacedDigit()
                            .lineLimit(1)
                            .fixedSize(horizontal: true, vertical: false)
                            .padding(.horizontal, 4)
                    }

                    if let current = store.selectedPhoto {
                        Button {
                            store.removePhoto(id: current.id)
                        } label: {
                            Image(systemName: "trash")
                                .font(.system(size: 15, weight: .medium))
                                .frame(width: 32, height: 38)
                        }
                        .foregroundStyle(.primary)
                        .accessibilityLabel(store.strings.actionRemovePhoto)
                    }

                    if store.photos.count > 1 {
                        Button {
                            store.haptic("click")
                            showClearAlert = true
                        } label: {
                            Image(systemName: "trash.slash")
                                .font(.system(size: 15, weight: .medium))
                                .frame(width: 32, height: 38)
                        }
                        .foregroundStyle(.primary)
                        .accessibilityLabel(store.strings.actionClear)
                    }
                }
                .padding(.horizontal, 6)
                .frame(height: 44)
                .pixGlassCapsule(interactive: true)

                Spacer(minLength: 4)

                HStack(spacing: 6) {
                    Button {
                        if store.photos.count <= 1 {
                            store.saveCurrentPhoto()
                        } else {
                            store.saveAllPhotos()
                        }
                    } label: {
                        HStack(spacing: 5) {
                            Image(systemName: "arrow.down.to.line")
                                .font(.system(size: 14, weight: .semibold))
                            Text(store.photos.count <= 1
                                 ? store.strings.actionSave
                                 : store.strings.actionSaveCount(KotlinInt(int: Int32(store.photos.count))))
                                .font(.system(size: 14, weight: .semibold))
                                .lineLimit(1)
                                .fixedSize(horizontal: true, vertical: false)
                        }
                        .padding(.horizontal, 12)
                        .frame(height: 44)
                    }
                    .foregroundStyle(.white)
                    .pixGlassCapsule(interactive: true, tint: store.accentColor)
                    .disabled(store.exportProgress != nil)

                    Menu {
                        Button {
                            store.saveCurrentPhoto()
                        } label: {
                            Label(store.strings.saveCurrentOnly, systemImage: "photo")
                        }
                        if store.photos.count > 1 {
                            Button {
                                store.saveAllPhotos()
                            } label: {
                                Label(store.strings.saveAllGallery, systemImage: "photo.stack")
                            }
                        }
                        Divider()
                        Button {
                            store.shareCurrentPhoto()
                        } label: {
                            Label(store.strings.actionShareCurrent, systemImage: "square.and.arrow.up")
                        }
                        if store.photos.count > 1 {
                            Button {
                                store.shareAllPhotos(asZip: false)
                            } label: {
                                Label(store.strings.actionShareAll, systemImage: "square.and.arrow.up.on.square")
                            }
                            Button {
                                store.shareAllPhotos(asZip: true)
                            } label: {
                                Label(store.strings.saveAsZip, systemImage: "doc.zipper")
                            }
                        }
                    } label: {
                        Image(systemName: "chevron.down")
                            .font(.system(size: 14, weight: .semibold))
                            .frame(width: 40, height: 44)
                    }
                    .foregroundStyle(.primary)
                    .pixGlassCircle(interactive: true)
                    .accessibilityLabel(store.strings.actionMoreSaveOptions)
                }
            }
        }
    }

    private var photoPagerStage: some View {
        ZStack {
            RoundedRectangle(cornerRadius: 28, style: .continuous)
                .fill(stageMatColor)

            if store.photos.isEmpty {
                ProgressView()
            } else {
                TabView(selection: $pagedPhotoId) {
                    ForEach(store.photos, id: \.id) { photo in
                        ZStack {
                            if let preview = store.previews[photo.id] {
                                Image(uiImage: preview)
                                    .resizable()
                                    .scaledToFit()
                                    .padding(14)
                                    .contentShape(Rectangle())
                                    .onTapGesture {
                                        store.haptic("expand")
                                        showLightbox = true
                                    }
                            } else if store.previewError && photo.id == store.selectedPhotoId {
                                VStack(spacing: 12) {
                                    Text(store.strings.previewFailed)
                                        .font(.subheadline)
                                        .foregroundStyle(.secondary)
                                    Button(store.strings.actionRetry) {
                                        store.retryPreview()
                                    }
                                    .pixGlassButton(prominent: false)
                                }
                            } else if let thumb = store.thumbnails[photo.id] {
                                Image(uiImage: thumb)
                                    .resizable()
                                    .scaledToFit()
                                    .padding(14)
                                    .opacity(0.65)
                                    .overlay {
                                        ProgressView()
                                    }
                            } else {
                                ProgressView()
                            }
                        }
                        .tag(photo.id)
                    }
                }
                .tabViewStyle(.page(indexDisplayMode: .never))
            }

            if store.isRenderingPreview && store.selectedPhoto.flatMap({ store.previews[$0.id] }) != nil {
                VStack {
                    HStack {
                        Spacer()
                        ProgressView()
                            .controlSize(.small)
                            .padding(10)
                            .pixGlassCircle(interactive: false)
                            .padding(12)
                    }
                    Spacer()
                }
            }
        }
        .clipShape(RoundedRectangle(cornerRadius: 28, style: .continuous))
    }

    private var filmstripBar: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 8) {
                ForEach(store.photos, id: \.id) { photo in
                    let isSelected = photo.id == store.selectedPhotoId
                    Button {
                        store.haptic("tick")
                        store.selectPhoto(id: photo.id)
                    } label: {
                        Group {
                            if let thumb = store.thumbnails[photo.id] {
                                Image(uiImage: thumb)
                                    .resizable()
                                    .scaledToFill()
                            } else {
                                Color(.tertiarySystemFill)
                            }
                        }
                        .frame(width: 48, height: 48)
                        .clipShape(RoundedRectangle(cornerRadius: 12, style: .continuous))
                        .overlay {
                            RoundedRectangle(cornerRadius: 12, style: .continuous)
                                .strokeBorder(isSelected ? store.accentColor : Color.clear, lineWidth: 2.5)
                        }
                    }
                    .buttonStyle(.plain)
                }
            }
            .padding(.horizontal, 16)
        }
        .frame(height: 52)
    }

    private var themeSelectorStrip: some View {
        HStack(spacing: 8) {
            if store.activeTheme.supportsDarkMode {
                let isDarkFrame = store.settings.themeDarkMode
                Button {
                    store.haptic("tick")
                    store.updateSettings { $0.themeDarkMode.toggle() }
                } label: {
                    Image(systemName: isDarkFrame ? "moon.fill" : "sun.max.fill")
                        .font(.system(size: 15, weight: .semibold))
                        .frame(width: 38, height: 38)
                }
                .foregroundStyle(isDarkFrame ? .white : .primary)
                .pixGlassCircle(interactive: true, tint: isDarkFrame ? store.accentColor : nil)
                .accessibilityLabel(store.strings.themeDarkFrame)
                .padding(.leading, 16)
            }

            ScrollViewReader { proxy in
                ScrollView(.horizontal, showsIndicators: false) {
                    LiquidGlassGroup(spacing: 8) {
                        HStack(spacing: 8) {
                            ForEach(store.themes, id: \.id) { theme in
                                let isSelected = theme.id == store.settings.selectedThemeId
                                Button {
                                    guard !isSelected else { return }
                                    store.haptic("tick")
                                    store.updateSettings { $0.selectedThemeId = theme.id }
                                } label: {
                                    HStack(spacing: 6) {
                                        Image(systemName: themeIconName(theme.id))
                                            .font(.system(size: 13, weight: .semibold))
                                        Text(theme.id)
                                            .font(.system(size: 14, weight: isSelected ? .semibold : .medium))
                                            .lineLimit(1)
                                            .fixedSize(horizontal: true, vertical: false)
                                    }
                                    .padding(.horizontal, 14)
                                    .frame(height: 38)
                                }
                                .foregroundStyle(isSelected ? .white : .primary)
                                .pixGlassCapsule(interactive: true, tint: isSelected ? store.accentColor : nil)
                                .id(theme.id)
                            }
                        }
                        .padding(.leading, store.activeTheme.supportsDarkMode ? 0 : 16)
                        .padding(.trailing, 16)
                        .padding(.vertical, 2)
                    }
                }
                .pixSoftScrollEdge()
                .onAppear {
                    proxy.scrollTo(store.settings.selectedThemeId, anchor: .center)
                }
                .onChange(of: store.settings.selectedThemeId) { _, newId in
                    withAnimation(.snappy(duration: 0.25)) {
                        proxy.scrollTo(newId, anchor: .center)
                    }
                }
            }
        }
    }

    private var bottomFloatingDock: some View {
        LiquidGlassGroup(spacing: 12) {
            HStack(spacing: 12) {
                HStack(spacing: 4) {
                    dockIconButton(icon: "slider.horizontal.3", label: store.strings.toolThemeOptions) {
                        store.haptic("expand")
                        activeSheet = .frame
                    }
                    dockIconButton(icon: "camera", label: store.strings.toolExif) {
                        store.haptic("expand")
                        activeSheet = .exif
                    }
                    dockIconButton(icon: "arrow.up.forward.square", label: store.strings.toolExport) {
                        store.haptic("expand")
                        activeSheet = .export
                    }
                    dockIconButton(icon: "gearshape", label: store.strings.toolSettings) {
                        store.haptic("expand")
                        activeSheet = .settings
                    }
                }
                .padding(.horizontal, 8)
                .frame(height: 54)
                .pixGlassCapsule(interactive: true)

                Spacer(minLength: 8)

                Menu {
                    Button {
                        store.pickFromPhotos(forCollage: false)
                    } label: {
                        Label(store.strings.actionGallery, systemImage: "photo.on.rectangle")
                    }
                    Button {
                        store.pickFromFiles(forCollage: false)
                    } label: {
                        Label(store.strings.actionFiles, systemImage: "folder")
                    }
                    Divider()
                    Button {
                        store.openCollage()
                    } label: {
                        Label(store.strings.actionCollage, systemImage: "square.grid.2x2")
                    }
                } label: {
                    Image(systemName: "plus")
                        .font(.system(size: 20, weight: .semibold))
                        .frame(width: 54, height: 54)
                }
                .foregroundStyle(.primary)
                .pixGlassCircle(interactive: true)
                .accessibilityLabel(store.strings.actionAddPhotos)
            }
        }
    }

    private func dockIconButton(icon: String, label: String, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Image(systemName: icon)
                .font(.system(size: 18, weight: .medium))
                .frame(width: 48, height: 48)
        }
        .foregroundStyle(.primary)
        .accessibilityLabel(label)
    }

    private func themeIconName(_ id: String) -> String {
        switch id {
        case "No frame": return "photo"
        case "Just frame": return "square"
        case "Strap": return "rectangle.bottomthird.inset.filled"
        case "Film": return "film"
        case "Monitor": return "camera.viewfinder"
        case "Lightroom": return "slider.horizontal.below.rectangle"
        case "Poster": return "text.below.photo"
        case "Cinema Scope": return "aspectratio"
        default: return "rectangle.inset.filled"
        }
    }
}
