import Foundation
import UserNotifications

final class NotificationManager {
    static let shared = NotificationManager()

    private let center = UNUserNotificationCenter.current()

    private init() {}

    func configure() {
        let snooze = UNNotificationAction(identifier: "SNOOZE", title: "Snooze 5 min", options: [])
        let category = UNNotificationCategory(
            identifier: "ALARM",
            actions: [snooze],
            intentIdentifiers: [],
            options: []
        )
        center.setNotificationCategories([category])
    }

    @discardableResult
    func requestPermission() async -> Bool {
        (try? await center.requestAuthorization(options: [.alert, .sound, .badge])) ?? false
    }

    func schedule(_ alarm: Alarm, use24h: Bool) {
        cancel(alarm)
        guard alarm.enabled else { return }

        let content = UNMutableNotificationContent()
        var title = alarm.timeText(use24h: use24h)
        if !alarm.label.isEmpty { title += " · \(alarm.label)" }
        content.title = title
        content.body = "\(alarm.mission.title) · \(alarm.difficulty.title) — tap to dismiss"
        content.sound = .default
        content.categoryIdentifier = "ALARM"
        content.interruptionLevel = .timeSensitive
        content.userInfo = ["alarmID": alarm.id.uuidString]

        if alarm.days.isEmpty {
            let components = DateComponents(hour: alarm.hour, minute: alarm.minute)
            add(
                id: "alarm-\(alarm.id.uuidString)",
                content: content,
                trigger: UNCalendarNotificationTrigger(dateMatching: components, repeats: false)
            )
        } else {
            for iso in alarm.days {
                var components = DateComponents()
                components.weekday = iso == 7 ? 1 : iso + 1
                components.hour = alarm.hour
                components.minute = alarm.minute
                add(
                    id: "alarm-\(alarm.id.uuidString)-\(iso)",
                    content: content,
                    trigger: UNCalendarNotificationTrigger(dateMatching: components, repeats: true)
                )
            }
        }
    }

    func snooze(_ alarm: Alarm, use24h: Bool) {
        let content = UNMutableNotificationContent()
        content.title = "Snoozed · \(alarm.timeText(use24h: use24h))"
        content.body = "\(alarm.mission.title) · \(alarm.difficulty.title) — tap to dismiss"
        content.sound = .default
        content.categoryIdentifier = "ALARM"
        content.interruptionLevel = .timeSensitive
        content.userInfo = ["alarmID": alarm.id.uuidString]

        add(
            id: "snooze-\(alarm.id.uuidString)-\(Int(Date().timeIntervalSince1970))",
            content: content,
            trigger: UNTimeIntervalNotificationTrigger(timeInterval: 300, repeats: false)
        )
    }

    func cancel(_ alarm: Alarm) {
        var ids = (1...7).map { "alarm-\(alarm.id.uuidString)-\($0)" }
        ids.append("alarm-\(alarm.id.uuidString)")
        center.removePendingNotificationRequests(withIdentifiers: ids)
        center.removeDeliveredNotifications(withIdentifiers: ids)
    }

    func cancelAll() {
        center.removeAllPendingNotificationRequests()
    }

    private func add(id: String, content: UNMutableNotificationContent, trigger: UNNotificationTrigger) {
        let request = UNNotificationRequest(identifier: id, content: content, trigger: trigger)
        center.add(request)
    }
}
