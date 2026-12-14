# Changelog

All notable changes to this project are documented here. Format: [Keep a Changelog](https://keepachangelog.com/), versioning: [SemVer](https://semver.org/).

## [Unreleased]
### Changed
- Build moved to AGP 9.4.1 with built-in Kotlin, Gradle 9.8.2 and Kotlin 2.4.21, and compiles against API 37 (targetSdk stays 36 for Play). This unblocks the AndroidX updates that need it: Core 1.19.1, Compose BOM 2026.09.00, WorkManager 2.12.0 and AppCompat 1.8.0. Dependabot now proposes these updates again (#34).

## [1.3.0] - 2026-12-09
### Added
- **Every installed app**: the radar now lists apps without a launcher icon too (fonts, TTS voices, keyboards, Good Lock modules, updated system apps). On a Galaxy S23+ this is about 140 more apps that the stores update.
- **Online check** (opt-in, off by default): asks Galaxy Store which apps have a newer version, and Galaxy Store and Google Play which apps they no longer have. It runs on Wi-Fi when the app opens (at most every 6 hours), with the reminders, and from "Check now"; a notification says when updates are found.
- **Update available** and **Not in store** filters, with counts, row labels and the store's version in the detail sheet. An app with a known update counts as stale; an app its store no longer has is shown apart and no longer counts as stale. An app installed by hand or by an unknown installer that Play Store does not have is labelled "Not on Play Store" instead, since it was never in a store.
- **Update N apps**: the helper opens the store page of each app with a known update and presses Update.
- **Open apps one by one**: the helper opens each app in the current list for 6 seconds, so the app's own update check runs and shows its prompt, as you would do by hand. Filter the list first to choose which apps. When a helper run ends, the home screen scrolls back to its result card.
- The helper now recognises Play Store's "Item not found" page and Galaxy Store's "page doesn't exist" dialog, and marks those apps as not in the store.
- How sure the online check is: Galaxy Store's update service answers for this phone model and Android version. For other Galaxy Store apps only the store's general page data exists, which can name a version this phone is not offered; when the helper then sees the store page show the app as current, that answer stands. Play's "gone" needs two 404s in a row, and system parts that Play updates (Play Store itself, Main components…) are never marked as not in the store.
- Apps installed by Good Lock, Samsung's update center, Galaxy Themes, Galaxy Wearable and Samsung accessory managers count as Galaxy Store apps.
- **Asleep apps**: apps Samsung turned off because they are rarely used ("deep sleeping", Android's "disabled until used") are labelled **Asleep**, with a filter and a card. Stores skip these apps and they cannot be opened, so **Wake N apps** has the helper open each one's App info page and press Enable. Every helper run wakes the apps it reaches first, and "Update everything" wakes all asleep apps before Play Store's "Update all". The card says where to turn off "Put unused apps to sleep". The helper finds Settings' Enable label in the phone's own language, presses it only when the page shows that app and Android still reports it asleep, and leaves as soon as it is awake (the same button then reads Uninstall).

### Changed
- Installed-by-hand apps that Play Store has get a hint to install them from Play Store, so they receive updates.

### Privacy
- The helper now also receives events from Settings, only to wake asleep apps on their App info pages during a run you start.
- New permissions: `INTERNET`, used only by the online check, which is off until you turn it on after an explanation of what is sent (see `docs/PRIVACY.md`); and `QUERY_ALL_PACKAGES`, to list apps without a launcher icon. The app list itself never leaves the phone.

## [1.2.0] - 2026-10-24
### Added
- **One-tap updates** (opt-in): a deterministic accessibility helper that presses the stores' own buttons for you, so 250+ apps take one tap instead of 250 store pages.
  - **Update everything** presses Play Store's "Update all", then opens every Galaxy Store app that is not fresh and presses Update where Galaxy Store offers one.
  - **Check all** visits every stale app's store page hands-free and presses Update where it appears.
  - A floating pill shows the progress with a Stop button; the home screen shows the summary (updates started, already on the latest version, not checked).
- **On latest version**: when a store shows an app's installed version as the latest, Update Radar remembers it for 30 days (or until the version changes), and that app stops counting as stale.

### Privacy
- The helper only receives events from Play Store and Galaxy Store, ignores them unless you started a run, reads only button labels and view ids, and has nothing to send them with (still no `INTERNET` permission). It is off until you turn it on after an in-app disclosure, and can be turned off in Android's accessibility settings at any time.

## [1.1.0] - 2026-10-24
### Added
- **Check them all**: an autopilot that opens every stale app's own store page in turn. Each return from the store opens the next one, and the end screen counts how many apps actually updated. Started from the home card ("Check all N in their stores") or the review screen.
- **Last used** dates (optional): with Android's Usage access, granted after an in-app disclosure, the list, the detail sheet and a new "Recently used first" sort show when each app was last opened. The dates stay on the phone.
- **In-app language picker** (Settings › Language) and five new languages: Spanish, German, Italian, Portuguese (Brazil) and Turkish, on top of English, French and Arabic (right-to-left).
- Settings › About: version, privacy policy, open-source licences and source code.
- Google Play listing in `fastlane/metadata/android` for 8 locales, with a 512 px icon, a 1024×500 feature graphic and screenshots.
- Privacy policy (`docs/PRIVACY.md`, English, French, Arabic).

### Changed
- Targets and compiles against Android 16 (API 36), required by Google Play for new apps and updates from 31 Aug 2026. AGP 8.13.2, Gradle 8.14.6, Kotlin 2.2.21, Compose BOM 2025.12.01 and current AndroidX libraries.
- Samsung's own preinstalled apps open in Galaxy Store, which updates them.
- The home card explains that "Update all" only installs apps that have a newer version.
- Layout is centred and capped on tablets and in landscape; the radar fits the screen height in landscape.

### Security
- The foreground-service permission and service that WorkManager merges in are removed.
- Cloud backup contains settings only, and only when the backup is end-to-end encrypted.
- APK signature v3 (key rotation), narrower R8 keep rule, debug logs stripped from release builds.
- Gradle wrapper pinned with a SHA-256 checksum and validated in CI; CodeQL and Dependabot added; CI builds the release APK and App Bundle.

## [1.0.1] - 2026-10-24
### Added
- **Update all in Play Store**: a button on the home screen opens Play Store's "Manage apps & device" Updates page, where its own "Update all" button updates every app at once, so you do not tap 200 store pages one by one. Opening the page also makes Play Store check for new versions. With Galaxy Store installed, a second button opens Galaxy Store (it has no public link to its Updates page: Menu › Updates › Update all).

### Fixed
- Landscape: the review screen and the app detail sheet scroll, so their buttons are no longer cut off on short screens (found on a Galaxy S23+).

## [1.0.0] - 2026-10-24
### Added
- Update Radar app (Kotlin, Jetpack Compose, Material 3): radar of installed apps by days since their last update, fresh / aging / stale thresholds, filters, search and sorting.
- Installer detection for Play Store, Galaxy Store, AppGallery, Amazon Appstore, F-Droid, other stores and apps installed by hand; one tap to the store page with web fallbacks.
- Review flow for stale apps, "recently updated" feed built from scan diffs, ignore list.
- WorkManager reminders on unmetered networks (every 1, 3 or 7 days, optionally only while charging).
- Arabic (RTL), French and English; light and dark themes; README screenshots in `docs/`.
- Signed release build (keystore outside the repository, read from `keystore.properties` or `UR_*` variables).

### Fixed
- Onboarding no longer flashes on every cold start: the splash screen stays until settings are read.
- Placeholder ROM dates (before 2010) show as "Factory version, never updated".
- Arabic: the stale count was measured too narrow and wrapped; digits are now consistent with the UI language, and counts use brackets because the Arabic zero (٠) looks like the "·" separator.
- Radar blips no longer cover the centre count; the detail sheet opens fully so its buttons clear the navigation bar.
- Theme: chips and sliders use the teal palette instead of the Material default lavender.
- "All done. 1 apps reviewed" is now a proper plural in all three languages.

### CI
- Unit tests, Android Lint and the debug build now fail the job (no `|| true`); the debug APK is uploaded as an artifact.

### Added (scaffold)
- Initial repository scaffold: README (with architecture, roadmap and an LLM-handoff section), LICENSE, .gitignore, CONTRIBUTING, CODE_OF_CONDUCT, SECURITY, issue/PR templates, and wiki pages.
