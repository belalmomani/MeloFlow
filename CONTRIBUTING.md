# Contributing

1. Open an issue first for anything larger than a small fix.
2. Branch from `main`; keep pull requests focused (one concern each).
3. Run `gradle testDebugUnitTest lintDebug` before pushing. New logic needs tests; do not add empty test files.
4. Follow the layering in [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md): UI -> ViewModel -> repository interface (domain) -> implementation (data).
5. Use `TODO(...)` comments for deliberately deferred logic.
6. UI strings go in both `values/strings.xml` and `values-ar/strings.xml`; test RTL.

## Content provider rules (non-negotiable)
- No scraping, no unauthorized endpoints, no DRM or protection circumvention.
- Playback and download URLs must come from the provider's official API and terms.
- Never present fake or demo links as real; never list a quality the provider does not serve.
- No secrets in the repository or in Kotlin sources.
