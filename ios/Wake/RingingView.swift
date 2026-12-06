import SwiftUI
import UIKit

struct RingingView: View {
    @EnvironmentObject private var store: AlarmStore
    @Environment(\.dismiss) private var dismiss

    let alarm: Alarm

    @State private var question: MathQuestion
    @State private var phrase: String
    @State private var answer = ""
    @State private var wrong = false
    @State private var solved = false
    @FocusState private var focused: Bool

    init(alarm: Alarm) {
        self.alarm = alarm
        _question = State(initialValue: MathQuestion.generate(difficulty: alarm.difficulty))
        _phrase = State(initialValue: TypingPhrase.generate(difficulty: alarm.difficulty))
    }

    var body: some View {
        ZStack {
            WakeBackground(theme: alarmTheme(alarm.theme))

            if solved {
                solvedContent
            } else {
                ringingContent
            }
        }
        .onAppear {
            AlarmAudio.shared.start()
            DispatchQueue.main.asyncAfter(deadline: .now() + 0.5) { focused = true }
        }
        .onDisappear {
            AlarmAudio.shared.stop()
        }
    }

    private var ringingContent: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 22) {
                HStack(alignment: .center) {
                    VStack(alignment: .leading, spacing: 4) {
                        HStack(alignment: .bottom, spacing: 6) {
                            Text(alarm.clockText(use24h: store.use24h))
                                .font(.system(size: 58, weight: .light))
                                .monospacedDigit()
                                .foregroundStyle(Palette.textPrimary)
                            if !store.use24h {
                                Text(alarm.amPm)
                                    .font(.system(size: 15, weight: .semibold))
                                    .foregroundStyle(Palette.textMuted)
                                    .padding(.bottom, 10)
                            }
                        }
                        Text(alarm.label.isEmpty ? "Time to wake up" : alarm.label)
                            .font(.system(size: 15))
                            .foregroundStyle(Palette.textMuted)
                    }
                    Spacer()
                    Text("\(alarm.mission.title) · \(alarm.difficulty.title)")
                        .font(.system(size: 12, weight: .semibold))
                        .foregroundStyle(Palette.amber)
                        .padding(.horizontal, 12)
                        .padding(.vertical, 7)
                        .background(Palette.amber.opacity(0.12))
                        .clipShape(Capsule())
                        .overlay(Capsule().stroke(Palette.amber.opacity(0.3), lineWidth: 1))
                }

                VStack(spacing: 20) {
                    Text("SOLVE TO STOP")
                        .font(.system(size: 12, weight: .bold))
                        .tracking(2)
                        .foregroundStyle(Palette.textMuted)

                    if alarm.mission == .math {
                        Text(question.prompt)
                            .font(.system(size: 54, weight: .light))
                            .monospacedDigit()
                            .foregroundStyle(Palette.amber)
                    } else {
                        Text(phrase)
                            .font(.system(size: 26, weight: .semibold))
                            .multilineTextAlignment(.center)
                            .foregroundStyle(Palette.amber)
                            .padding(.horizontal, 8)
                    }

                    TextField("", text: $answer)
                        .focused($focused)
                        .multilineTextAlignment(.center)
                        .font(.system(size: alarm.mission == .math ? 36 : 22, weight: .light))
                        .foregroundStyle(Palette.textPrimary)
                        .keyboardType(alarm.mission == .math ? .numberPad : .default)
                        .textInputAutocapitalization(.never)
                        .autocorrectionDisabled()
                        .padding(.horizontal, 18)
                        .padding(.vertical, 18)
                        .background(Palette.inkElevated)
                        .clipShape(RoundedRectangle(cornerRadius: 18, style: .continuous))
                        .overlay(
                            RoundedRectangle(cornerRadius: 18, style: .continuous)
                                .stroke(
                                    wrong ? Palette.coral : Color.white.opacity(0.08),
                                    lineWidth: 1
                                )
                        )
                        .onSubmit(submit)

                    if wrong {
                        Text("Not quite. Try again.")
                            .font(.system(size: 13, weight: .medium))
                            .foregroundStyle(Palette.coral)
                    }

                    Button(action: submit) {
                        Text("Unlock")
                            .font(.system(size: 17, weight: .bold))
                            .frame(maxWidth: .infinity)
                            .frame(height: 54)
                            .background(answer.isEmpty ? Color.white.opacity(0.08) : Palette.amber)
                            .foregroundStyle(answer.isEmpty ? Palette.textMuted : Palette.ink)
                            .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
                    }
                    .buttonStyle(.plain)
                    .disabled(answer.isEmpty)
                }
                .frame(maxWidth: .infinity)
                .padding(24)
                .background(Palette.inkCard.opacity(0.82))
                .clipShape(RoundedRectangle(cornerRadius: 30, style: .continuous))
                .overlay(
                    RoundedRectangle(cornerRadius: 30, style: .continuous)
                        .stroke(Color.white.opacity(0.06), lineWidth: 1)
                )

                if alarm.snoozeEnabled {
                    Button {
                        NotificationManager.shared.snooze(alarm, use24h: store.use24h)
                        AlarmAudio.shared.stop()
                        dismiss()
                    } label: {
                        HStack(spacing: 8) {
                            Image(systemName: "zzz")
                            Text("Snooze 5 minutes")
                        }
                        .font(.system(size: 15, weight: .semibold))
                        .frame(maxWidth: .infinity)
                        .frame(height: 54)
                        .foregroundStyle(Palette.amber)
                        .background(Color.clear)
                        .clipShape(RoundedRectangle(cornerRadius: 18, style: .continuous))
                        .overlay(
                            RoundedRectangle(cornerRadius: 18, style: .continuous)
                                .stroke(Palette.amber.opacity(0.45), lineWidth: 1)
                        )
                    }
                    .buttonStyle(.plain)
                }
            }
            .padding(.horizontal, 24)
            .padding(.vertical, 20)
        }
        .scrollIndicators(.hidden)
    }

    private var solvedContent: some View {
        VStack(spacing: 0) {
            ZStack {
                Circle()
                    .fill(Palette.mint.opacity(0.12))
                    .frame(width: 116, height: 116)
                Image(systemName: "checkmark")
                    .font(.system(size: 48, weight: .semibold))
                    .foregroundStyle(Palette.mint)
            }
            .padding(.bottom, 26)

            Text("Good morning.")
                .font(.system(size: 46, weight: .light))
                .foregroundStyle(Palette.textPrimary)
                .multilineTextAlignment(.center)

            Text("Alarm dismissed. Go win the day.")
                .font(.system(size: 15))
                .foregroundStyle(Palette.textMuted)
                .padding(.top, 8)

            if store.weatherEnabled, let weather = store.weather {
                Text("\(weather.tempC)° · \(weather.city)")
                    .font(.system(size: 13, weight: .medium))
                    .foregroundStyle(Palette.textPrimary)
                    .padding(.horizontal, 14)
                    .padding(.vertical, 9)
                    .background(Color.white.opacity(0.05))
                    .clipShape(Capsule())
                    .overlay(Capsule().stroke(Color.white.opacity(0.07), lineWidth: 1))
                    .padding(.top, 18)
            }
        }
        .padding(32)
        .frame(maxWidth: .infinity, maxHeight: .infinity)
    }

    private func submit() {
        guard !answer.isEmpty else { return }
        let correct: Bool
        if alarm.mission == .math {
            correct = Int(answer.trimmingCharacters(in: .whitespaces)) == question.answer
        } else {
            correct = answer.trimmingCharacters(in: .whitespacesAndNewlines)
                .caseInsensitiveCompare(phrase) == .orderedSame
        }

        guard correct else {
            wrong = true
            answer = ""
            UINotificationFeedbackGenerator().notificationOccurred(.error)
            return
        }

        UINotificationFeedbackGenerator().notificationOccurred(.success)
        AlarmAudio.shared.stop()
        store.markDismissed()
        withAnimation(.spring(response: 0.45, dampingFraction: 0.7)) {
            solved = true
        }
        DispatchQueue.main.asyncAfter(deadline: .now() + 1.6) {
            dismiss()
        }
    }
}

struct MathQuestion {
    let prompt: String
    let answer: Int

    static func generate(difficulty: Difficulty) -> MathQuestion {
        switch difficulty {
        case .easy:
            let a = Int.random(in: 1...20)
            let b = Int.random(in: 1...20)
            return MathQuestion(prompt: "\(a) + \(b)", answer: a + b)
        case .medium:
            let a = Int.random(in: 10...99)
            let b = Int.random(in: 10...99)
            return MathQuestion(prompt: "\(a) + \(b)", answer: a + b)
        case .hard:
            let a = Int.random(in: 3...12)
            let b = Int.random(in: 3...12)
            return MathQuestion(prompt: "\(a) × \(b)", answer: a * b)
        }
    }
}

enum TypingPhrase {
    static func generate(difficulty: Difficulty) -> String {
        switch difficulty {
        case .easy: return "wake up"
        case .medium: return "i am awake"
        case .hard: return "the early bird catches the worm"
        }
    }
}
