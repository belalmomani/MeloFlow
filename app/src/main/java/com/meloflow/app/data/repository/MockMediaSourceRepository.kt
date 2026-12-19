package com.meloflow.app.data.repository

import com.meloflow.app.domain.model.Artist
import com.meloflow.app.domain.model.DownloadOption
import com.meloflow.app.domain.model.LicenseInfo
import com.meloflow.app.domain.model.MediaItem
import com.meloflow.app.domain.model.MediaLanguage
import com.meloflow.app.domain.model.MusicCatalog
import com.meloflow.app.domain.model.PlaybackSource
import com.meloflow.app.domain.repository.MediaSourceRepository
import java.net.URI
import javax.inject.Inject

/**
 * DEMO DATA ONLY. These are not real music videos.
 *
 * - Three public test streams (Big Buck Bunny as MP4 and as HLS, and Apple's BipBop HLS sample) exercise the
 *   player. They are third-party test URLs, so their availability is NOT guaranteed.
 * - The two Arabic items intentionally have no playback source, to exercise the "unavailable" state.
 * - Genres/languages on these items are arbitrary test tags so the recommendation engine can be tested.
 * - Searching for a direct https:// link (e.g. an .mp3 or .mp4) returns that link as a playable item, so a
 *   link you are allowed to use can be tested without changing code. Such items cannot be downloaded.
 *
 * Replace by binding a real MediaSourceRepository in AppModule.
 */
class MockMediaSourceRepository @Inject constructor() : MediaSourceRepository {

    override val sourceId: String = SOURCE_ID
    override val isDemo: Boolean = true

    private val blenderLicense = LicenseInfo("CC BY 3.0", "(c) Blender Foundation | bigbuckbunny.org")

    private val items: List<MediaItem> = listOf(
        MediaItem(
            id = "demo-bbb",
            title = "Big Buck Bunny (MP4 demo)",
            artist = "Blender Foundation",
            language = MediaLanguage.FOREIGN,
            genreIds = listOf("instrumental"),
            sourceId = SOURCE_ID,
            playbackSource = PlaybackSource.Url(BBB_MP4, "video/mp4"),
            // TODO(Phase 9 follow-up): single original file; no per-resolution variants are invented.
            isDownloadAllowed = true,
            licenseInformation = blenderLicense
        ),
        MediaItem(
            id = "demo-bbb-hls",
            title = "Big Buck Bunny (HLS demo)",
            artist = "Blender Foundation",
            language = MediaLanguage.FOREIGN,
            genreIds = listOf("ambient"),
            sourceId = SOURCE_ID,
            playbackSource = PlaybackSource.Url(BBB_HLS, HLS_MIME),
            licenseInformation = blenderLicense
        ),
        MediaItem(
            id = "demo-bipbop",
            title = "BipBop (HLS demo)",
            artist = "Apple sample stream",
            language = MediaLanguage.FOREIGN,
            genreIds = listOf("electronic"),
            sourceId = SOURCE_ID,
            playbackSource = PlaybackSource.Url(BIPBOP_HLS, HLS_MIME),
            licenseInformation = LicenseInfo("Apple HLS sample stream", "Apple Inc. developer test stream")
        ),
        MediaItem(
            id = "demo-ar-1",
            title = "مقطع تجريبي بلا مصدر تشغيل ١",
            artist = "فنان تجريبي",
            language = MediaLanguage.ARABIC,
            genreIds = listOf("tarab"),
            sourceId = SOURCE_ID
        ),
        MediaItem(
            id = "demo-ar-2",
            title = "مقطع تجريبي بلا مصدر تشغيل ٢",
            artist = "فنان تجريبي",
            language = MediaLanguage.ARABIC,
            genreIds = listOf("oud"),
            sourceId = SOURCE_ID
        )
    )

    override suspend fun getFeatured(): Result<List<MediaItem>> = Result.success(items)

    override suspend fun search(query: String): Result<List<MediaItem>> {
        val q = query.trim()
        if (q.isEmpty()) return Result.success(emptyList())
        customUrlItem(q)?.let { return Result.success(listOf(it)) }
        val genreIds = MusicCatalog.genres
            .filter { it.labelAr.contains(q, ignoreCase = true) || it.labelEn.contains(q, ignoreCase = true) }
            .map { it.id }
            .toSet()
        return Result.success(
            items.filter {
                it.title.contains(q, ignoreCase = true) ||
                    it.artist.contains(q, ignoreCase = true) ||
                    it.genreIds.any { g -> g in genreIds }
            }
        )
    }

    override suspend fun getById(id: String): Result<MediaItem?> = Result.success(items.firstOrNull { it.id == id })

    override suspend fun getByIds(ids: List<String>): Result<List<MediaItem>> =
        Result.success(items.filter { it.id in ids })

    override suspend fun getDownloadOptions(item: MediaItem): Result<List<DownloadOption>> {
        val known = items.firstOrNull { it.id == item.id } ?: return Result.success(emptyList())
        val uri = (known.playbackSource as? PlaybackSource.Url)?.uri
        if (!known.isDownloadAllowed || uri == null) return Result.success(emptyList())
        return Result.success(listOf(DownloadOption(id = "original", heightPx = null, uri = uri, sizeBytes = null)))
    }

    override suspend fun searchArtists(query: String): Result<List<Artist>> {
        val q = query.trim()
        if (q.isEmpty()) return Result.success(emptyList())
        return Result.success(
            items.map { it.artist }.distinct()
                .filter { it.contains(q, ignoreCase = true) }
                .map { Artist(id = "demo-artist-$it", name = it) }
        )
    }

    /** A pasted https link becomes a playable test item (never downloadable). */
    private fun customUrlItem(q: String): MediaItem? {
        if (!q.startsWith("https://")) return null
        val uri = runCatching { URI(q) }.getOrNull() ?: return null
        val host = uri.host?.takeIf { it.isNotBlank() } ?: return null
        val path = uri.path.orEmpty().lowercase()
        val mime = when {
            path.endsWith(".m3u8") -> HLS_MIME
            path.endsWith(".mp3") -> "audio/mpeg"
            path.endsWith(".m4a") -> "audio/mp4"
            path.endsWith(".ogg") || path.endsWith(".oga") -> "audio/ogg"
            path.endsWith(".webm") -> "video/webm"
            path.endsWith(".mp4") -> "video/mp4"
            else -> null
        }
        return MediaItem(
            id = "custom-" + q.hashCode().toUInt().toString(16),
            title = path.substringAfterLast('/').ifBlank { host },
            artist = host,
            sourceId = SOURCE_ID,
            playbackSource = PlaybackSource.Url(q, mime),
            isDownloadAllowed = false,
            licenseInformation = LicenseInfo("User-provided link", "You are responsible for having the right to play this link.")
        )
    }

    companion object {
        const val SOURCE_ID = "mock"
        private const val HLS_MIME = "application/x-mpegURL"
        private const val BBB_MP4 = "https://storage.googleapis.com/exoplayer-test-media-0/BigBuckBunny_320x180.mp4"
        private const val BBB_HLS = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8"
        private const val BIPBOP_HLS =
            "https://devstreaming-cdn.apple.com/videos/streaming/examples/bipbop_4x3/bipbop_4x3_variant.m3u8"
    }
}
