package ir.freemovie.remote.data

import kotlinx.serialization.Serializable

@Serializable
data class RemotePairRequest(
    val pin: String,
    val deviceName: String,
)

@Serializable
data class RemotePairResponse(
    val ok: Boolean = false,
    val token: String = "",
    val tvName: String = "FreeMovie TV",
    val version: String = "1",
    val error: String = "",
)

@Serializable
data class RemoteOkResponse(
    val ok: Boolean = false,
    val message: String = "",
    val error: String = "",
)

@Serializable
data class RemoteDpadRequest(
    val key: String,
)

@Serializable
data class RemoteNavigateRequest(
    val route: String,
)

@Serializable
data class RemoteTextRequest(
    val text: String,
    val submit: Boolean = false,
)

@Serializable
data class RemotePlaybackRequest(
    val action: String,
    val valueMs: Long? = null,
    val valueFloat: Float? = null,
    val valueInt: Int? = null,
)

@Serializable
data class RemoteCastRequest(
    val type: String = "movie",
    val tmdbId: Int = 0,
    val title: String = "",
    val url: String = "",
    val season: Int? = null,
    val episode: Int? = null,
)

@Serializable
data class RemoteNowPlaying(
    val active: Boolean = false,
    val titleId: String = "",
    val title: String = "",
    val url: String = "",
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val speed: Float = 1.0f,
    val subtitlesEnabled: Boolean = false,
    val subtitleDelayMs: Long = 0L,
    val aspectMode: String = "fit",
    val season: Int? = null,
    val episode: Int? = null,
    val hasPrevEpisode: Boolean = false,
    val hasNextEpisode: Boolean = false,
)

@Serializable
data class RemoteStateResponse(
    val ok: Boolean = false,
    val tvName: String = "FreeMovie TV",
    val route: String = "home",
    val volume: Int = 0,
    val maxVolume: Int = 15,
    val isMuted: Boolean = false,
    val nowPlaying: RemoteNowPlaying = RemoteNowPlaying(),
)

@Serializable
data class RemoteTitleDto(
    val tmdbId: Int,
    val type: String,
    val title: String,
    val titleEn: String? = null,
    val year: Int? = null,
    val rating: Double? = null,
    val overview: String? = null,
    val posterUrl: String? = null,
    val backdropUrl: String? = null,
)

@Serializable
data class RemoteCatalogResponse(
    val ok: Boolean = false,
    val items: List<RemoteTitleDto> = emptyList(),
    val error: String = "",
)

@Serializable
data class RemoteLinkDto(
    val quality: String,
    val hint: String = "",
    val size: String? = null,
    val url: String,
)

@Serializable
data class RemoteEpisodeDto(
    val number: Int,
    val title: String = "",
    val links: List<RemoteLinkDto> = emptyList(),
)

@Serializable
data class RemoteSeasonDto(
    val number: Int,
    val episodes: List<RemoteEpisodeDto> = emptyList(),
)

@Serializable
data class RemoteLinksResponse(
    val ok: Boolean = false,
    val tmdbId: Int = 0,
    val type: String = "movie",
    val title: String = "",
    val links: List<RemoteLinkDto> = emptyList(),
    val seasons: List<RemoteSeasonDto> = emptyList(),
    val error: String = "",
)

data class SavedTvConnection(
    val host: String,
    val port: Int,
    val token: String,
    val tvName: String,
) {
    val baseUrl: String get() = "http://$host:$port"
}

data class DiscoveredTv(
    val name: String,
    val host: String,
    val port: Int,
)
