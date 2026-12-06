import SwiftUI
import UIKit

@main
struct WakeApp: App {
    @UIApplicationDelegateAdaptor(AppDelegate.self) private var appDelegate
    @StateObject private var store = AlarmStore.shared

    var body: some Scene {
        WindowGroup {
            RootView()
                .environmentObject(store)
                .preferredColorScheme(.dark)
        }
    }
}

final class AppDelegate: NSObject, UIApplicationDelegate, UNUserNotificationCenterDelegate {
    func application(
        _ application: UIApplication,
        didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]? = nil
    ) -> Bool {
        UNUserNotificationCenter.current().delegate = self
        return true
    }

    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        willPresent notification: UNNotification
    ) async -> UNNotificationPresentationOptions {
        [.banner, .sound, .list]
    }

    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        didReceive response: UNNotificationResponse
    ) async {
        guard let id = response.notification.request.content.userInfo["alarmID"] as? String else {
            return
        }
        await MainActor.run {
            if response.actionIdentifier == "SNOOZE" {
                AlarmStore.shared.snoozeFromNotification(id)
            } else {
                AlarmStore.shared.openFromNotification(id)
            }
        }
    }
}

struct RootView: View {
    @EnvironmentObject private var store: AlarmStore
    @Environment(\.scenePhase) private var scenePhase

    var body: some View {
        HomeView()
            .fullScreenCover(item: $store.ringingAlarm) { alarm in
                RingingView(alarm: alarm)
            }
            .onAppear {
                #if DEBUG
                if ProcessInfo.processInfo.arguments.contains("-demoRing"),
                   let alarm = store.alarms.first {
                    store.ringingAlarm = alarm
                }
                #endif
            }
            .onChange(of: scenePhase) { _, phase in
                guard phase == .active else { return }
                store.refreshWeather()
                Task { await store.refreshNotificationStatus() }
            }
    }
}
