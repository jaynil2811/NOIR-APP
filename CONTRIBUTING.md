# Contributing

Thanks for taking a look at NOIR.

## Setup

1. Open the repo in Android Studio (JDK 17+, Android SDK 37).
2. Let Gradle sync.
3. Run unit tests before opening a pull request:
   - macOS/Linux: `./gradlew :app:testDebugUnitTest :app:assembleDebug`
   - Windows: `.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug`

## Ground rules

- Keep the app offline. Do not add `android.permission.INTERNET`, analytics SDKs, ads, or account flows.
- Keep Room migrations additive and commit updated JSON files under `app/schemas/`.
- Match existing Compose and Kotlin formatting (`kotlin.code.style=official`).
- Add or update unit tests when changing streak math, scheduling, GPS filtering, or backup export/import.

## Pull requests

- Keep each PR focused on one change or fix.
- Describe what changed and how you tested it (unit tests, emulator, or physical device).
- Include screenshots for UI changes.
