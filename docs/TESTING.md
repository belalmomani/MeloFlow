# Testing

## Automated
```
gradle testDebugUnitTest            # JVM, fast, no device
gradle connectedDebugAndroidTest    # needs emulator/device
```

| Area | Where | Kind |
|---|---|---|
| Recommendation engine and repository | `domain/RuleBasedRecommendationEngineTest`, `data/RecommendationRepositoryImplTest` | unit |
| Preferences (DataStore) | `data/PreferencesRepositoryImplTest` | unit |
| ViewModels (onboarding, home, search, discover) | `ui/*ViewModelTest` | unit |
| Downloader (resume, Range ignored, 404/503, dropped connection, offline) | `downloads/HttpFileDownloaderTest` (MockWebServer) | unit |
| Download executor / manager / model | `downloads/*Test` | unit |
| Mock source, queue, PiP eligibility, error mapping | `data/`, `player/`, `ui/` | unit |
| Room DAOs (interactions, library, search, downloads) | `androidTest/data/*DaoTest` | instrumented |
| Player (no source, unreachable source, one player reused, close) | `androidTest/player/PlayerManagerTest` | instrumented |
| Navigation (onboarding gate, every tab) | `androidTest/ui/NavigationTest` (Hilt + Compose) | instrumented |

None of these were executed by the author's tooling; run them and fix any failures first.

## Scenarios from the acceptance list
| Scenario | How |
|---|---|
| No internet | Unit: downloader/search fallback. Manual: airplane mode on Home, Search, Downloads |
| Video fails to play | `PlayerManagerTest.unreachableSource_endsInErrorState` |
| Source forbids downloads | `MockMediaSourceRepositoryTest.downloadOptions_*`, `DownloadManagerTest.options_*` |
| No suitable quality | Providers list only what they serve; UI offers only listed options |
| Storage full | Downloader checks free space (needs a device with a full partition to verify end to end) |
| Navigate between screens | `NavigationTest` |
| Minimize / maximize player | Manual (mini player and full player share one session) |
| Stop from notification | **Manual** (see below) |
| Audio focus loss | **Manual** (see below) |

## Manual device checklist
1. Start a video, press Home: audio continues and a notification appears. Pause/play/next/previous from it; tap it to return.
2. Lock the screen: controls on the lock screen work.
3. Start a call or another media app: playback pauses (audio focus); it must not resume unexpectedly.
4. Unplug headphones / disconnect Bluetooth: playback pauses.
5. Bluetooth/headset buttons control playback.
6. Android 13+: deny notifications; playback still works and the explanatory message appears.
7. Player screen, press Home: PiP window opens; its play/pause works; closing it pauses; tapping it returns to the app.
8. Mini player: open another tab, the same video keeps playing, no second playback starts.
9. Download an item, switch network off mid-download, switch on: it resumes. Pause, resume, cancel, delete.
10. Airplane mode: Downloads screen plays a completed file.
11. Fill the device storage and start a download: it fails with the storage message.
12. Settings: clear watch history, search history, reset recommendations.
13. RTL: switch the device to Arabic and check every screen.
