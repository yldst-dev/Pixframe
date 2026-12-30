import SwiftUI
import PixframeKit

struct HeroView: View {
    @ObservedObject var store: PixframeStore
    let onOpenSettings: () -> Void

    @Environment(\.colorScheme) private var colorScheme
    @Environment(\.horizontalSizeClass) private var sizeClass

    var body: some View {
        ZStack {
            heroCanvasBackground

            VStack(spacing: 0) {
                HStack {
                    Spacer()
                    LiquidGlassGroup(spacing: 10) {
                        Button {
                            store.haptic("expand")
                            onOpenSettings()
                        } label: {
                            Image(systemName: "gearshape")
                                .font(.system(size: 18, weight: .semibold))
                                .frame(width: 44, height: 44)
                        }
                        .foregroundStyle(.primary)
                        .pixGlassCircle(interactive: true)
                        .accessibilityLabel(store.strings.toolSettings)
                    }
                }
                .padding(.horizontal, 20)
                .padding(.top, 12)

                Spacer()

                VStack(spacing: 28) {
                    VStack(spacing: 16) {
                        PixframeLogoMark(color: colorScheme == .dark ? .white : store.accentColor, size: 46)
                            .frame(width: 88, height: 88)
                            .pixGlassRoundedRect(cornerRadius: 26, interactive: false, tint: store.accentColor.opacity(colorScheme == .dark ? 0.30 : 0.16))

                        VStack(spacing: 6) {
                            Text(store.strings.appName)
                                .font(.system(size: 38, weight: .bold, design: .default))
                                .tracking(-0.8)
                                .foregroundStyle(.primary)

                            Text(store.strings.heroSubtitle)
                                .font(.subheadline)
                                .foregroundStyle(.secondary)
                        }
                    }

                    LiquidGlassGroup(spacing: 12) {
                        VStack(spacing: 12) {
                            Button {
                                store.pickFromPhotos(forCollage: false)
                            } label: {
                                HStack(spacing: 10) {
                                    Image(systemName: "photo.on.rectangle.angled")
                                        .font(.system(size: 18, weight: .semibold))
                                    Text(store.strings.actionPickGallery)
                                        .font(.system(size: 17, weight: .semibold))
                                }
                                .frame(maxWidth: .infinity)
                                .frame(height: 44)
                            }
                            .pixGlassButton(prominent: true)
                            .tint(store.accentColor)

                            HStack(spacing: 12) {
                                Button {
                                    store.pickFromFiles(forCollage: false)
                                } label: {
                                    HStack(spacing: 8) {
                                        Image(systemName: "folder")
                                            .font(.system(size: 16, weight: .medium))
                                        Text(store.strings.actionFiles)
                                            .font(.system(size: 15, weight: .semibold))
                                    }
                                    .frame(maxWidth: .infinity)
                                    .frame(height: 36)
                                }
                                .foregroundStyle(.primary)
                                .pixGlassButton(prominent: false)

                                Button {
                                    store.openCollage()
                                } label: {
                                    HStack(spacing: 8) {
                                        Image(systemName: "square.grid.2x2")
                                            .font(.system(size: 16, weight: .medium))
                                        Text(store.strings.actionCollage)
                                            .font(.system(size: 15, weight: .semibold))
                                    }
                                    .frame(maxWidth: .infinity)
                                    .frame(height: 36)
                                }
                                .foregroundStyle(.primary)
                                .pixGlassButton(prominent: false)
                            }

                            if !store.photos.isEmpty {
                                Button {
                                    store.haptic("expand")
                                    withAnimation(.snappy(duration: 0.3)) {
                                        store.showWorkspace = true
                                    }
                                } label: {
                                    HStack(spacing: 8) {
                                        Image(systemName: "arrow.right.circle.fill")
                                            .font(.system(size: 16, weight: .semibold))
                                        Text(store.strings.actionResumeEditing(KotlinInt(int: Int32(store.photos.count))))
                                            .font(.system(size: 15, weight: .semibold))
                                    }
                                    .frame(maxWidth: .infinity)
                                    .frame(height: 36)
                                }
                                .pixGlassButton(prominent: false)
                            }
                        }
                    }
                    .frame(maxWidth: sizeClass == .regular ? 420 : 346)
                }
                .padding(.horizontal, 24)

                Spacer()
                Spacer().frame(height: 24)
            }
        }
    }

    private var heroCanvasBackground: some View {
        ZStack {
            (colorScheme == .dark ? Color(red: 0.055, green: 0.065, blue: 0.085) : Color(.systemGroupedBackground))
                .ignoresSafeArea()

            RadialGradient(
                colors: [
                    store.accentColor.opacity(colorScheme == .dark ? 0.16 : 0.10),
                    Color.clear,
                ],
                center: .topTrailing,
                startRadius: 20,
                endRadius: 380
            )
            .ignoresSafeArea()
        }
    }
}
