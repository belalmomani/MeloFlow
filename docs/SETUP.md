# Setup

> No computer? Use GitHub Actions instead: see [GITHUB_ONLY_AR.md](GITHUB_ONLY_AR.md).

## Prerequisites
- Android Studio (current stable), JDK 17, Android SDK Platform 35.
- An emulator or device with Android 8.0+.

## First run
1. Open the project root and sync Gradle.
2. Generate the wrapper once: `gradle wrapper --gradle-version 8.9`, then commit `gradlew`, `gradlew.bat` and `gradle/wrapper/gradle-wrapper.jar`.
3. Run `app`. First launch shows onboarding; later launches go straight to Home.

## Verify dependency versions
All versions are in `gradle/libs.versions.toml`, picked from memory at authoring time. On first sync, check for newer
stable releases (AGP, Kotlin/KSP pair, Compose BOM, Media3, Room, Hilt, WorkManager) and bump them together
(the KSP version must match the Kotlin version).

## Optional provider settings
Copy `secrets.properties.example` to `secrets.properties` (git-ignored). Currently it only feeds
`BuildConfig.PROVIDER_BASE_URL`, which a real provider implementation can read. See [CONTENT_SOURCES.md](CONTENT_SOURCES.md).

## Room schemas
`app/schemas/` is generated on build (`room.schemaLocation`). Commit it once real migrations exist.

## Permissions used
`INTERNET`, `FOREGROUND_SERVICE` + `FOREGROUND_SERVICE_MEDIA_PLAYBACK` (background playback),
`FOREGROUND_SERVICE_DATA_SYNC` (downloads), `POST_NOTIFICATIONS` (requested at first playback on Android 13+),
`WAKE_LOCK` (keep streaming with screen off). No storage permission: downloads use app-specific storage.
