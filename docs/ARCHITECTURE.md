# Architecture

Single-module MVVM with a framework-free domain layer.

```
ui (Compose screens, ViewModels)
  -> domain (models, repository interfaces, recommendation engine)   [no Android]
       <- data (Room, DataStore, repository implementations)
       <- player / downloads (Media3 and WorkManager integration)
di (Hilt modules: the swap points)
```

## Packages
- `domain/model`, `domain/repository`, `domain/recommendation`: plain Kotlin.
- `data/local` (Room entities/DAOs), `data/repository` (implementations, `MockMediaSourceRepository`).
- `player`: `PlayerManager` (single ExoPlayer, state, watch tracking), `PlaybackService` (MediaSession), `QueueResolver`.
- `downloads`: `DownloadManager` (entry point), `DownloadExecutor` + `HttpFileDownloader` (logic), `DownloadWorker` (WorkManager shell).
- `ui/*`: one package per screen; `ui/components` holds shared cards and dialogs.
- `navigation`: `AppNavigation` (NavHost, bottom bar, mini player slot).

## Key decisions
- **One player.** `PlayerManager` is a singleton that owns the only `ExoPlayer`. The full player, mini player,
  notification (`PlaybackService` wraps the same instance) and PiP all observe or control it. Screens never create players.
- **Content abstraction.** Everything content-related goes through `MediaSourceRepository`; swap the binding in `AppModule`.
  Library data stores metadata snapshots only and re-resolves playable items by id (`getByIds`).
- **Recommendations.** `RecommendationRepository` combines preferences + interactions + recent searches and calls a
  `RecommendationEngine`. The rule-based engine is pure and deterministic (14-day half-life; "not interested" never decays).
  Replace the engine binding to use another implementation; user data never leaves the device without explicit consent.
- **Downloads.** State machine QUEUED -> DOWNLOADING -> COMPLETED, with PAUSED, FAILED, CANCELLED. All transitions are
  compare-and-set in Room, so late worker updates cannot overwrite a pause or cancel. WorkManager gives persistence and
  network constraints; resume uses HTTP Range when the server supports it.
- **PiP vs mini player** are intentionally separate mechanisms.

## Swap points (`di/AppModule.kt`)
`MediaSourceRepository`, `RecommendationEngine`, `DownloadScheduler`, `DownloadStorage`, `Clock`.
