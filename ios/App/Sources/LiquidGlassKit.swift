import SwiftUI

enum PixAccent: String, CaseIterable, Codable, Identifiable {
    case cobalt = "COBALT"
    case sage = "SAGE"
    case terracotta = "TERRACOTTA"
    case plum = "PLUM"
    case slate = "SLATE"

    var id: String { rawValue }

    var color: Color {
        switch self {
        case .cobalt: return Color(red: 0.16, green: 0.36, blue: 0.72)
        case .sage: return Color(red: 0.18, green: 0.48, blue: 0.36)
        case .terracotta: return Color(red: 0.74, green: 0.31, blue: 0.21)
        case .plum: return Color(red: 0.49, green: 0.26, blue: 0.62)
        case .slate: return Color(red: 0.28, green: 0.35, blue: 0.45)
        }
    }
}

struct LiquidGlassGroup<Content: View>: View {
    let spacing: CGFloat
    @ViewBuilder let content: () -> Content

    init(spacing: CGFloat = 12, @ViewBuilder content: @escaping () -> Content) {
        self.spacing = spacing
        self.content = content
    }

    var body: some View {
        #if compiler(>=6.2)
        if #available(iOS 26.0, *) {
            GlassEffectContainer(spacing: spacing) {
                content()
            }
        } else {
            content()
        }
        #else
        content()
        #endif
    }
}

extension View {
    @ViewBuilder
    func pixGlassCapsule(interactive: Bool = true, tint: Color? = nil) -> some View {
        #if compiler(>=6.2)
        if #available(iOS 26.0, *) {
            let base = Glass.regular
            let tinted = tint.map { base.tint($0) } ?? base
            let resolved = interactive ? tinted.interactive() : tinted
            self.glassEffect(resolved, in: .capsule)
        } else {
            pixFallbackCapsule(tint: tint)
        }
        #else
        pixFallbackCapsule(tint: tint)
        #endif
    }

    private func pixFallbackCapsule(tint: Color?) -> some View {
        self.background {
            Capsule()
                .fill(.ultraThinMaterial)
                .overlay {
                    if let tint {
                        Capsule().fill(tint.opacity(0.18))
                    }
                }
                .overlay {
                    Capsule().strokeBorder(Color.primary.opacity(0.1), lineWidth: 0.6)
                }
        }
    }

    @ViewBuilder
    func pixGlassCircle(interactive: Bool = true, tint: Color? = nil) -> some View {
        #if compiler(>=6.2)
        if #available(iOS 26.0, *) {
            let base = Glass.regular
            let tinted = tint.map { base.tint($0) } ?? base
            let resolved = interactive ? tinted.interactive() : tinted
            self.glassEffect(resolved, in: .circle)
        } else {
            pixFallbackCircle(tint: tint)
        }
        #else
        pixFallbackCircle(tint: tint)
        #endif
    }

    private func pixFallbackCircle(tint: Color?) -> some View {
        self.background {
            Circle()
                .fill(.ultraThinMaterial)
                .overlay {
                    if let tint {
                        Circle().fill(tint.opacity(0.18))
                    }
                }
                .overlay {
                    Circle().strokeBorder(Color.primary.opacity(0.1), lineWidth: 0.6)
                }
        }
    }

    @ViewBuilder
    func pixGlassRoundedRect(cornerRadius: CGFloat = 24, interactive: Bool = false, tint: Color? = nil) -> some View {
        #if compiler(>=6.2)
        if #available(iOS 26.0, *) {
            let base = Glass.regular
            let tinted = tint.map { base.tint($0) } ?? base
            let resolved = interactive ? tinted.interactive() : tinted
            self.glassEffect(resolved, in: .rect(cornerRadius: cornerRadius))
        } else {
            pixFallbackRoundedRect(cornerRadius: cornerRadius, tint: tint)
        }
        #else
        pixFallbackRoundedRect(cornerRadius: cornerRadius, tint: tint)
        #endif
    }

    private func pixFallbackRoundedRect(cornerRadius: CGFloat, tint: Color?) -> some View {
        self.background {
            RoundedRectangle(cornerRadius: cornerRadius, style: .continuous)
                .fill(.regularMaterial)
                .overlay {
                    if let tint {
                        RoundedRectangle(cornerRadius: cornerRadius, style: .continuous)
                            .fill(tint.opacity(0.14))
                    }
                }
                .overlay {
                    RoundedRectangle(cornerRadius: cornerRadius, style: .continuous)
                        .strokeBorder(Color.primary.opacity(0.1), lineWidth: 0.6)
                }
        }
    }

    @ViewBuilder
    func pixGlassButton(prominent: Bool = false) -> some View {
        #if compiler(>=6.2)
        if #available(iOS 26.0, *) {
            if prominent {
                self.buttonStyle(.glassProminent)
            } else {
                self.buttonStyle(.glass)
            }
        } else {
            pixFallbackButton(prominent: prominent)
        }
        #else
        pixFallbackButton(prominent: prominent)
        #endif
    }

    @ViewBuilder
    private func pixFallbackButton(prominent: Bool) -> some View {
        if prominent {
            self
                .buttonStyle(.borderedProminent)
                .buttonBorderShape(.capsule)
        } else {
            self
                .buttonStyle(.bordered)
                .buttonBorderShape(.capsule)
        }
    }

    @ViewBuilder
    func pixSoftScrollEdge() -> some View {
        #if compiler(>=6.2)
        if #available(iOS 26.0, *) {
            self.scrollEdgeEffectStyle(.soft, for: .all)
        } else {
            self
        }
        #else
        self
        #endif
    }
}

