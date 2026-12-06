# Security Policy

## Supported Versions

| Version | Supported          |
| ------- | ------------------ |
| 1.0.x   | ✅                 |

## Reporting a Vulnerability

Please do **not** file a public issue for security vulnerabilities.

Instead, email **arsh@arsh.dev** with:

- A description of the vulnerability
- Steps to reproduce
- Potential impact
- Any suggested fix (optional)

We will acknowledge receipt within 48 hours and aim to provide a fix timeline within 5 business days.

## Security Model

- **No user data leaves the device** except the optional Open-Meteo weather call (`GET https://api.open-meteo.com/v1/forecast`), which sends only coarse (kilometer-level) coordinates.
- **No accounts, no analytics, no third-party SDKs.**
- **Alarms & preferences** are stored locally (`SharedPreferences` on Android, `UserDefaults` on iOS).
- **Android APK** is signed with a release keystore. Verify the SHA-256 before installing:
  ```
  fa4b2a8664d2eb17e4133355974965ed01f590372e7da02e5376bc5a33b620b4
  ```
- **No runtime code loading**, no exported components without permission guards.
- **Permissions** are requested in-app with explanation banners; none are required at install time beyond the manifest declarations.

## Disclosure Timeline

1. Report received → acknowledgment within 48 hours
2. Triage & reproduction → within 5 business days
3. Fix developed & tested → target within 14 days for critical, 30 days for moderate
4. Release & advisory → coordinated with reporter