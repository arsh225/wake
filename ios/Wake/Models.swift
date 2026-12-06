import Foundation

enum Mission: String, Codable, CaseIterable, Identifiable {
    case math, typing

    var id: String { rawValue }
    var title: String { self == .math ? "Math" : "Typing" }
}

enum Difficulty: String, Codable, CaseIterable, Identifiable {
    case easy, medium, hard

    var id: String { rawValue }
    var title: String { rawValue.capitalized }
}

struct Alarm: Identifiable, Codable, Equatable {
    var id: UUID = UUID()
    var hour: Int
    var minute: Int
    var label: String = ""
    /// ISO weekdays: 1 = Monday ... 7 = Sunday. Empty means once.
    var days: Set<Int> = []
    var mission: Mission = .math
    var difficulty: Difficulty = .medium
    var enabled: Bool = true
    var snoozeEnabled: Bool = true
    var theme: Int = 0
    /// Set for one-shot alarms so a fired alarm can be retired on next launch.
    var scheduledFor: Date? = nil

    static let dayLabels = ["Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"]

    var hour12: Int { ((hour + 11) % 12) + 1 }
    var amPm: String { hour < 12 ? "AM" : "PM" }

    func clockText(use24h: Bool) -> String {
        use24h
            ? String(format: "%02d:%02d", hour, minute)
            : String(format: "%d:%02d", hour12, minute)
    }

    func timeText(use24h: Bool) -> String {
        use24h ? clockText(use24h: true) : "\(clockText(use24h: false)) \(amPm)"
    }

    var repeatText: String {
        if days.isEmpty { return "Once" }
        if days.count == 7 { return "Every day" }
        if days == Set(1...5) { return "Weekdays" }
        if days == Set([6, 7]) { return "Weekends" }
        return days.sorted().map { Alarm.dayLabels[$0 - 1] }.joined(separator: " ")
    }

    var nextDate: Date {
        let calendar = Calendar.current
        let now = Date()
        var components = DateComponents()
        components.hour = hour
        components.minute = minute

        if days.isEmpty {
            return calendar.nextDate(
                after: now, matching: components, matchingPolicy: .nextTime
            ) ?? now.addingTimeInterval(3_600)
        }

        var best: Date?
        for iso in days.sorted() {
            var dayComponents = components
            dayComponents.weekday = iso == 7 ? 1 : iso + 1
            if let date = calendar.nextDate(
                after: now, matching: dayComponents, matchingPolicy: .nextTime
            ), date > now {
                if best == nil || date < best! { best = date }
            }
        }
        return best ?? now.addingTimeInterval(3_600)
    }
}

struct Weather: Codable, Equatable {
    let tempC: Int
    let code: Int
    let city: String
    let at: Date
}
