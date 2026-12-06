import SwiftUI

struct AlarmEditorView: View {
    @EnvironmentObject private var store: AlarmStore
    @Environment(\.dismiss) private var dismiss

    @State private var draft: Alarm
    private let isNew: Bool

    init(alarm: Alarm?) {
        if let alarm {
            _draft = State(initialValue: alarm)
            isNew = false
        } else {
            let soon = Calendar.current.date(byAdding: .minute, value: 5, to: Date()) ?? Date()
            let parts = Calendar.current.dateComponents([.hour, .minute], from: soon)
            _draft = State(initialValue: Alarm(hour: parts.hour ?? 7, minute: parts.minute ?? 0))
            isNew = true
        }
    }

    var body: some View {
        NavigationStack {
            ZStack {
                WakeBackground(theme: alarmTheme(draft.theme))
                ScrollView {
                    VStack(spacing: 18) {
                        timeCard
                        detailsCard
                        repeatCard
                        missionCard
                        themeCard
                        if !isNew { deleteButton }
                    }
                    .padding(24)
                }
                .scrollIndicators(.hidden)
            }
            .navigationTitle(isNew ? "New alarm" : "Edit alarm")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Cancel") { dismiss() }
                        .foregroundStyle(Palette.textMuted)
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button("Save") {
                        store.save(draft)
                        dismiss()
                    }
                    .fontWeight(.semibold)
                    .foregroundStyle(Palette.amber)
                }
            }
        }
        .preferredColorScheme(.dark)
    }

    private var timeCard: some View {
        VStack(spacing: 0) {
            HStack(spacing: 0) {
                Picker("Hour", selection: hourBinding) {
                    ForEach(hourValues, id: \.self) { hour in
                        Text(hourLabel(hour)).tag(hour)
                    }
                }
                .pickerStyle(.wheel)
                .frame(maxWidth: .infinity)
                .clipped()

                Text(":")
                    .font(.system(size: 32, weight: .light))
                    .foregroundStyle(Palette.textPrimary)
                    .padding(.horizontal, 2)

                Picker("Minute", selection: $draft.minute) {
                    ForEach(0..<60, id: \.self) { minute in
                        Text(String(format: "%02d", minute)).tag(minute)
                    }
                }
                .pickerStyle(.wheel)
                .frame(width: 92)
                .clipped()

                if !store.use24h {
                    Picker("Period", selection: periodBinding) {
                        Text("AM").tag(0)
                        Text("PM").tag(1)
                    }
                    .pickerStyle(.wheel)
                    .frame(width: 72)
                    .clipped()
                }
            }
            .frame(height: 150)
            .padding(.horizontal, 8)

            Text(draft.timeText(use24h: store.use24h))
                .font(.system(size: 13, weight: .medium))
                .foregroundStyle(Palette.textMuted)
                .padding(.bottom, 14)
        }
        .wakeCard(padding: 8)
    }

    private var detailsCard: some View {
        VStack(alignment: .leading, spacing: 14) {
            Text("LABEL")
                .font(.system(size: 11, weight: .bold))
                .tracking(1.4)
                .foregroundStyle(Palette.textMuted)
            TextField("Time to wake up", text: $draft.label)
                .font(.system(size: 16))
                .foregroundStyle(Palette.textPrimary)
                .padding(.horizontal, 14)
                .padding(.vertical, 13)
                .background(Palette.inkElevated)
                .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))

            Toggle(isOn: $draft.snoozeEnabled) {
                VStack(alignment: .leading, spacing: 3) {
                    Text("Allow snooze")
                        .font(.system(size: 15, weight: .semibold))
                        .foregroundStyle(Palette.textPrimary)
                    Text("One 5-minute snooze per ring")
                        .font(.system(size: 13))
                        .foregroundStyle(Palette.textMuted)
                }
            }
            .tint(Palette.amber)
        }
        .wakeCard()
    }

    private var repeatCard: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack {
                Text("REPEAT")
                    .font(.system(size: 11, weight: .bold))
                    .tracking(1.4)
                    .foregroundStyle(Palette.textMuted)
                Spacer()
                Text(draft.repeatText)
                    .font(.system(size: 12, weight: .medium))
                    .foregroundStyle(Palette.amber)
            }
            HStack(spacing: 5) {
                ForEach(1...7, id: \.self) { day in
                    let selected = draft.days.contains(day)
                    Button {
                        if selected {
                            draft.days.remove(day)
                        } else {
                            draft.days.insert(day)
                        }
                    } label: {
                        Text(Alarm.dayLabels[day - 1])
                            .font(.system(size: 11, weight: .semibold))
                            .frame(maxWidth: .infinity)
                            .frame(height: 36)
                            .background(selected ? Palette.amber : Palette.inkElevated)
                            .foregroundStyle(selected ? Palette.ink : Palette.textMuted)
                            .clipShape(RoundedRectangle(cornerRadius: 10, style: .continuous))
                    }
                    .buttonStyle(.plain)
                }
            }
        }
        .wakeCard()
    }

    private var missionCard: some View {
        VStack(alignment: .leading, spacing: 14) {
            Text("MISSION")
                .font(.system(size: 11, weight: .bold))
                .tracking(1.4)
                .foregroundStyle(Palette.textMuted)

            Picker("Mission", selection: $draft.mission) {
                ForEach(Mission.allCases) { mission in
                    Text(mission.title).tag(mission)
                }
            }
            .pickerStyle(.segmented)

            Picker("Difficulty", selection: $draft.difficulty) {
                ForEach(Difficulty.allCases) { difficulty in
                    Text(difficulty.title).tag(difficulty)
                }
            }
            .pickerStyle(.segmented)
        }
        .wakeCard()
    }

    private var themeCard: some View {
        VStack(alignment: .leading, spacing: 14) {
            Text("THEME")
                .font(.system(size: 11, weight: .bold))
                .tracking(1.4)
                .foregroundStyle(Palette.textMuted)

            HStack(spacing: 12) {
                ForEach(alarmThemes) { theme in
                    Button {
                        draft.theme = theme.id
                    } label: {
                        ZStack {
                            LinearGradient(
                                colors: [theme.top, theme.glow.opacity(0.75)],
                                startPoint: .topLeading,
                                endPoint: .bottomTrailing
                            )
                            if draft.theme == theme.id {
                                Image(systemName: "checkmark")
                                    .font(.system(size: 15, weight: .bold))
                                    .foregroundStyle(Palette.textPrimary)
                            }
                        }
                        .frame(width: 52, height: 52)
                        .clipShape(Circle())
                        .overlay(
                            Circle().stroke(
                                draft.theme == theme.id ? Palette.textPrimary : Color.white.opacity(0.12),
                                lineWidth: draft.theme == theme.id ? 2 : 1
                            )
                        )
                    }
                    .buttonStyle(.plain)
                }
            }

            Text(alarmTheme(draft.theme).name)
                .font(.system(size: 13, weight: .medium))
                .foregroundStyle(Palette.textMuted)
        }
        .wakeCard()
    }

    private var deleteButton: some View {
        Button(role: .destructive) {
            store.delete(draft)
            dismiss()
        } label: {
            Text("Delete alarm")
                .font(.system(size: 15, weight: .semibold))
                .frame(maxWidth: .infinity)
                .frame(height: 50)
                .background(Palette.coral.opacity(0.12))
                .foregroundStyle(Palette.coral)
                .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
        }
        .buttonStyle(.plain)
    }

    private var hourValues: [Int] {
        store.use24h ? Array(0..<24) : [12] + Array(1..<12)
    }

    private func hourLabel(_ hour: Int) -> String {
        store.use24h ? String(format: "%02d", hour) : "\(hour)"
    }

    private var hourBinding: Binding<Int> {
        Binding(
            get: {
                store.use24h ? draft.hour : draft.hour12
            },
            set: { value in
                if store.use24h {
                    draft.hour = value
                } else {
                    let isPM = draft.hour >= 12
                    var hour = value % 12
                    if isPM { hour += 12 }
                    draft.hour = hour
                }
            }
        )
    }

    private var periodBinding: Binding<Int> {
        Binding(
            get: { draft.hour >= 12 ? 1 : 0 },
            set: { value in
                if value == 1, draft.hour < 12 {
                    draft.hour += 12
                } else if value == 0, draft.hour >= 12 {
                    draft.hour -= 12
                }
            }
        )
    }
}
