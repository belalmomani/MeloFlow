package com.meloflow.app.data.repository

import com.meloflow.app.BuildConfig
import com.meloflow.app.data.remote.JamendoArtist
import com.meloflow.app.data.remote.JamendoResponse
import com.meloflow.app.data.remote.JamendoTrack
import com.meloflow.app.domain.model.Artist
import com.meloflow.app.domain.model.DownloadOption
import com.meloflow.app.domain.model.LicenseInfo
import com.meloflow.app.domain.model.MediaItem
import com.meloflow.app.domain.model.MediaLanguage
import com.meloflow.app.domain.model.MusicCatalog
import com.meloflow.app.domain.model.PlaybackSource
import com.meloflow.app.domain.repository.MediaSourceRepository
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

/**
 * Jamendo (https://developer.jamendo.com): Creative Commons music through its official API v3.0.
 * Streams `audio`; offers a download only when the API says `audiodownload_allowed`.
 * Needs a free client id (see docs/JAMENDO_SETUP_AR.md). Jamendo's free API tier is for non-commercial use;
 * commercial use requires a license from Jamendo. Every item carries its CC license for attribution.
 */
class JamendoMediaSourceRepository(
    private val clientId: String,
    private val baseUrl: String
) : MediaSourceRepository {

    @Inject constructor() : this(BuildConfig.JAMENDO_CLIENT_ID, DEFAULT_BASE_URL)

    val isConfigured: Boolean get() = clientId.isNotBlank()

    override val sourceId: String = SOURCE_ID
    override val isDemo: Boolean = false

    private val json = Json { ignoreUnknownKeys = true; isLenient = true; coerceInputValues = true }

    override suspend fun getFeatured(): Result<List<MediaItem>> =
        tracks(mapOf("order" to "popularity_week", "limit" to "30"))

    override suspend fun search(query: String): Result<List<MediaItem>> {
        val q = query.trim()
        if (q.isEmpty()) return Result.success(emptyList())
        return tracks(mapOf("search" to q, "limit" to "30"))
    }

    override suspend fun browseByGenre(genreId: String): Result<List<MediaItem>> {
        GENRE_TAGS[genreId]?.let { return tracks(mapOf("tags" to it, "order" to "popularity_month", "limit" to "30")) }
        val text = GENRE_SEARCH[genreId] ?: return super.browseByGenre(genreId)
        return tracks(mapOf("search" to text, "order" to "popularity_month", "limit" to "30"))
    }

    override suspend fun getById(id: String): Result<MediaItem?> =
        getByIds(listOf(id)).map { it.firstOrNull() }

    override suspend fun getByIds(ids: List<String>): Result<List<MediaItem>> {
        val numeric = ids.filter { it.isNotEmpty() && it.all(Char::isDigit) }.distinct()
        if (numeric.isEmpty()) return Result.success(emptyList())
        return tracks(mapOf("id" to numeric.joinToString("+"), "limit" to numeric.size.coerceAtMost(200).toString()))
    }

    override suspend fun getDownloadOptions(item: MediaItem): Result<List<DownloadOption>> =
        fetchTracks(mapOf("id" to item.id, "limit" to "1")).map { list ->
            list.firstOrNull()
                ?.takeIf { it.downloadAllowed && it.audiodownload.isNotBlank() }
                ?.let { listOf(DownloadOption(id = "mp3", heightPx = null, uri = it.audiodownload, sizeBytes = null)) }
                .orEmpty()
        }

    override suspend fun searchArtists(query: String): Result<List<Artist>> {
        val q = query.trim()
        if (q.isEmpty()) return Result.success(emptyList())
        return request("artists", mapOf("namesearch" to q, "limit" to "5")) { body ->
            json.decodeFromString<JamendoResponse<JamendoArtist>>(body)
        }.map { r -> r.results.map { Artist(id = it.id, name = it.name, imageUrl = it.image.ifBlank { null }) } }
    }

    // ---- internals ----

    private suspend fun tracks(params: Map<String, String>): Result<List<MediaItem>> =
        fetchTracks(params).map { list -> list.mapNotNull { it.toMediaItem() } }

    private suspend fun fetchTracks(params: Map<String, String>): Result<List<JamendoTrack>> =
        request("tracks", params + mapOf("include" to "musicinfo", "imagesize" to "300")) { body ->
            json.decodeFromString<JamendoResponse<JamendoTrack>>(body)
        }.map { it.results }

    private suspend fun <T> request(
        path: String,
        params: Map<String, String>,
        parse: (String) -> JamendoResponse<T>
    ): Result<JamendoResponse<T>> = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext Result.failure(IllegalStateException("Jamendo client id is not configured"))
        try {
            val query = (params + mapOf("client_id" to clientId, "format" to "json")).entries.joinToString("&") { (k, v) ->
                // the id list is digits joined by '+' (Jamendo's list syntax) and must not be percent-encoded
                "$k=${if (k == "id") v else URLEncoder.encode(v, "UTF-8")}"
            }
            val connection = URL("$baseUrl/$path/?$query").openConnection() as HttpURLConnection
            try {
                connection.connectTimeout = 15_000
                connection.readTimeout = 20_000
                connection.setRequestProperty("Accept", "application/json")
                connection.setRequestProperty("User-Agent", "MeloFlow/${BuildConfig.VERSION_NAME}")
                val code = connection.responseCode
                if (code !in 200..299) error("HTTP $code")
                val response = parse(connection.inputStream.bufferedReader().use { it.readText() })
                // Jamendo reports API errors inside a 200 response.
                if (response.headers.status != "success") {
                    error(response.headers.errorMessage.ifBlank { "Jamendo error ${response.headers.code}" })
                }
                Result.success(response)
            } finally {
                connection.disconnect()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    companion object {
        const val SOURCE_ID = "jamendo"
        const val DEFAULT_BASE_URL = "https://api.jamendo.com/v3.0"

        // Genre ids from MusicCatalog -> Jamendo tags. Arabic genres have no reliable Jamendo tag, so they use text search.
        private val GENRE_TAGS = mapOf(
            "pop" to "pop", "rock" to "rock", "jazz" to "jazz", "classical" to "classical",
            "electronic" to "electronic", "acoustic" to "acoustic", "ambient" to "ambient",
            "instrumental" to "instrumental", "blues" to "blues", "country" to "country"
        )
        private val GENRE_SEARCH = mapOf(
            "oud" to "oud", "tarab" to "arabic", "heritage" to "arabic", "folk_ar" to "arabic",
            "calm_ar" to "arabic", "upbeat_ar" to "arabic", "romantic_ar" to "arabic",
            "classical_ar" to "arabic classical", "anasheed" to "nasheed"
        )
    }
}

internal fun JamendoTrack.toMediaItem(): MediaItem? {
    if (id.isBlank() || audio.isBlank()) return null
    val ourGenres = MusicCatalog.genres.map { it.id }.toSet()
    val genres = buildList {
        musicinfo?.tags?.genres?.map { it.lowercase() }?.filter { it in ourGenres }?.let { addAll(it) }
        if (musicinfo?.vocalinstrumental == "instrumental") add("instrumental")
    }.distinct()
    val language = when {
        musicinfo?.vocalinstrumental == "instrumental" -> MediaLanguage.NONE
        musicinfo?.lang.equals("ar", ignoreCase = true) -> MediaLanguage.ARABIC
        musicinfo?.lang.isNullOrBlank() -> MediaLanguage.NONE
        else -> MediaLanguage.FOREIGN
    }
    return MediaItem(
        id = id,
        title = name,
        artist = artistName,
        thumbnailUrl = image.ifBlank { null },
        durationMs = duration.takeIf { it > 0 }?.times(1000L),
        language = language,
        genreIds = genres,
        sourceId = JamendoMediaSourceRepository.SOURCE_ID,
        playbackSource = PlaybackSource.Url(audio, "audio/mpeg"),
        isDownloadAllowed = downloadAllowed,
        licenseInformation = LicenseInfo(
            name = ccLicenseName(licenseUrl),
            attribution = "$name - $artistName (Jamendo)",
            url = licenseUrl.ifBlank { null }
        )
    )
}

/** "https://creativecommons.org/licenses/by-nc-sa/3.0/" -> "CC BY-NC-SA 3.0". */
internal fun ccLicenseName(url: String): String {
    val m = Regex("licenses/([a-z-]+)/([0-9.]+)", RegexOption.IGNORE_CASE).find(url)
        ?: return if (url.isBlank()) "Creative Commons" else "Creative Commons ($url)"
    return "CC ${m.groupValues[1].uppercase()} ${m.groupValues[2]}"
}
