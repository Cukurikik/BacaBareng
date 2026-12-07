package bacabareng.data.provider.tmdb

import bacabareng.domain.media.ExternalId
import bacabareng.domain.media.MediaKind
import bacabareng.domain.provider.EpisodeInfo
import bacabareng.domain.provider.EpisodeKind
import bacabareng.domain.provider.MediaDetails
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.time.Instant

/** Lenient on purpose: TMDB adds fields without versioning, and unknown fields must not fail a call. */
internal val tmdbJson: Json = Json { ignoreUnknownKeys = true }

/**
 * TV genre ids, from TMDB's `/genre/tv/list`. Search and discover results
 * carry only `genre_ids`, so names come from this stable documented map —
 * never from guessing. Details responses carry full genre objects instead.
 */
internal val TMDB_TV_GENRES: Map<Int, String> = mapOf(
    10759 to "Action & Adventure",
    16 to "Animation",
    35 to "Comedy",
    80 to "Crime",
    99 to "Documentary",
    18 to "Drama",
    10751 to "Family",
    10762 to "Kids",
    9648 to "Mystery",
    10763 to "News",
    10764 to "Reality",
    10765 to "Sci-Fi & Fantasy",
    10766 to "Soap",
    10767 to "Talk",
    10768 to "War & Politics",
    37 to "Western",
)

@Serializable
internal data class TmdbGenreDto(
    val id: Int,
    val name: String,
)

@Serializable
internal data class TmdbSearchPageDto<T>(
    val page: Int,
    val results: List<T>,
    @SerialName("total_pages") val totalPages: Int = 1,
    @SerialName("total_results") val totalResults: Int = 0,
)

@Serializable
internal data class TmdbTvSearchItemDto(
    val id: Long,
    val name: String,
    @SerialName("original_name") val originalName: String? = null,
    val overview: String? = null,
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("backdrop_path") val backdropPath: String? = null,
    @SerialName("first_air_date") val firstAirDate: String? = null,
    @SerialName("genre_ids") val genreIds: List<Int> = emptyList(),
    @SerialName("origin_country") val originCountry: List<String> = emptyList(),
    @SerialName("original_language") val originalLanguage: String? = null,
    val popularity: Double? = null,
    @SerialName("vote_average") val voteAverage: Double? = null,
    @SerialName("vote_count") val voteCount: Int? = null,
)

@Serializable
internal data class TmdbNetworkDto(
    val name: String? = null,
)

@Serializable
internal data class TmdbSeasonSummaryDto(
    @SerialName("season_number") val seasonNumber: Int? = null,
    @SerialName("episode_count") val episodeCount: Int? = null,
    val name: String? = null,
    @SerialName("air_date") val airDate: String? = null,
    @SerialName("poster_path") val posterPath: String? = null,
)

@Serializable
internal data class TmdbExternalIdsDto(
    @SerialName("imdb_id") val imdbId: String? = null,
    @SerialName("tvdb_id") val tvdbId: Long? = null,
)

@Serializable
internal data class TmdbTvDetailsDto(
    val id: Long,
    val name: String,
    @SerialName("original_name") val originalName: String? = null,
    val overview: String? = null,
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("backdrop_path") val backdropPath: String? = null,
    @SerialName("first_air_date") val firstAirDate: String? = null,
    @SerialName("last_air_date") val lastAirDate: String? = null,
    val status: String? = null,
    val genres: List<TmdbGenreDto> = emptyList(),
    @SerialName("origin_country") val originCountry: List<String> = emptyList(),
    @SerialName("original_language") val originalLanguage: String? = null,
    val networks: List<TmdbNetworkDto> = emptyList(),
    @SerialName("episode_run_time") val episodeRunTime: List<Int> = emptyList(),
    @SerialName("number_of_seasons") val numberOfSeasons: Int? = null,
    @SerialName("number_of_episodes") val numberOfEpisodes: Int? = null,
    @SerialName("vote_average") val voteAverage: Double? = null,
    @SerialName("vote_count") val voteCount: Int? = null,
    val homepage: String? = null,
    val seasons: List<TmdbSeasonSummaryDto> = emptyList(),
    @SerialName("external_ids") val externalIds: TmdbExternalIdsDto? = null,
)

@Serializable
internal data class TmdbEpisodeDto(
    val id: Long,
    val name: String? = null,
    @SerialName("episode_number") val episodeNumber: Int? = null,
    @SerialName("season_number") val seasonNumber: Int? = null,
    val overview: String? = null,
    @SerialName("air_date") val airDate: String? = null,
    val runtime: Int? = null,
    @SerialName("still_path") val stillPath: String? = null,
    @SerialName("vote_average") val voteAverage: Double? = null,
)

@Serializable
internal data class TmdbSeasonDto(
    val id: Long? = null,
    val name: String? = null,
    @SerialName("season_number") val seasonNumber: Int? = null,
    val episodes: List<TmdbEpisodeDto> = emptyList(),
)

@Serializable
internal data class TmdbWatchProviderEntryDto(
    @SerialName("provider_name") val providerName: String? = null,
    @SerialName("logo_path") val logoPath: String? = null,
)

