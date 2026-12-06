import SwiftUI

extension Color {
    init(hex: UInt32) {
        self.init(
            .sRGB,
            red: Double((hex >> 16) & 0xFF) / 255,
            green: Double((hex >> 8) & 0xFF) / 255,
            blue: Double(hex & 0xFF) / 255,
            opacity: 1
        )
    }
}

enum Palette {
    static let ink = Color(hex: 0x07090E)
    static let inkElevated = Color(hex: 0x10141F)
    static let inkCard = Color(hex: 0x151B29)
    static let amber = Color(hex: 0xFFB35C)
    static let coral = Color(hex: 0xFF6B5E)
    static let mint = Color(hex: 0x6FE7C0)
    static let textPrimary = Color(hex: 0xF5F1E8)
    static let textMuted = Color(hex: 0x8D96A8)
    static let outline = Color(hex: 0x2A3244)
}

struct AlarmTheme: Identifiable {
    let id: Int
    let name: String
    let top: Color
    let glow: Color
}

let alarmThemes: [AlarmTheme] = [
    AlarmTheme(id: 0, name: "Dawn", top: Color(hex: 0x241706), glow: Palette.amber),
    AlarmTheme(id: 1, name: "Ember", top: Color(hex: 0x2A0E0A), glow: Color(hex: 0xFF6B4A)),
    AlarmTheme(id: 2, name: "Midnight", top: Color(hex: 0x0A1026), glow: Color(hex: 0x5B8CFF)),
    AlarmTheme(id: 3, name: "Forest", top: Color(hex: 0x071A12), glow: Color(hex: 0x4ADE80)),
    AlarmTheme(id: 4, name: "Mono", top: Color(hex: 0x141414), glow: Color(hex: 0xB8B8B8)),
]

func alarmTheme(_ index: Int) -> AlarmTheme {
    alarmThemes[min(max(index, 0), alarmThemes.count - 1)]
}

/// Full-bleed dark background with a themed glow at the top.
struct WakeBackground: View {
    var theme: AlarmTheme = alarmThemes[0]

    var body: some View {
        ZStack(alignment: .top) {
            LinearGradient(
                colors: [theme.top, Palette.ink, Palette.ink],
                startPoint: .top,
                endPoint: .bottom
            )
            RadialGradient(
                colors: [theme.glow.opacity(0.22), .clear],
                center: .top,
                startRadius: 10,
                endRadius: 420
            )
            .frame(height: 520)
        }
        .ignoresSafeArea()
    }
}

struct WakeCard: ViewModifier {
    var padding: CGFloat = 20

    func body(content: Content) -> some View {
        content
            .padding(padding)
            .background(Palette.inkCard.opacity(0.82))
            .clipShape(RoundedRectangle(cornerRadius: 26, style: .continuous))
            .overlay(
                RoundedRectangle(cornerRadius: 26, style: .continuous)
                    .stroke(Color.white.opacity(0.06), lineWidth: 1)
            )
    }
}

extension View {
    func wakeCard(padding: CGFloat = 20) -> some View {
        modifier(WakeCard(padding: padding))
    }
}

struct SectionLabel: View {
    let text: String

    var body: some View {
        Text(text)
            .font(.system(size: 24, weight: .semibold))
            .foregroundStyle(Palette.textPrimary)
    }
}