struct PixframeLogoMark: View {
    var color: Color = .primary
    var size: CGFloat = 46

    var body: some View {
        Canvas { context, canvasSize in
            let s = min(canvasSize.width, canvasSize.height) / 24.0
            let ox = (canvasSize.width - 24.0 * s) / 2.0
            let oy = (canvasSize.height - 24.0 * s) / 2.0

            func rect(_ x: CGFloat, _ y: CGFloat, _ w: CGFloat, _ h: CGFloat) -> CGRect {
                CGRect(x: ox + x * s, y: oy + y * s, width: w * s, height: h * s)
            }

            let outerStroke = Path { path in
                path.addRect(rect(1.5, 1.5, 21.0, 21.0))
            }
            context.stroke(outerStroke, with: .color(color), lineWidth: 2.1 * s)

            let upperL = Path { path in
                path.addRect(rect(6.0, 6.0, 7.2, 2.2))
                path.addRect(rect(6.0, 6.0, 2.2, 7.2))
            }
            context.fill(upperL, with: .color(color))

            let lowerL = Path { path in
                path.addRect(rect(10.8, 15.8, 7.2, 2.2))
                path.addRect(rect(15.8, 10.8, 2.2, 7.2))
            }
            context.fill(lowerL, with: .color(color))

            let center = Path { path in
                path.addRect(rect(10.1, 10.1, 3.8, 3.8))
            }
            context.fill(center, with: .color(color))
        }
        .frame(width: size, height: size)
        .accessibilityLabel("Pixframe")
    }
}

extension Color {
    init(hex: String) {
        let cleaned = hex.trimmingCharacters(in: CharacterSet.alphanumerics.inverted)
        var value: UInt64 = 0
        Scanner(string: cleaned).scanHexInt64(&value)
        let r, g, b: Double
        switch cleaned.count {
        case 3:
            r = Double((value >> 8) & 0xF) / 15.0
            g = Double((value >> 4) & 0xF) / 15.0
            b = Double(value & 0xF) / 15.0
        case 6:
            r = Double((value >> 16) & 0xFF) / 255.0
            g = Double((value >> 8) & 0xFF) / 255.0
            b = Double(value & 0xFF) / 255.0
        default:
            r = 1.0
            g = 1.0
            b = 1.0
        }
        self.init(red: r, green: g, blue: b)
    }
}
