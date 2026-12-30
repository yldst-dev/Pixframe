import SwiftUI
import PixframeKit

@main
struct PixframeApp: App {
    @StateObject private var store = PixframeStore()
    @State private var activeSheet: EditorInspectorTab? = nil
    @State private var showLightbox: Bool = false

    var body: some Scene {
        WindowGroup {
            ZStack {
                if store.showCollage {
                    CollageView(store: store)
                        .transition(.asymmetric(
                            insertion: .move(edge: .trailing),
                            removal: .move(edge: .trailing)
                        ))
                } else if store.showWorkspace && !store.photos.isEmpty {
                    WorkspaceView(
                        store: store,
                        activeSheet: $activeSheet,
                        showLightbox: $showLightbox
                    )
                    .transition(.asymmetric(
                        insertion: .move(edge: .trailing),
                        removal: .move(edge: .trailing)
                    ))
                } else {
                    HeroView(store: store) {
                        activeSheet = .settings
                    }
                    .transition(.asymmetric(
                        insertion: .move(edge: .leading),
                        removal: .move(edge: .leading)
                    ))
                }

                if let progress = store.exportProgress {
                    exportOverlay(progress)
                }

                if let toast = store.toastMessage {
                    VStack {
                        Spacer()
                        Text(toast)
                            .font(.subheadline.weight(.semibold))
                            .padding(.horizontal, 18)
                            .padding(.vertical, 12)
                            .pixGlassCapsule(interactive: false)
                            .padding(.horizontal, 20)
                            .padding(.bottom, store.showWorkspace ? 76 : 24)
                    }
                    .transition(.move(edge: .bottom).combined(with: .opacity))
                    .allowsHitTesting(false)
                }

                if let updateInfo = store.pendingUpdate {
                    UpdateModalView(store: store, info: updateInfo)
                }
            }
            .animation(.snappy(duration: 0.32), value: store.showWorkspace)
            .animation(.snappy(duration: 0.32), value: store.showCollage)
            .preferredColorScheme(store.preferredColorScheme)
            .tint(store.accentColor)
            .sheet(item: $activeSheet) { tab in
                EditorSheetHost(store: store, tab: tab)
                    .presentationDetents([.medium, .large])
                    .presentationDragIndicator(.visible)
            }
            .fullScreenCover(isPresented: $showLightbox) {
                LightboxView(store: store, isPresented: $showLightbox)
            }
            .onOpenURL { url in
                let accessed = url.startAccessingSecurityScopedResource()
                defer {
                    if accessed { url.stopAccessingSecurityScopedResource() }
                }
                let fm = FileManager.default
                let importsDir = URL(fileURLWithPath: NSTemporaryDirectory()).appendingPathComponent("pixframe-imports")
                try? fm.createDirectory(at: importsDir, withIntermediateDirectories: true)
                let ext = url.pathExtension.isEmpty ? "jpg" : url.pathExtension
                let dest = importsDir.appendingPathComponent("\(UUID().uuidString).\(ext)")
                if (try? fm.copyItem(at: url, to: dest)) != nil {
                    store.handleIncomingFile(path: dest.path)
                }
            }
        }
    }

    private func exportOverlay(_ progress: ExportProgressState) -> some View {
        ZStack {
            Color.black.opacity(0.32).ignoresSafeArea()
            VStack(spacing: 14) {
                ProgressView()
                    .controlSize(.large)
                Text(progress.isCancelling
                     ? store.strings.exportCancelling
                     : store.strings.exportSavingCount(
                        KotlinInt(int: Int32(max(progress.current, 1))),
                        KotlinInt(int: Int32(max(progress.total, 1)))
                     ))
                    .font(.headline)
                if !progress.fileName.isEmpty {
                    Text(progress.fileName)
                        .font(.caption)
                        .foregroundStyle(.secondary)
                        .lineLimit(1)
                }
                Button(store.strings.actionCancel) {
                    store.cancelExport()
                }
                .pixGlassButton(prominent: false)
                .disabled(progress.isCancelling)
            }
            .padding(24)
            .frame(minWidth: 240)
            .pixGlassRoundedRect(cornerRadius: 26, interactive: false)
            .padding(.horizontal, 32)
        }
    }
}