@Serializable
internal data class TmdbWatchRegionDto(
    val link: String? = null,
    val flatrate: List<TmdbWatchProviderEntryDto> = emptyList(),
    val rent: List<TmdbWatchProviderEntryDto> = emptyList(),
    val buy: List<TmdbWatchProviderEntryDto> = emptyList(),
    val free: List<TmdbWatchProviderEntryDto> = emptyList(),
    val ads: List<TmdbWatchProviderEntryDto> = emptyList(),
)

@Serializable
internal data class TmdbWatchProvidersDto(
    val id: Long,
    val results: Map<String, TmdbWatchRegionDto> = emptyMap(),
)

/** Only https: URLs leave the adapter as loaded content (§7.4: allowlist https: for images). */
internal fun httpsOnly(url: String?): String? = url?.takeIf { it.startsWith("https://") }

/** Links opened outside the app: same https: allowlist as images (§7.4). */
internal fun safeLink(url: String?): String? = httpsOnly(url)

/** "2011-04-17" to the start of that day in UTC; null when the text is not a plain date. */
internal fun String.toDayStartUtcOrNull(): Instant? = try {
    Instant.parse("${this}T00:00:00Z")
} catch (_: IllegalArgumentException) {
    null
}

/** TMDB image URL for a poster/still path, or null when the path is absent. TMDB paths always start with `/` — anything else (e.g. a full `http:` URL smuggled in as a path) is not a TMDB path and is dropped instead of being concatenated onto the image host. */
internal fun tmdbImageUrl(path: String?, size: String): String? =
    path?.takeIf { it.isNotBlank() && it.startsWith("/") }?.let { "${TmdbApi.IMAGE_BASE_URL}$size$it" }

/**
 * TMDB reports `vote_average = 0.0` with `vote_count = 0` when nobody has
 * voted — that is "unknown", not a zero rating, so it maps to null.
 */
internal fun TmdbTvSearchItemDto.ratingOrNull(): Double? =
    voteAverage?.takeIf { (voteCount ?: 0) > 0 }

internal fun TmdbTvDetailsDto.ratingOrNull(): Double? =
    voteAverage?.takeIf { (voteCount ?: 0) > 0 }

internal fun TmdbTvSearchItemDto.toMediaDetails(): MediaDetails =
    MediaDetails(
        externalId = ExternalId(provider = TmdbApi.PROVIDER_ID, externalId = id.toString()),
        kind = MediaKind.DRAMA,
        title = name,
        originalTitle = originalName,
        synopsis = overview?.takeIf { it.isNotBlank() },
        status = null,
        genres = genreIds.mapNotNull { TMDB_TV_GENRES[it] },
        language = originalLanguage,
        country = originCountry.firstOrNull(),
        network = null,
        coverUrl = httpsOnly(tmdbImageUrl(posterPath, TmdbApi.POSTER_SIZE)),
        rating = ratingOrNull(),
        firstAirDate = firstAirDate?.takeIf { it.isNotBlank() }?.toDayStartUtcOrNull(),
        lastAirDate = null,
        runtimeMinutes = null,
        homepageUrl = null,
        externalIds = emptyMap(),
        providerAttribution = TmdbApi.ATTRIBUTION,
    )

internal fun TmdbTvDetailsDto.toMediaDetails(): MediaDetails {
    val crossIds = buildMap {
        externalIds?.imdbId?.let { put("imdb", it) }
        externalIds?.tvdbId?.let { put("thetvdb", it.toString()) }
    }
    return MediaDetails(
        externalId = ExternalId(provider = TmdbApi.PROVIDER_ID, externalId = id.toString()),
        kind = MediaKind.DRAMA,
        title = name,
        originalTitle = originalName,
        synopsis = overview?.takeIf { it.isNotBlank() },
        status = status,
        genres = genres.map { it.name },
        language = originalLanguage,
        country = originCountry.firstOrNull(),
        network = networks.firstNotNullOfOrNull { it.name },
        coverUrl = httpsOnly(tmdbImageUrl(posterPath, TmdbApi.POSTER_SIZE)),
        rating = ratingOrNull(),
        firstAirDate = firstAirDate?.takeIf { it.isNotBlank() }?.toDayStartUtcOrNull(),
        lastAirDate = lastAirDate?.takeIf { it.isNotBlank() }?.toDayStartUtcOrNull(),
        runtimeMinutes = episodeRunTime.firstOrNull(),
        homepageUrl = safeLink(homepage),
        externalIds = crossIds,
        providerAttribution = TmdbApi.ATTRIBUTION,
    )
}

internal fun TmdbEpisodeDto.toEpisodeInfo(): EpisodeInfo =
    EpisodeInfo(
        externalId = ExternalId(provider = TmdbApi.PROVIDER_ID, externalId = id.toString()),
        seasonNumber = seasonNumber,
        episodeNumber = episodeNumber,
        title = name,
        synopsis = overview?.takeIf { it.isNotBlank() },
        // TMDB only gives a date, never a time with a zone — it maps to the
        // start of that day in UTC, never a guessed time (P6).
        airDate = airDate?.takeIf { it.isNotBlank() }?.toDayStartUtcOrNull(),
        runtimeMinutes = runtime,
        imageUrl = httpsOnly(tmdbImageUrl(stillPath, TmdbApi.STILL_SIZE)),
        // TMDB has no per-episode type; season 0 holds the specials.
        kind = if (seasonNumber == 0) EpisodeKind.SPECIAL else EpisodeKind.REGULAR,
    )
