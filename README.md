# MeloFlow

<p align="center"><img src="docs/assets/logo-512.png" alt="MeloFlow logo" width="160"></p>

An Android app for discovering and watching music videos, with a local personalized recommendation engine,
a persistent mini player, background audio, Picture-in-Picture, a personal library and authorized downloads.
Kotlin · Jetpack Compose · Material 3 · Media3 · Room · Hilt. UI in Arabic (RTL) and English (LTR).

> **Not affiliated with any content provider** unless a partnership is explicitly documented here.
> **Status:** feature-complete MVP running on **demo data**. It was written without a build environment:
> see [Known limitations](#known-limitations) before trusting any claim of "it works".

## No computer? Build with GitHub only
Push this repo to GitHub: the `Android CI` workflow builds a debug APK and publishes it under **Releases**
(installable on a phone). Step-by-step guide (Arabic): [docs/GITHUB_ONLY_AR.md](docs/GITHUB_ONLY_AR.md).
Build errors are copied into the run's **Summary** page so they are easy to share.

## Features

| Area | What exists in the code |
|---|---|
| Onboarding | 5 skippable steps (music language, genres, artists, listening times, summary), saved in DataStore, editable from Settings |
| Home / Discover | Ranked list; Discover browses by genre |
| Player | One shared Media3 `ExoPlayer`, seek, volume, full screen, clear loading/error states |
| Mini player | Persistent bar above the bottom navigation, same session (never a second player) |
| Background | `MediaSessionService`, notification, lock screen, Bluetooth/headset buttons, audio focus, queue next/previous |
| Picture-in-Picture | System floating window with a play/pause action, separate from the mini player |
| Recommendations | Rule-based engine behind `RecommendationRepository`; "show me more" / "don't suggest this type"; local only |
| Library | Favorites, history + continue watching, playlists (create/rename/delete/add/remove), favorite artists |
| Search | Suggestions while typing, history (clearable), offline fallback to saved items, never fake results |
| Downloads | Only provider-authorized options, pause/resume/cancel/delete, progress, storage-full and network handling, offline playback |
| Privacy | Clear watch history, search history and recommendation data from Settings; nothing leaves the device |

## Requirements
- Android Studio (current stable), JDK 17+, Android SDK Platform 35
- Device/emulator with Android 8.0+ (API 26)

## Open and build
1. Open the folder in Android Studio and let Gradle sync.
2. No `gradlew` is included (the wrapper JAR could not be generated). Run `gradle wrapper --gradle-version 8.9` once and commit the result.
3. `./gradlew :app:assembleDebug`, or run the `app` configuration.

Details: [docs/SETUP.md](docs/SETUP.md).

## Content sources and API setup
The app never assumes one API can stream or download "all videos". With a free Jamendo client id (Creative Commons music, official API) it shows a real catalog: see [docs/JAMENDO_SETUP_AR.md](docs/JAMENDO_SETUP_AR.md). Without one it uses demo data. All content goes through
`MediaSourceRepository`. By default it is bound to `MockMediaSourceRepository`; to use a real provider,
implement the interface and change one binding in `di/AppModule.kt`. Credentials: copy
`secrets.properties.example` to `secrets.properties` (git-ignored). Full guide and rules:
[docs/CONTENT_SOURCES.md](docs/CONTENT_SOURCES.md).

### Running with the mock repository
Nothing to configure. The home list shows a **"demo data" banner**. It contains:
- 3 public test streams (Big Buck Bunny as MP4 and HLS, Apple's BipBop HLS) used only to exercise the player; they are third-party URLs and **not guaranteed to stay online**;
- paste any direct `https://` link to a media file (`.mp3`, `.mp4`, `.m3u8`...) into Search to play it as a test item (never downloadable; you are responsible for having the right to play it);
- 2 Arabic placeholder entries **without** a playback source, to exercise the "unavailable" state.

## Tests
```
gradle testDebugUnitTest            # JVM unit tests
gradle connectedDebugAndroidTest    # instrumented tests, needs an emulator/device
```
What is covered and what must be checked by hand: [docs/TESTING.md](docs/TESTING.md).
CI (`.github/workflows/android.yml`) builds, runs unit tests and lint; instrumented tests are a manual job.

## Known limitations
- **Never compiled or run by the author's tooling.** Expect a few compile fixes on first sync (library versions were chosen from memory, verify them in `gradle/libs.versions.toml`).
- Demo data only; no real provider is integrated. Video thumbnails are placeholders (no image loader yet).
- Database uses `fallbackToDestructiveMigration` (fine before release; write real migrations and commit exported schemas before shipping).
- Picture-in-Picture uses a fixed 16:9 ratio. Album search is not supported (`MediaItem` has no album field).
- Onboarding artists are typed manually until a provider offers artist search.
- Playback progress is saved when the item changes or the player closes, not continuously.
- Notification, audio-focus, Bluetooth, PiP and download-in-background behavior require manual device testing.

## Roadmap
1. Build, fix compile issues, run all tests on a device.
2. Implement a real, licensed `MediaSourceRepository` (+ a small backend proxy for credentials).
3. Image loading for covers; real artist search in onboarding.
4. Room migrations; restore last playback after restart.
5. Real video aspect ratio for PiP; tablet/foldable layouts; accessibility pass.
6. Optional AI recommendation service (explicit user consent required).

## Documentation
[Setup](docs/SETUP.md) · [Architecture](docs/ARCHITECTURE.md) · [Content sources](docs/CONTENT_SOURCES.md) · [Testing](docs/TESTING.md) · [Contributing](CONTRIBUTING.md) · [Security](SECURITY.md)

## License
MIT, see [LICENSE](LICENSE). MIT was chosen as a permissive default; change it before publishing if you prefer another license.
