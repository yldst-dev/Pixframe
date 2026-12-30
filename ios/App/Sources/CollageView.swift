import SwiftUI
import PixframeKit

struct CollageView: View {
    @ObservedObject var store: PixframeStore
    @Environment(\.colorScheme) private var colorScheme

    private let ratios = ["1:1", "4:5", "9:16", "5:4", "16:9", "3:2"]

    var body: some View {
        VStack(spacing: 0) {
            LiquidGlassGroup(spacing: 10) {
                HStack(spacing: 10) {
                    Button {
                        store.haptic("collapse")
                        withAnimation(.snappy(duration: 0.3)) {
                            store.showCollage = false
                        }
                    } label: {
                        HStack(spacing: 6) {
                            Image(systemName: "chevron.left")
                                .font(.system(size: 16, weight: .semibold))
                            Text(store.strings.actionCollage)
                                .font(.system(size: 16, weight: .semibold))
                                .lineLimit(1)
                                .fixedSize(horizontal: true, vertical: false)
                        }
                        .padding(.horizontal, 14)
                        .frame(height: 44)
                    }
                    .foregroundStyle(.primary)
                    .pixGlassCapsule(interactive: true)

                    Spacer()

                    Button {
                        store.saveCollage()
                    } label: {
                        HStack(spacing: 6) {
                            Image(systemName: "arrow.down.to.line")
                            Text(store.strings.actionSave)
                                .font(.system(size: 15, weight: .semibold))
                                .lineLimit(1)
                                .fixedSize(horizontal: true, vertical: false)
                        }
                        .padding(.horizontal, 14)
                        .frame(height: 44)
                    }
                    .foregroundStyle(.white)
                    .pixGlassCapsule(interactive: true, tint: store.accentColor)
                    .disabled(store.collagePhotos.isEmpty || store.exportProgress != nil)

                    Button {
                        store.shareCollage()
                    } label: {
                        Image(systemName: "square.and.arrow.up")
                            .font(.system(size: 16, weight: .semibold))
                            .frame(width: 44, height: 44)
                    }
                    .foregroundStyle(.primary)
                    .pixGlassCircle(interactive: true)
                    .disabled(store.collagePhotos.isEmpty || store.exportProgress != nil)
                }
                .padding(.horizontal, 16)
                .padding(.top, 8)
                .padding(.bottom, 10)
            }

            ZStack {
                RoundedRectangle(cornerRadius: 24, style: .continuous)
                    .fill(colorScheme == .dark ? Color(red: 0.095, green: 0.11, blue: 0.14) : Color(red: 0.91, green: 0.925, blue: 0.945))

                if let preview = store.collagePreview {
                    Image(uiImage: preview)
                        .resizable()
                        .scaledToFit()
                        .padding(14)
                } else if store.isRenderingCollage {
                    ProgressView()
                } else {
                    Button {
                        store.pickFromPhotos(forCollage: true)
                    } label: {
                        Label(store.strings.actionPickGallery, systemImage: "photo.badge.plus")
                            .font(.headline)
                            .padding(.horizontal, 18)
                            .frame(height: 46)
                    }
                    .pixGlassButton(prominent: true)
                    .tint(store.accentColor)
                }
            }
            .frame(height: 290)
            .padding(.horizontal, 16)

            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 10) {
                    Menu {
                        Button {
                            store.pickFromPhotos(forCollage: true)
                        } label: {
                            Label(store.strings.actionGallery, systemImage: "photo.on.rectangle")
                        }
                        Button {
                            store.pickFromFiles(forCollage: true)
                        } label: {
                            Label(store.strings.actionFiles, systemImage: "folder")
                        }
                    } label: {
                        Image(systemName: "plus")
                            .font(.system(size: 18, weight: .semibold))
                            .frame(width: 52, height: 52)
                    }
                    .foregroundStyle(.primary)
                    .pixGlassCircle(interactive: true)

                    ForEach(store.collagePhotos, id: \.id) { photo in
                        ZStack(alignment: .topTrailing) {
                            Group {
                                if let thumb = store.thumbnails[photo.id] {
                                    Image(uiImage: thumb)
                                        .resizable()
                                        .scaledToFill()
                                } else {
                                    Color(.tertiarySystemFill)
                                }
                            }
                            .frame(width: 54, height: 54)
                            .clipShape(RoundedRectangle(cornerRadius: 12, style: .continuous))

                            Button {
                                store.removeCollagePhoto(id: photo.id)
                            } label: {
                                Image(systemName: "xmark.circle.fill")
                                    .font(.system(size: 16))
                                    .symbolRenderingMode(.palette)
                                    .foregroundStyle(.white, .black.opacity(0.65))
                            }
                            .offset(x: 4, y: -4)
                        }
                    }
                }
                .padding(.horizontal, 16)
                .padding(.vertical, 12)
            }

