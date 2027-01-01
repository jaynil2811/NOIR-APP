<div align="center">
  <img src="docs/logo.png" alt="NOIR logo" width="96" height="96" />
  <h1>NOIR</h1>
  <p>Offline habit tracker and GPS run/walk app for Android. No accounts, no ads, no internet permission.</p>

  <p>
    <img src="https://img.shields.io/badge/Android-8.0%2B-111111?style=flat-square" alt="Android 8.0+" />
    <img src="https://img.shields.io/badge/Kotlin-2.5-111111?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin" />
    <img src="https://img.shields.io/badge/Compose-Material%203-111111?style=flat-square&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
    <img src="https://img.shields.io/badge/Network-Offline%20only-0F291A?style=flat-square&labelColor=111111&color=8DE5A5" alt="Offline only" />
    <a href="https://github.com/jaynil2811/NOIR-APP/releases/latest"><img src="https://img.shields.io/github/v/release/jaynil2811/NOIR-APP?style=flat-square&label=Release&color=8DE5A5&labelColor=111111" alt="Latest release" /></a>
    <a href="https://github.com/jaynil2811/NOIR-APP/actions/workflows/android-ci.yml"><img src="https://github.com/jaynil2811/NOIR-APP/actions/workflows/android-ci.yml/badge.svg" alt="Android CI" /></a>
    <a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-111111?style=flat-square" alt="MIT License" /></a>
  </p>

  <p>
    <a href="#download">Download</a> ·
    <a href="#screenshots">Screenshots</a> ·
    <a href="#features">Features</a> ·
    <a href="#permissions">Permissions</a> ·
    <a href="#build-from-source">Build</a> ·
    <a href="#tests">Tests</a>
  </p>
</div>

---

NOIR is a single-device Android app (`com.noir.habittracker`) combining daily habit tracking, a built-in focus timer, notes, and a local GPS run/walk tracker. Everything stays on the phone in Room and DataStore.

## Download

