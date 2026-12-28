package com.meloflow.app.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class JamendoHeaders(
    val status: String = "",
    val code: Int = 0,
    @SerialName("error_message") val errorMessage: String = ""
)

@Serializable
data class JamendoResponse<T>(
    val headers: JamendoHeaders = JamendoHeaders(),
    val results: List<T> = emptyList()
)

@Serializable
data class JamendoTags(val genres: List<String> = emptyList())

@Serializable
data class JamendoMusicInfo(
    val vocalinstrumental: String = "",
    val lang: String = "",
    val tags: JamendoTags? = null
)

@Serializable
data class JamendoTrack(
    val id: String = "",
    val name: String = "",
    val duration: Int = 0,
    @SerialName("artist_name") val artistName: String = "",
    @SerialName("license_ccurl") val licenseUrl: String = "",
    val audio: String = "",
    val audiodownload: String = "",
    @SerialName("audiodownload_allowed") val downloadAllowed: Boolean = false,
    val image: String = "",
    val musicinfo: JamendoMusicInfo? = null
)

@Serializable
data class JamendoArtist(
    val id: String = "",
    val name: String = "",
    val image: String = ""
)
