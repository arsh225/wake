import SwiftUI
import UIKit

struct HomeView: View {
    @EnvironmentObject private var store: AlarmStore
    @Environment(\.openURL) private var openURL

    @State private var editorOpen = false
    @State private var editingAlarm: Alarm?

    var body: some View {
        ZStack {
            WakeBackground()

            ScrollView {
                VStack(alignment: .leading, spacing: 26) {
                    header
                    clock
                    nextLine
                    weatherPill
                    alarmsSection
                    settingsCard
                }
                .padding(.horizontal, 24)
                .padding(.top, 10)
                .padding(.bottom, 110)
            }
            .scrollIndicators(.hidden)
        }
        .safeAreaInset(edge: .bottom) { newAlarmButton }
        .sheet(isPresented: $editorOpen) {
            AlarmEditorView(alarm: editingAlarm)
                .environmentObject(store)
        }
        .onAppear {
            #if DEBUG
            if ProcessInfo.processInfo.arguments.contains("-demoEditor") {
                editingAlarm = nil
                editorOpen = true
            }
            #endif
        }
        .overlay(alignment: .top) {
            if store.notificationsDenied {
                notificationsBanner
            }
        }
    }

    private var greeting: String {
        switch Calendar.current.component(.hour, from: Date()) {
        case 0..<12: return "Good morning"
        case 12..<17: return "Good afternoon"
        default: return "Good evening"
        }
    }

    private var header: some View {
        HStack(alignment: .center) {
            VStack(alignment: .leading, spacing: 3) {
                Text("WAKE")
                    .font(.system(size: 13, weight: .bold))
                    .tracking(3)
                    .foregroundStyle(Palette.amber)
                Text(greeting)
                    .font(.system(size: 15))
                    .foregroundStyle(Palette.textMuted)
            }
            Spacer()
            HStack(spacing: 6) {
                Circle().fill(Palette.mint).frame(width: 6, height: 6)
                Text("LIVE")
                    .font(.system(size: 11, weight: .bold))
                    .tracking(1)
                    .foregroundStyle(Palette.mint)
            }
            .padding(.horizontal, 11)
            .padding(.vertical, 7)
            .background(Palette.mint.opacity(0.08))
            .clipShape(Capsule())
        }
    }

    private var clock: some View {
        TimelineView(.periodic(from: .now, by: 1)) { context in
            let parts = timeParts(context.date)
            VStack(alignment: .leading, spacing: 6) {
                HStack(alignment: .bottom, spacing: 8) {
                    Text(parts.time)
                        .font(.system(size: 76, weight: .light))
                        .monospacedDigit()
                        .tracking(-2)
                        .foregroundStyle(Palette.textPrimary)
                    if let period = parts.period {
                        Text(period)
                            .font(.system(size: 16, weight: .semibold))
                            .foregroundStyle(Palette.textMuted)
                            .padding(.bottom, 12)
                    }
                }
                Text(context.date.formatted(.dateTime.weekday(.wide).day().month(.wide)))
                    .font(.system(size: 15))
                    .foregroundStyle(Palette.textMuted)
            }
        }
    }

    private var nextLine: some View {
        HStack(spacing: 9) {
            Image(systemName: store.nextAlarm == nil ? "bell.slash" : "alarm")
                .font(.system(size: 14, weight: .semibold))
                .foregroundStyle(Palette.amber)
            if let next = store.nextAlarm {
                Text("Next \(next.timeText(use24h: store.use24h)) · \(next.nextDate.formatted(.relative(presentation: .named)))")
            } else {
                Text("No alarm set")
            }
        }
        .font(.system(size: 15))
        .foregroundStyle(Palette.textPrimary)
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(.horizontal, 16)
        .padding(.vertical, 13)
        .background(Palette.inkElevated)
        .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
    }

    @ViewBuilder
    private var weatherPill: some View {
        if store.weatherEnabled, let weather = store.weather {
            HStack(spacing: 8) {
                Image(systemName: "cloud.sun.fill")
                    .foregroundStyle(Palette.amber)
                Text("\(weather.tempC)° · \(weather.city)")
                    .foregroundStyle(Palette.textPrimary)
            }
            .font(.system(size: 13, weight: .medium))
            .padding(.horizontal, 14)
            .padding(.vertical, 9)
            .background(Color.white.opacity(0.05))
            .clipShape(Capsule())
            .overlay(Capsule().stroke(Color.white.opacity(0.07), lineWidth: 1))
        }
    }

