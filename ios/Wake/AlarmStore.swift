import Foundation
import UserNotifications

@MainActor
final class AlarmStore: ObservableObject {
    static let shared = AlarmStore()

    @Published private(set) var alarms: [Alarm] = []
    @Published var use24h: Bool
    @Published var weatherEnabled: Bool
    @Published var weather: Weather?
    @Published var dismissedAt: Date
    @Published var ringingAlarm: Alarm?
    @Published var notificationsDenied = false

    private let defaults = UserDefaults.standard

    private enum Key {
        static let alarms = "wake.alarms"
        static let use24h = "wake.use24h"
        static let weatherEnabled = "wake.weatherEnabled"
        static let weather = "wake.weather"
        static let dismissedAt = "wake.dismissedAt"
    }

    private init() {
        let savedUse24h = defaults.object(forKey: Key.use24h) as? Bool
        use24h = savedUse24h ?? Self.systemUses24h
        weatherEnabled = defaults.bool(forKey: Key.weatherEnabled)
        dismissedAt = Date(timeIntervalSince1970: defaults.double(forKey: Key.dismissedAt))

        if let raw = defaults.string(forKey: Key.alarms),
           let data = raw.data(using: .utf8),
           let decoded = try? JSONDecoder().decode([Alarm].self, from: data) {
            alarms = decoded.sorted(by: Self.sort)
        }
        if let raw = defaults.string(forKey: Key.weather),
           let data = raw.data(using: .utf8) {
            weather = try? JSONDecoder().decode(Weather.self, from: data)
        }

        // A one-shot alarm that already fired must not come back tomorrow.
        var retired = false
        let cutoff = Date().addingTimeInterval(-60)
        for index in alarms.indices
        where alarms[index].days.isEmpty && alarms[index].enabled {
            if let scheduledFor = alarms[index].scheduledFor, scheduledFor < cutoff {
                alarms[index].enabled = false
                alarms[index].scheduledFor = nil
                retired = true
            }
        }
        if retired { persistAlarms() }

        NotificationManager.shared.configure()
        rescheduleAll()

        Task { await refreshNotificationStatus() }
        if weatherEnabled, WeatherService.shared.isAuthorized {
            refreshWeather()
        }
    }

    static var systemUses24h: Bool {
        let format = DateFormatter.dateFormat(fromTemplate: "j", options: 0, locale: .current) ?? "h"
        return !format.contains("a")
    }

    var nextAlarm: Alarm? {
        alarms.filter(\.enabled).min { $0.nextDate < $1.nextDate }
    }

    var enabledCount: Int {
        alarms.filter(\.enabled).count
    }

    func save(_ alarm: Alarm) {
        var alarm = alarm
        alarm.scheduledFor = alarm.enabled && alarm.days.isEmpty ? alarm.nextDate : nil

        if let index = alarms.firstIndex(where: { $0.id == alarm.id }) {
            alarms[index] = alarm
        } else {
            alarms.append(alarm)
        }
        alarms.sort(by: Self.sort)
        persistAlarms()
        NotificationManager.shared.schedule(alarm, use24h: use24h)
        Task { await NotificationManager.shared.requestPermission() }
    }

    func setEnabled(_ alarm: Alarm, enabled: Bool) {
        var updated = alarm
        updated.enabled = enabled
        save(updated)
    }

    func delete(_ alarm: Alarm) {
        alarms.removeAll { $0.id == alarm.id }
        persistAlarms()
        NotificationManager.shared.cancel(alarm)
    }

    func setUse24h(_ value: Bool) {
        use24h = value
        defaults.set(value, forKey: Key.use24h)
        rescheduleAll()
    }

    func setWeatherEnabled(_ value: Bool) {
        weatherEnabled = value
        defaults.set(value, forKey: Key.weatherEnabled)
        if value {
            refreshWeather(force: true)
        } else {
            weather = nil
            defaults.removeObject(forKey: Key.weather)
        }
    }

    func refreshWeather(force: Bool = false) {
        guard weatherEnabled else { return }
        if !force, let weather,
           weather.at > dismissedAt,
           Date().timeIntervalSince(weather.at) < 900 {
            return
        }
        WeatherService.shared.fetch { [weak self] fetched in
            guard let self, let fetched else { return }
            self.weather = fetched
            if let data = try? JSONEncoder().encode(fetched),
               let raw = String(data: data, encoding: .utf8) {
                self.defaults.set(raw, forKey: Key.weather)
            }
        }
    }

    func markDismissed() {
        dismissedAt = Date()
        defaults.set(dismissedAt.timeIntervalSince1970, forKey: Key.dismissedAt)
        refreshWeather(force: true)
    }

    func openFromNotification(_ id: String) {
        guard let uuid = UUID(uuidString: id),
              let alarm = alarms.first(where: { $0.id == uuid }) else { return }
        if alarm.days.isEmpty, alarm.enabled {
            var updated = alarm
            updated.enabled = false
            updated.scheduledFor = nil
            save(updated)
        }
        ringingAlarm = alarm
    }

    func snoozeFromNotification(_ id: String) {
        guard let uuid = UUID(uuidString: id),
              let alarm = alarms.first(where: { $0.id == uuid }) else { return }
        NotificationManager.shared.snooze(alarm, use24h: use24h)
    }

    func refreshNotificationStatus() async {
        let settings = await UNUserNotificationCenter.current().notificationSettings()
        notificationsDenied = settings.authorizationStatus == .denied
    }

    private func rescheduleAll() {
        // Repeating alarms are idempotent to re-add; one-shot alarms keep their
        // existing pending notification so they do not slide to a later date.
        for alarm in alarms where !alarm.days.isEmpty {
            NotificationManager.shared.schedule(alarm, use24h: use24h)
        }
    }

    private func persistAlarms() {
        guard let data = try? JSONEncoder().encode(alarms),
              let raw = String(data: data, encoding: .utf8) else { return }
        defaults.set(raw, forKey: Key.alarms)
    }

    private static func sort(_ lhs: Alarm, _ rhs: Alarm) -> Bool {
        lhs.hour == rhs.hour ? lhs.minute < rhs.minute : lhs.hour < rhs.hour
    }
}
