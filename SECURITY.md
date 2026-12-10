# Security Policy

## Supported versions

Only the latest minor release gets security fixes. Versions follow [Semantic Versioning](https://semver.org/).

| Version | Supported |
|---|---|
| 1.2.x | ✅ |
| 1.1.x | ❌ — please update to 1.2 |
| 1.0.x | ❌ |
| < 1.0 | ❌ |

## Reporting a vulnerability

- **Do not** open a public issue for anything exploitable.
- Report it privately with [GitHub security advisories](https://github.com/Bosaj/android-update-checker/security/advisories/new) ("Report a vulnerability").
- Include the app version (Settings › About), the Android version and device, steps to reproduce, and the impact.
- You will get a reply within 7 days. A confirmed issue is fixed in a patch release (`1.1.x`) and credited in the CHANGELOG unless you prefer otherwise.

## How the app is built to be safe

- **Offline by default.** `INTERNET` is used only by the optional online check, which is off until the user turns it on after an in-app explanation. It sends package names and versions (and, to Galaxy Store, the phone model, Android version and network code) over HTTPS to Galaxy Store and Google Play only. See the [privacy policy](docs/PRIVACY.md).
- **Few permissions.** Notifications (optional), internet (optional online check), the app list, plus what WorkManager needs to run on Wi-Fi. The foreground-service permission and service that WorkManager would merge in are removed.
- **A narrowly scoped accessibility helper (optional).** It is declared for Play Store, Galaxy Store and Settings only (`android:packageNames`), ignores every event unless the user started a run, follows fixed rules (press the store's own Update or "Update all" button; on an asleep app's App info page, press Settings' own Enable label only while Android reports that app asleep, then leave), and is off until the user turns it on after an in-app disclosure.
- **Package visibility.** `QUERY_ALL_PACKAGES` lists every installed app, because that list is the app's purpose; it stays on the phone. The helper's "Open apps one by one" only starts apps' own launcher activities and reads nothing on their screens.
- **Nothing exported that needs no permission.** The only exported components are the launcher activity and AndroidX components that Android protects with system permissions (`BIND_JOB_SERVICE`, `DUMP`).
- **Encrypted backups only.** Cloud backup contains settings only, and only when the backup is end-to-end encrypted.
- **Release builds:** R8 minification and resource shrinking, debug logs stripped, APK signature schemes v2 and v3 (so the key can be rotated).
- **Signing keys never touch the repository.** They are read from a git-ignored `keystore.properties` or from `UR_*` environment variables.

## Supply chain

- The Gradle wrapper pins the distribution with a SHA-256 checksum, and CI validates the wrapper JAR.
- Dependabot proposes updates for Gradle dependencies and GitHub Actions every week.
- CodeQL scans the Kotlin code on every push and pull request.
- CI fails on any unit-test, lint or build error.

Never commit secrets. Keys belong in git-ignored files (`keystore.properties`, `.env`); see `.env.example`.