            Form {
                Section(store.strings.collageGrid) {
                    Picker(store.strings.collageGrid, selection: Binding(
                        get: { store.collageSettings.ratio },
                        set: { v in store.haptic("tick"); store.updateCollageSettings { $0.ratio = v } }
                    )) {
                        ForEach(ratios, id: \.self) { ratio in
                            Text(ratio).tag(ratio)
                        }
                    }
                    .pickerStyle(.segmented)

                    Stepper(value: Binding(
                        get: { store.collageSettings.rows },
                        set: { v in store.haptic("tick"); store.updateCollageSettings { $0.rows = v } }
                    ), in: 1...5) {
                        HStack {
                            Text(store.strings.collageRows)
                            Spacer()
                            Text("\(store.collageSettings.rows)").foregroundStyle(.secondary)
                        }
                    }

                    Stepper(value: Binding(
                        get: { store.collageSettings.columns },
                        set: { v in store.haptic("tick"); store.updateCollageSettings { $0.columns = v } }
                    ), in: 1...5) {
                        HStack {
                            Text(store.strings.collageColumns)
                            Spacer()
                            Text("\(store.collageSettings.columns)").foregroundStyle(.secondary)
                        }
                    }
                }

                Section(store.strings.collageSpacingSection) {
                    Stepper(value: Binding(
                        get: { store.collageSettings.spacing },
                        set: { v in store.haptic("tick"); store.updateCollageSettings { $0.spacing = v } }
                    ), in: 0...300, step: 10) {
                        HStack {
                            Text(store.strings.collageGap)
                            Spacer()
                            Text("\(store.collageSettings.spacing) px").foregroundStyle(.secondary)
                        }
                    }

                    Stepper(value: Binding(
                        get: { store.collageSettings.paddingTop },
                        set: { v in
                            store.haptic("tick")
                            store.updateCollageSettings {
                                $0.paddingTop = v
                                $0.paddingBottom = v
                                $0.paddingLeft = v
                                $0.paddingRight = v
                            }
                        }
                    ), in: 0...400, step: 20) {
                        HStack {
                            Text(store.strings.collageOuterMargin)
                            Spacer()
                            Text("\(store.collageSettings.paddingTop) px").foregroundStyle(.secondary)
                        }
                    }

                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack(spacing: 10) {
                            ForEach(store.colorPresets, id: \.self) { hex in
                                let selected = store.collageSettings.backgroundColor.lowercased() == hex.lowercased()
                                Button {
                                    store.haptic("tick")
                                    store.updateCollageSettings { $0.backgroundColor = hex }
                                } label: {
                                    Circle()
                                        .fill(Color(hex: hex))
                                        .frame(width: 28, height: 28)
                                        .overlay { Circle().strokeBorder(Color.primary.opacity(0.22), lineWidth: 1) }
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
                    .padding(.vertical, 4)
                }
            }
            .pixSoftScrollEdge()
        }
        .background((colorScheme == .dark ? Color(red: 0.055, green: 0.065, blue: 0.085) : Color(.systemGroupedBackground)).ignoresSafeArea())
    }
}
