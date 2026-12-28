# Content sources and integrations

There is no single API that legally allows watching and downloading all internet videos. MeloFlow therefore talks to
content only through `MediaSourceRepository` (`domain/repository`), so each provider is plugged in on its own terms.

## Interface
`getFeatured`, `search` (title, artist, genre), `getById`, `getByIds`, `searchArtists`, and `getDownloadOptions`.
`MediaItem` separates video data, artist, authorized `playbackSource`, cover, qualities, download permission and license.

## Rules for a provider
1. Use the provider's **official** API and terms. No scraping, no unofficial endpoints.
2. Do not bypass DRM or any protection. If an item has no authorized playback, return it with `playbackSource = null`;
   the UI then says so.
3. `getDownloadOptions` returns **only** what you may offer, with real resolutions (`heightPx`) and URLs.
   An empty list means "downloading not allowed"; the download button then explains this. The default implementation returns none.
4. Fill `licenseInformation` when the license requires attribution; the player shows it.
5. Credentials: never in Kotlin files or the repo. Keep secret keys on your own backend; the app only gets a base URL
   (`secrets.properties` -> `BuildConfig.PROVIDER_BASE_URL`).
6. Do not imply a partnership (no provider logos or artist images without permission).

## Adding a provider
1. Create `data/repository/MyProviderRepository.kt` implementing `MediaSourceRepository` (use `kotlinx.serialization` for JSON).
2. Change the binding in `di/AppModule.kt`:
   `abstract fun bindMediaSourceRepository(impl: MyProviderRepository): MediaSourceRepository`
3. Set `isDemo = false` so the demo banner disappears.
4. To combine several providers, add an aggregating implementation (see the TODO on the interface) that merges results by `sourceId`.
5. Add tests with `MockWebServer` (already a test dependency).

## Jamendo (included)
`JamendoMediaSourceRepository` uses Jamendo's official API v3.0 (Creative Commons music). It is selected automatically when
`JAMENDO_CLIENT_ID` was provided at build time (`secrets.properties` or a GitHub Actions secret); otherwise the mock is used.
The free API tier is for non-commercial apps; commercial use needs a license from Jamendo. Downloads are offered only when the API
returns `audiodownload_allowed`. See `docs/JAMENDO_SETUP_AR.md`.

## The mock repository
`MockMediaSourceRepository` is clearly flagged `isDemo = true`. It uses third-party public test streams (Big Buck Bunny, Apple
BipBop), available for testing only; the URLs may disappear. Pasting a direct https link into Search plays it as a test item. Genres and languages on those items are arbitrary test tags.