    private var alarmsSection: some View {
        VStack(alignment: .leading, spacing: 14) {
            HStack(alignment: .firstTextBaseline) {
                SectionLabel(text: "Alarms")
                Spacer()
                Text(store.enabledCount == 0 ? "None" : "\(store.enabledCount) on")
                    .font(.system(size: 13, weight: .medium))
                    .foregroundStyle(Palette.textMuted)
            }

            if store.alarms.isEmpty {
                VStack(alignment: .leading, spacing: 6) {
                    Text("Nothing to wake up for yet")
                        .font(.system(size: 16, weight: .semibold))
                        .foregroundStyle(Palette.textPrimary)
                    Text("Set an alarm with a mission you can't snooze through.")
                        .font(.system(size: 14))
                        .foregroundStyle(Palette.textMuted)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                .wakeCard()
            } else {
                ForEach(store.alarms) { alarm in
                    AlarmRow(
                        alarm: alarm,
                        use24h: store.use24h,
                        onToggle: { store.setEnabled(alarm, enabled: $0) },
                        onTap: {
                            editingAlarm = alarm
                            editorOpen = true
                        }
                    )
                }
            }
        }
    }

    private var settingsCard: some View {
        VStack(spacing: 0) {
            SettingsRow(
                title: "24-hour time",
                subtitle: store.use24h ? "17:15" : "5:15 PM",
                isOn: Binding(
                    get: { store.use24h },
                    set: { store.setUse24h($0) }
                )
            )
            Divider().overlay(Palette.outline)
            SettingsRow(
                title: "Weather after alarms",
                subtitle: store.weatherEnabled
                    ? "Temperature and city when you dismiss"
                    : "Off",
                isOn: Binding(
                    get: { store.weatherEnabled },
                    set: { store.setWeatherEnabled($0) }
                )
            )
        }
        .wakeCard(padding: 0)
    }

    private var newAlarmButton: some View {
        Button {
            editingAlarm = nil
            editorOpen = true
        } label: {
            HStack(spacing: 8) {
                Image(systemName: "plus")
                Text("New alarm")
            }
            .font(.system(size: 17, weight: .semibold))
            .foregroundStyle(Palette.ink)
            .frame(maxWidth: .infinity)
            .frame(height: 56)
            .background(Palette.amber)
            .clipShape(Capsule())
        }
        .padding(.horizontal, 24)
        .padding(.bottom, 6)
        .background(
            LinearGradient(
                colors: [.clear, Palette.ink],
                startPoint: .top,
                endPoint: .bottom
            )
            .ignoresSafeArea()
        )
    }

    private var notificationsBanner: some View {
        Button {
            if let url = URL(string: UIApplication.openSettingsURLString) {
                openURL(url)
            }
        } label: {
            HStack(spacing: 8) {
                Image(systemName: "bell.slash.fill")
                Text("Notifications are off — alarms can't ring. Open Settings")
                    .multilineTextAlignment(.leading)
            }
            .font(.system(size: 13, weight: .medium))
            .foregroundStyle(Palette.ink)
            .padding(.horizontal, 16)
            .padding(.vertical, 11)
            .background(Palette.coral)
            .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
            .padding(.horizontal, 20)
            .padding(.top, 6)
        }
    }

    private func timeParts(_ date: Date) -> (time: String, period: String?) {
        let components = Calendar.current.dateComponents([.hour, .minute], from: date)
        let hour = components.hour ?? 0
        let minute = components.minute ?? 0
        if store.use24h {
            return (String(format: "%02d:%02d", hour, minute), nil)
        }
        let hour12 = ((hour + 11) % 12) + 1
        return (String(format: "%d:%02d", hour12, minute), hour < 12 ? "AM" : "PM")
    }
}

private struct AlarmRow: View {
    let alarm: Alarm
    let use24h: Bool
    let onToggle: (Bool) -> Void
    let onTap: () -> Void

    var body: some View {
        HStack(spacing: 12) {
            VStack(alignment: .leading, spacing: 5) {
                HStack(alignment: .firstTextBaseline, spacing: 4) {
                    Text(alarm.clockText(use24h: use24h))
                        .font(.system(size: 34, weight: .light))
                        .monospacedDigit()
                        .foregroundStyle(Palette.textPrimary)
                    if !use24h {
                        Text(alarm.amPm)
                            .font(.system(size: 12, weight: .semibold))
                            .foregroundStyle(Palette.textMuted)
                    }
                }
                HStack(spacing: 5) {
                    if !alarm.label.isEmpty {
                        Text(alarm.label)
                            .foregroundStyle(Palette.textPrimary.opacity(0.85))
                    }
                    Text("\(alarm.repeatText) · \(alarm.mission.title) · \(alarm.difficulty.title)")
                        .foregroundStyle(Palette.textMuted)
                }
                .font(.system(size: 13))
                .lineLimit(1)
            }
            Spacer(minLength: 4)
            Toggle(
                "",
                isOn: Binding(get: { alarm.enabled }, set: onToggle)
            )
            .labelsHidden()
            .tint(Palette.amber)
        }
        .padding(16)
        .background(Palette.inkCard.opacity(alarm.enabled ? 0.9 : 0.5))
        .clipShape(RoundedRectangle(cornerRadius: 20, style: .continuous))
        .overlay(
            RoundedRectangle(cornerRadius: 20, style: .continuous)
                .stroke(Color.white.opacity(0.05), lineWidth: 1)
        )
        .contentShape(RoundedRectangle(cornerRadius: 20, style: .continuous))
        .onTapGesture(perform: onTap)
    }
}

private struct SettingsRow: View {
    let title: String
    let subtitle: String
    @Binding var isOn: Bool

    var body: some View {
        HStack(spacing: 12) {
            VStack(alignment: .leading, spacing: 4) {
                Text(title)
                    .font(.system(size: 15, weight: .semibold))
                    .foregroundStyle(Palette.textPrimary)
                Text(subtitle)
                    .font(.system(size: 13))
                    .foregroundStyle(Palette.textMuted)
            }
            Spacer()
            Toggle("", isOn: $isOn)
                .labelsHidden()
                .tint(Palette.amber)
        }
        .padding(.horizontal, 18)
        .padding(.vertical, 15)
    }
}