Download the latest APK (`NOIR-v1.0.0.apk`, Android 8.0+) from the [Releases page](https://github.com/jaynil2811/NOIR-APP/releases/latest) or directly [here](https://github.com/jaynil2811/NOIR-APP/releases/download/v1.0.0/NOIR-v1.0.0.apk).

## Screenshots

<p align="center">
  <img src="docs/screenshots/home.png" width="190" alt="Home dashboard" />
  <img src="docs/screenshots/notes.png" width="190" alt="Local notes" />
  <img src="docs/screenshots/timer.png" width="190" alt="Focus timer" />
  <img src="docs/screenshots/insights.png" width="190" alt="Insights and calendar" />
</p>
<p align="center">
  <img src="docs/screenshots/run.png" width="190" alt="NOIR Run screen" />
  <img src="docs/screenshots/run_share.png" width="190" alt="Run summary and share styles" />
  <img src="docs/screenshots/settings.png" width="190" alt="Settings" />
  <img src="docs/screenshots/icons.png" width="190" alt="App icon picker" />
</p>

## Features

**Habits and notes**
- Daily check-ins with completion ring, undo option, repeat targets per day, and haptic/sound feedback.
- Flexible schedules: every day, specific weekdays, or custom weekly targets, plus optional start/end goal dates.
- 80 outlined habit icons, 7 categories (plus custom text), daily completion notes, and standalone local notes.
- Local reminders scheduled with `AlarmManager` and rescheduled after reboot, time change, or timezone change.

**Focus timer**
- Countdown timer with `1m` to `60m` quick presets or custom duration, linked to any habit or standalone focus.
- Runs as a foreground service with notification controls (pause/resume/cancel) and an alarm when finished.

**Insights and history**
- Epoch-day based Room storage so timezone and DST changes do not shift past records.
- Monthly calendar, activity grid, streak calculation (unscheduled days do not break streaks), and per-habit breakdown.

**NOIR Run**
- Offline Run and Walk tracking using fused/GPS coordinates with auto-pause filtering (`StravaGpsFilter`), live distance, pace, elapsed time, calories, and step count.
- Notification controls to pause, resume, or save during a session.
- 12 live run visuals and 9 shareable PNG summary card styles.

**Appearance**
- True black AMOLED-first UI with translucent card styling.
- Switch between `Off`, `Sporty`, and `Hero` modes (10 hero themes, 8 progress ring styles, 5 seasonal overlays, and 10 bundled fonts).
- 17 switchable launcher icons (`Sunrise` by default). All aliases keep the app label `NOIR`.

**Backups**
- Exports single-sheet Excel dashboards (`.xlsx`) and full JSON backups to `Download/NOIR/` through MediaStore.
- JSON import supports merge (keep existing), merge (overwrite duplicates), or full replace.
- No cloud sync. Uninstalling the app removes the local database unless you export a backup first.

## Permissions

NOIR does **not** declare `android.permission.INTERNET`.

| Permission | Why it is used |
| --- | --- |
| `POST_NOTIFICATIONS` | Habit reminders, running timer, and active run/walk notifications |
| `RECEIVE_BOOT_COMPLETED` | Reschedule reminders after device restart |
| `VIBRATE` | Haptic feedback and timer alarm vibration |
| `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` | GPS distance, pace, and route tracking in NOIR Run |
| `ACTIVITY_RECOGNITION` | Hardware step counter during runs and walks |
| `FOREGROUND_SERVICE` | Keeps active run tracking and countdown timers alive in the background |
| `FOREGROUND_SERVICE_LOCATION` | Required for active location tracking while the screen is off |
| `FOREGROUND_SERVICE_SPECIAL_USE` | Required for the user-started habit countdown timer notification |
| `WAKE_LOCK` | Prevents the timer alarm/tracking tick from pausing prematurely |

## Tech stack

- Kotlin 2.5, Coroutines, StateFlow, Kotlinx Serialization
- Jetpack Compose (BOM `2026.06.01`), Material 3, Navigation Compose
- Room 2.8 (schema exported to `app/schemas/`, currently v6) + KSP
- DataStore Preferences, WorkManager, ProfileInstaller
- Android Gradle Plugin 9.5, `minSdk = 26`, `targetSdk = 37`, JDK 17

## Build from source

Requirements:
- JDK 17 or newer (Android Studio's bundled JBR works)
- Android SDK Platform 37

```bash
# macOS / Linux
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

```powershell
# Windows (PowerShell)
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug
```

The debug APK is written to:

```text
app/build/outputs/apk/debug/app-debug.apk
```

To install onto a connected device:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Project structure

```text
app/src/main/java/com/noir/habittracker/
├── audio/          # Sound engine for taps, ticks, and cues
├── data/           # Room database, DAOs, entities, DataStore, repository
├── di/             # Manual dependency container
├── domain/         # Models, presets, streak/schedule/insights engines, Excel & JSON backup
├── reminders/      # AlarmManager scheduler, notification helper, boot receiver
├── run/            # GPS filter, tracking engine, foreground service, share card PNG renderer
├── timer/          # Foreground countdown timer service and alarm
└── ui/             # Theme, reusable components, launcher icon switcher, and screens
```

## Tests

Unit tests live under `app/src/test/java/com/noir/habittracker/domain/`:

- `BackupSerializationTest.kt`
- `ExcelReportGeneratorTest.kt`
- `InsightsEngineTest.kt`
- `ReminderAndScheduleTest.kt`
- `StravaGpsFilterTest.kt`
- `StravaSandboxComparisonTest.kt`
- `StreakEngineTest.kt`
- `WatchAndRunModelsTest.kt`

Run them with:

```bash
./gradlew :app:testDebugUnitTest
```

## Contributing

Bug reports, test coverage, and focused fixes are welcome. See [CONTRIBUTING.md](CONTRIBUTING.md).

## Asset note

`app/src/main/res/drawable-nodpi/` includes optional Marvel/DC-themed wallpapers and icons (`hero_bg_*`, `hero_icon_*`) used by the `Hero` theme mode. Remove or replace those files before distributing commercial or store builds if you do not have rights to use them.

## License

Licensed under the [MIT License](LICENSE).
