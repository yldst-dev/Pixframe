import SwiftUI
import PixframeKit

struct UpdateModalView: View {
    @ObservedObject var store: PixframeStore
    let info: UpdateInfo

    var body: some View {
        ZStack {
            Color.black.opacity(0.42)
                .ignoresSafeArea()
                .onTapGesture {
                    store.dismissUpdateLater()
                }

            VStack(alignment: .leading, spacing: 18) {
                HStack(spacing: 14) {
                    Image(systemName: "arrow.down.app.fill")
                        .font(.system(size: 26, weight: .semibold))
                        .foregroundStyle(store.accentColor)
                        .frame(width: 52, height: 52)
                        .background(store.accentColor.opacity(0.14), in: RoundedRectangle(cornerRadius: 16, style: .continuous))

                    VStack(alignment: .leading, spacing: 4) {
                        Text(store.strings.updateAvailableTitle)
                            .font(.headline)

                        HStack(spacing: 6) {
                            Text("v\(store.appVersionName)")
                                .font(.caption.weight(.semibold))
                                .padding(.horizontal, 8)
                                .padding(.vertical, 3)
                                .background(Color(.tertiarySystemFill), in: Capsule())

                            Image(systemName: "arrow.right")
                                .font(.caption2.weight(.bold))
                                .foregroundStyle(.secondary)

                            Text(info.tagName)
                                .font(.caption.weight(.semibold))
                                .padding(.horizontal, 8)
                                .padding(.vertical, 3)
                                .background(store.accentColor.opacity(0.16), in: Capsule())
                                .foregroundStyle(store.accentColor)
                        }
                    }
                }

                let notes = info.releaseNotes.trimmingCharacters(in: .whitespacesAndNewlines)
                ScrollView {
                    Text(notes.isEmpty ? store.strings.updateDefaultNotes : notes)
                        .font(.subheadline)
                        .foregroundStyle(.secondary)
                        .frame(maxWidth: .infinity, alignment: .leading)
                }
                .frame(maxHeight: 130)
                .padding(14)
                .background(Color(.secondarySystemGroupedBackground).opacity(0.8), in: RoundedRectangle(cornerRadius: 16, style: .continuous))

                LiquidGlassGroup(spacing: 10) {
                    VStack(spacing: 10) {
                        Button {
                            store.openAltStoreUpdate()
                        } label: {
                            HStack(spacing: 8) {
                                Image(systemName: "arrow.down.circle.fill")
                                Text(store.strings.actionUpdateAltStore)
                                    .font(.system(size: 16, weight: .semibold))
                            }
                            .frame(maxWidth: .infinity)
                            .frame(height: 40)
                        }
                        .pixGlassButton(prominent: true)
                        .tint(store.accentColor)

                        Button {
                            store.openReleasePage()
                        } label: {
                            Text(store.strings.actionOpenReleasePage)
                                .font(.system(size: 15, weight: .semibold))
                                .frame(maxWidth: .infinity)
                                .frame(height: 36)
                        }
                        .pixGlassButton(prominent: false)

                        HStack {
                            Button(store.strings.actionSkipVersion) {
                                store.skipCurrentUpdate()
                            }
                            .font(.subheadline.weight(.medium))
                            .foregroundStyle(.secondary)

                            Spacer()

                            Button(store.strings.actionLater) {
                                store.dismissUpdateLater()
                            }
                            .font(.subheadline.weight(.semibold))
                            .foregroundStyle(store.accentColor)
                        }
                        .padding(.top, 4)
                    }
                }
            }
            .padding(22)
            .pixGlassRoundedRect(cornerRadius: 30, interactive: false)
            .frame(maxWidth: 360)
            .padding(.horizontal, 24)
        }
        .transition(.opacity.combined(with: .scale(scale: 0.96)))
    }
}
