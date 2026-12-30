import SwiftUI
import PixframeKit

struct LightboxView: View {
    @ObservedObject var store: PixframeStore
    @Binding var isPresented: Bool

    @State private var darkBackdrop = true
    @State private var scale: CGFloat = 1.0
    @State private var lastScale: CGFloat = 1.0
    @State private var offset: CGSize = .zero
    @State private var lastOffset: CGSize = .zero
    @State private var pagedId: String = ""

    var body: some View {
        ZStack {
            (darkBackdrop ? Color.black : Color(red: 0.94, green: 0.95, blue: 0.96))
                .ignoresSafeArea()

            TabView(selection: $pagedId) {
                ForEach(store.photos, id: \.id) { photo in
                    ZStack {
                        if let img = store.previews[photo.id] ?? store.thumbnails[photo.id] {
                            Image(uiImage: img)
                                .resizable()
                                .scaledToFit()
                                .scaleEffect(photo.id == pagedId ? scale : 1.0)
                                .offset(photo.id == pagedId ? offset : .zero)
                                .gesture(
                                    MagnificationGesture()
                                        .onChanged { value in
                                            let next = min(max(lastScale * value, 1.0), 4.0)
                                            scale = next
                                            if next <= 1.01 {
                                                offset = .zero
                                                lastOffset = .zero
                                            }
                                        }
                                        .onEnded { _ in
                                            lastScale = scale
                                        }
                                )
                                .simultaneousGesture(
                                    DragGesture()
                                        .onChanged { value in
                                            guard scale > 1.05 else { return }
                                            offset = CGSize(
                                                width: lastOffset.width + value.translation.width,
                                                height: lastOffset.height + value.translation.height
                                            )
                                        }
                                        .onEnded { _ in
                                            lastOffset = offset
                                        }
                                )
                                .onTapGesture(count: 2) {
                                    store.haptic("tick")
                                    withAnimation(.snappy(duration: 0.25)) {
                                        if scale > 1.2 {
                                            scale = 1.0
                                            lastScale = 1.0
                                            offset = .zero
                                            lastOffset = .zero
                                        } else {
                                            scale = 2.4
                                            lastScale = 2.4
                                        }
                                    }
                                }
                                .padding(12)
                        } else {
                            ProgressView()
                                .tint(darkBackdrop ? .white : .primary)
                        }
                    }
                    .tag(photo.id)
                }
            }
            .tabViewStyle(.page(indexDisplayMode: .never))

            VStack {
                LiquidGlassGroup(spacing: 10) {
                    HStack(spacing: 10) {
                        if let photo = store.selectedPhoto {
                            VStack(alignment: .leading, spacing: 1) {
                                Text(photo.fileName)
                                    .font(.system(size: 13, weight: .semibold))
                                    .lineLimit(1)
                                Text("\(photo.width) × \(photo.height)")
                                    .font(.system(size: 11, weight: .medium))
                                    .foregroundStyle(.secondary)
                            }
                            .padding(.horizontal, 14)
                            .frame(height: 44)
                            .pixGlassCapsule(interactive: false)
                        }

                        Spacer()

                        HStack(spacing: 2) {
                            Button {
                                store.haptic("tick")
                                withAnimation(.easeInOut(duration: 0.2)) {
                                    darkBackdrop.toggle()
                                }
                            } label: {
                                Image(systemName: "circle.lefthalf.filled")
                                    .frame(width: 40, height: 40)
                            }
                            .accessibilityLabel(store.strings.actionToggleBackdrop)

                            Button {
                                store.saveCurrentPhoto()
                            } label: {
                                Image(systemName: "arrow.down.to.line")
                                    .frame(width: 40, height: 40)
                            }
                            .accessibilityLabel(store.strings.actionSave)

                            Button {
                                store.shareCurrentPhoto()
                            } label: {
                                Image(systemName: "square.and.arrow.up")
                                    .frame(width: 40, height: 40)
                            }
                            .accessibilityLabel(store.strings.actionShareCurrent)

                            Button {
                                store.haptic("collapse")
                                isPresented = false
                            } label: {
                                Image(systemName: "xmark")
                                    .font(.system(size: 15, weight: .semibold))
                                    .frame(width: 40, height: 40)
                            }
                            .accessibilityLabel(store.strings.actionClose)
                        }
                        .padding(.horizontal, 4)
                        .frame(height: 44)
                        .pixGlassCapsule(interactive: true)
                    }
                    .padding(.horizontal, 16)
                    .padding(.top, 10)
                }
                Spacer()
            }
        }
        .preferredColorScheme(darkBackdrop ? .dark : .light)
        .onAppear {
            pagedId = store.selectedPhotoId ?? store.photos.first?.id ?? ""
        }
        .onChange(of: pagedId) { _, newId in
            if !newId.isEmpty && newId != store.selectedPhotoId {
                scale = 1.0
                lastScale = 1.0
                offset = .zero
                lastOffset = .zero
                store.haptic("tick")
                store.selectPhoto(id: newId)
            }
        }
    }
}
