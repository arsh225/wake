<div align="center">
  <img src="assets/logo.png" alt="Wake logo" width="160" height="160"/>
  <h1>Wake</h1>
  <p><strong>A focused alarm clock for Android and iOS. One job: get you out of bed.</strong></p>
  <p>
    <a href="https://github.com/arsh225/wake/releases/latest"><img src="https://img.shields.io/github/v/release/arsh225/wake?label=release&style=flat-square" alt="Latest Release"/></a>
    <a href="https://github.com/arsh225/wake/releases/latest/download/Wake.apk"><img src="https://img.shields.io/badge/download-APK-2E7D32?style=flat-square&logo=android" alt="Download APK"/></a>
    <img src="https://img.shields.io/badge/platform-Android%20%7C%20iOS-0A0A0A?style=flat-square" alt="Platforms"/>
    <img src="https://img.shields.io/badge/license-MIT-2E7D32?style=flat-square" alt="License"/>
    <img src="https://img.shields.io/badge/build-passing-2E7D32?style=flat-square" alt="Build"/>
  </p>
</div>

---

## About

Wake is a no-nonsense alarm clock built for people who need to get up — not manage an app.  
It keeps the reliability core of commercial alarm apps and drops the ads, accounts, paywalls, and mission conveyors.

**Android** uses `AlarmManager.setAlarmClock` + a foreground service (`mediaPlayback`) for exact, wake-lock-protected rings that survive Doze, reboots, and time-zone changes. Full-screen intent puts the mission over the lock screen.  
**iOS** uses `UNUserNotificationCenter` with time-sensitive, critical-alert-style delivery and a math/typing mission you solve when the notification opens the app. (iOS does not allow third-party apps to ring full-screen over the lock screen.)

No accounts. No analytics. No ads. The only network call is the optional weather fetch from Open-Meteo.

---

## Features

| Feature | Android | iOS |
|---------|:-------:|:---:|
| Multiple alarms with labels & repeat (once, weekdays, weekends, custom) | ✅ | ✅ |
| 12-hour / 24-hour time (system default + in-app override) | ✅ | ✅ |
| **5 per-alarm lock-screen themes:** Dawn, Ember, Midnight, Forest, Mono | ✅ | ✅ |
| **3 missions with Easy / Medium / Hard:** Math, Typing, Shake | ✅ | ✅ (Math, Typing) |
| Full-screen ring over lock screen | ✅ | ❌ (iOS limitation) |
| Alarm-stream audio with 30 s crescendo + vibration | ✅ | ✅ (default sound) |
| One 5-minute snooze per ring (toggleable per alarm) | ✅ | ✅ |
| Optional weather after dismissal (Open-Meteo, cached 15 min) | ✅ | ✅ |
| Dark ink + sunrise amber UI, live clock, animated transitions | ✅ | ✅ |
| Works offline (weather is the only network call) | ✅ | ✅ |

---

## Screenshots

### Android

<div align="center">
  <img src="assets/android-home.png" alt="Android Home" width="260"/>
  <img src="assets/android-ring.png" alt="Android Ring" width="260"/>
  <img src="assets/android-solved.png" alt="Android Solved" width="260"/>
</div>

### iOS

<div align="center">
  <img src="assets/ios-home.png" alt="iOS Home" width="260"/>
  <img src="assets/ios-editor.png" alt="iOS Editor" width="260"/>
  <img src="assets/ios-ring.png" alt="iOS Ring" width="260"/>
</div>

---

## Download

| Platform | Artifact | Install |
|----------|----------|---------|
| **Android** | `Wake.apk` (signed, release) | <a href="https://github.com/arsh225/wake/releases/latest/download/Wake.apk"><img src="https://img.shields.io/badge/download%20APK-2E7D32?style=for-the-badge&logo=android" alt="Download APK"/></a> |
| **iOS** | Build from source in Xcode 27+ (iOS 17+) | <a href="#building-from-source"><img src="https://img.shields.io/badge/build%20from%20source-007AFF?style=for-the-badge&logo=apple" alt="Build from Source"/></a> |

**SHA-256 (v1.0.0 Android APK):**  
`fa4b2a8664d2eb17e4133355974965ed01f590372e7da02e5376bc5a33b620b4`

> The Android APK is signed with a release keystore. The iOS app must be built locally — Apple does not allow direct IPA distribution outside the App Store or TestFlight.

---

## System Requirements

| Platform | Minimum | Recommended |
|----------|---------|-------------|
| **Android** | Android 10 (API 29) | Android 14+ (API 34+) for full exact-alarm & full-screen intent support |
| **iOS** | iOS 17.0 | iOS 18+ |

---

## Installation Guide

