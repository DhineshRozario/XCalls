import SwiftUI
import UIKit

/// The same colours as the Android app.
enum Theme {
    static let primary = color(0x1F2A5C, 0xBAC3FF)
    static let onPrimary = color(0xFFFFFF, 0x17235A)
    static let background = color(0xF7F7FB, 0x121318)
    static let card = color(0xFFFFFF, 0x1E1F26)
    static let onContainer = color(0x0B3D20, 0xD5F2DF)
    static let okContainer = color(0xD5F2DF, 0x1E5133)
    static let errorContainer = color(0xFFDAD4, 0x7D2B20)
    static let onError = color(0x410001, 0xFFDAD4)

    private static func color(_ light: Int, _ dark: Int) -> Color {
        Color(UIColor { traits in
            let hex = traits.userInterfaceStyle == .dark ? dark : light
            return UIColor(red: CGFloat(hex >> 16 & 0xFF) / 255, green: CGFloat(hex >> 8 & 0xFF) / 255,
                           blue: CGFloat(hex & 0xFF) / 255, alpha: 1)
        })
    }
}

/// The filled main button used on cards and sheets.
struct MainButtonStyle: ButtonStyle {
    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .fontWeight(.medium)
            .padding(.horizontal, 24).padding(.vertical, 12)
            .background(Theme.primary, in: Capsule())
            .foregroundColor(Theme.onPrimary)
            .opacity(configuration.isPressed ? 0.7 : 1)
    }
}