### Android
1. Download the latest `Wake.apk` from the [Releases](https://github.com/arsh225/wake/releases/latest) page.
2. On your phone, open the file (Files app, browser downloads, or `adb install -r Wake.apk`).
3. If prompted, allow **Install unknown apps** for your source.
4. Open Wake → grant **Notifications**, **Alarms & reminders** (exact alarms), and **Display over other apps** (full-screen intent).
5. Set your first alarm.

### iOS
1. Clone this repository:
   ```bash
   git clone https://github.com/arsh225/wake.git
   cd wake/ios
   ```
2. Generate the Xcode project (requires `xcodegen`):
   ```bash
   brew install xcodegen
   xcodegen generate
   ```
3. Open `Wake.xcodeproj` in Xcode 27+, select a simulator or device, and **Run**.
4. On first launch, allow **Notifications** and **Location (While Using)** for the optional weather feature.

---

## Permissions

| Permission | Platform | Why |
|------------|----------|-----|
| `POST_NOTIFICATIONS` | Android 13+ | Show alarm notification & ring |
| `SCHEDULE_EXACT_ALARM` | Android 12+ | Fire alarms at the exact minute |
| `USE_FULL_SCREEN_INTENT` | Android 14+ | Open mission over lock screen |
| `FOREGROUND_SERVICE_MEDIA_PLAYBACK` | Android 10+ | Hold wake lock & play alarm audio |
| `VIBRATE` | Android | Vibration on ring |
| `ACCESS_COARSE_LOCATION` | Android & iOS | Approximate location for Open-Meteo weather |
| `INTERNET` | Android & iOS | Single HTTPS call to `api.open-meteo.com` |
| Notifications (UNUserNotificationCenter) | iOS | Deliver alarm alerts & actions |
| Location (When In Use) | iOS | Coarse location for weather |

---

## Privacy

- **No accounts, no sign-in, no tracking.**
- **No analytics, no crash reporters, no third-party SDKs.**
- **Location** is only used to fetch a one-time temperature from Open-Meteo after you dismiss an alarm. It is coarse (kilometer-level), cached for 15 minutes, and never leaves the device except for that single HTTPS request.
- **Alarms & preferences** are stored locally (`SharedPreferences` on Android, `UserDefaults` on iOS).
- **Network** is strictly one `GET https://api.open-meteo.com/v1/forecast?...` when weather is enabled. No other connections.

---

## Tech Stack

| Layer | Android | iOS |
|-------|---------|-----|
| Language | Kotlin 2.0 | Swift 5.9 |
| UI | Jetpack Compose (Material 3) | SwiftUI |
| Architecture | Single-Activity, manual state (no ViewModel/DataStore) | MVVM with `@Observable` (`AlarmStore`) |
| Persistence | JSON in `SharedPreferences` (`wake_store/alarms_v1`) | JSON in `UserDefaults` |
| Scheduling | `AlarmManager.setAlarmClock` / `setAndAllowWhileIdle` | `UNCalendarNotificationTrigger` |
| Audio | `MediaPlayer` (foreground service, `mediaPlayback`) | `AVAudioPlayer` (looped WAV) |
| Notifications | `NotificationCompat`, full-screen intent, actions | `UNUserNotificationCenter`, time-sensitive, `SNOOZE` action |
| Weather | Open-Meteo (HTTPS, `OkHttp`) | Open-Meteo (HTTPS, `URLSession`) |
| Location | FusedLocationProvider (coarse, last-known) | `CLLocationManager` (kCLLocationAccuracyKilometer) |
| Build | Gradle 8.13 (Kotlin DSL), JDK 17 | XcodeGen → Xcode 27+, iOS 17 SDK |
| Dependency Injection | None (manual) | None (manual) |

---

## What's New (v1.0.0)

- Initial public release: Android + iOS parity where platform allows.
- 12/24-hour toggle with live clock, alarm rows, and ring screen.
- 5 per-alarm themes (Dawn, Ember, Midnight, Forest, Mono) — fully themed ring & solved screens.
- Math + Typing missions with 3 difficulties; Android adds Shake.
- Weather pill on home & solved screens (Open-Meteo, cached 15 min, coarse location).
- One 5-min snooze per ring, toggleable per alarm.
- Signed Android release APK; iOS builds from source via XcodeGen.
- Unit tests for time formatting; `lintDebug` clean.

---

## Roadmap

- [ ] Per-alarm custom ringtone picker (Android)
- [ ] Accessibility fallback for Shake mission (Android)
- [ ] Critical Alert entitlement for iOS (requires Apple approval) → true lock-screen ring
- [ ] Widget: next alarm + quick toggle (Android & iOS)
- [ ] iCloud / Google Drive backup & sync for alarms
- [ ] Apple Watch companion (ring on wrist, dismiss from watch)
- [ ] Gradual-wake light integration (Philips Hue, Nanoleaf, etc.)

---

## Known Issues

| Issue | Platform | Status |
|-------|----------|--------|
| iOS cannot ring full-screen over the lock screen; alarm arrives as a time-sensitive notification | iOS | Platform limitation — Critical Alert entitlement may improve this |
| Mission state lives in the ring activity/screen; process death during a mission restarts it from the top | Both | Acceptable for v1 |
| Shake mission needs an accelerometer; no accessibility fallback yet | Android | Planned |
| One mission per alarm (Alarmy supports a sequence) | Both | By design for v1 |
| Ringtone is the system default alarm sound; no per-alarm picker | Both | Planned |
| Weather needs coarse-location permission & a last-known fix; without it shows previous cache or nothing | Both | Works as designed |
| Exact alarms & full-screen intents are OS permissions the user must grant on Android 12+/14+ | Android | In-app banners guide the user |

---

## Feedback & Support

- **Bug reports & feature requests:** [GitHub Issues](https://github.com/arsh225/wake/issues)
- **Discussions:** [GitHub Discussions](https://github.com/arsh225/wake/discussions)
- **Security issues:** See [SECURITY.md](SECURITY.md) (email preferred)

---

## Security

See [SECURITY.md](SECURITY.md) for the vulnerability disclosure policy.

**Quick summary:**  
- No user data leaves the device except the optional Open-Meteo weather call.  
- The Android APK is signed; verify the SHA-256 above before installing.  
- No runtime code loading, no exported components without permission guards.

---

## License

MIT License — see [LICENSE](LICENSE).

---

## Developer

**Arsh** — [github.com/arsh225](https://github.com/arsh225)

Built as an independent project. Not affiliated with Alarmy or Delightroom.

---

## Disclaimer

Wake is provided "as is" without warranty of any kind.  
Alarms can be missed due to OS restrictions, battery optimizations, permission denials, or device state.  
Do not rely on Wake for safety-critical wake-up needs (medication, aviation, industrial, etc.).  
The developer accepts no liability for oversleeping or any consequences thereof.