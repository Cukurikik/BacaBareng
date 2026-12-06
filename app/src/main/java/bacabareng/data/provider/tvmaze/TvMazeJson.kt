package bacabareng.data.provider.tvmaze

import bacabareng.domain.media.ExternalId
import bacabareng.domain.media.MediaKind
import bacabareng.domain.provider.EpisodeInfo
import bacabareng.domain.provider.EpisodeKind
import bacabareng.domain.provider.MediaDetails
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.time.Instant

/** Lenient on purpose: TVmaze adds fields without versioning, and unknown fields must not fail a call. */
internal val tvMazeJson: Json = Json { ignoreUnknownKeys = true }

@Serializable
internal data class TvMazeImageDto(
    val medium: String? = null,
    val original: String? = null,
)

@Serializable
internal data class TvMazeRatingDto(
    val average: Double? = null,
)

@Serializable
internal data class TvMazeCountryDto(
    val name: String? = null,
    val code: String? = null,
    val timezone: String? = null,
)

@Serializable
internal data class TvMazeNetworkDto(
    val id: Long? = null,
    val name: String? = null,
    val country: TvMazeCountryDto? = null,
)

@Serializable
internal data class TvMazeExternalsDto(
    val tvrage: Long? = null,
    val thetvdb: Long? = null,
    val imdb: String? = null,
)

@Serializable
internal data class TvMazeShowDto(
    val id: Long,
    val url: String? = null,
    val name: String,
    val type: String? = null,
    val language: String? = null,
    val genres: List<String> = emptyList(),
    val status: String? = null,
    val runtime: Int? = null,
    val averageRuntime: Int? = null,
    val premiered: String? = null,
    val ended: String? = null,
    val officialSite: String? = null,
    val rating: TvMazeRatingDto? = null,
    val network: TvMazeNetworkDto? = null,
    val webChannel: TvMazeNetworkDto? = null,
    val externals: TvMazeExternalsDto? = null,
    val image: TvMazeImageDto? = null,
    val summary: String? = null,
)

@Serializable
internal data class TvMazeSearchResultDto(
    val score: Double? = null,
    val show: TvMazeShowDto,
)

@Serializable
internal data class TvMazeEpisodeDto(
    val id: Long,
    val url: String? = null,
    val name: String? = null,
    val season: Int? = null,
    val number: Int? = null,
    val type: String? = null,
    val airdate: String? = null,
    val airtime: String? = null,
    val airstamp: String? = null,
    val runtime: Int? = null,
    val rating: TvMazeRatingDto? = null,
    val image: TvMazeImageDto? = null,
    val summary: String? = null,
)

@Serializable
internal data class TvMazeEmbeddedShowDto(
    val show: TvMazeShowDto,
)

/** One `/schedule` row. Only the embedded show is needed for a seasonal page. */
@Serializable
internal data class TvMazeScheduleEpisodeDto(
    val id: Long,
    @SerialName("_embedded") val embedded: TvMazeEmbeddedShowDto? = null,
)

private val htmlTagRegex = Regex("<[^>]*>")
private val whitespaceRegex = Regex("\\s+")

/** Strips TVmaze's HTML summary to plain text. Best effort — never invents content. */
internal fun stripHtmlSummary(summary: String?): String? {
    val withoutTags = summary?.replace(htmlTagRegex, "") ?: return null
    val decoded = withoutTags
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&nbsp;", " ")
    return decoded.split(whitespaceRegex).joinToString(" ").trim().ifEmpty { null }
}

/** Only https: URLs leave the adapter as loaded content (§7.4: allowlist https: for images). */
internal fun httpsOnly(url: String?): String? = url?.takeIf { it.startsWith("https://") }

/** Links opened outside the app: same https: allowlist as images (§7.4). */
internal fun safeLink(url: String?): String? = httpsOnly(url)

/** "2013-06-24" to the start of that day in UTC; null when the text is not a plain date. */
internal fun String.toDayStartUtcOrNull(): Instant? = try {
    Instant.parse("${this}T00:00:00Z")
} catch (_: IllegalArgumentException) {
    null
}

internal fun String.toInstantOrNull(): Instant? = try {
    Instant.parse(this)
} catch (_: IllegalArgumentException) {
    null
}

internal fun TvMazeShowDto.toMediaDetails(): MediaDetails {
    val crossIds = buildMap {
        externals?.tvrage?.let { put("tvrage", it.toString()) }
        externals?.thetvdb?.let { put("thetvdb", it.toString()) }
        externals?.imdb?.let { put("imdb", it) }
    }
    return MediaDetails(
        externalId = ExternalId(provider = TvMazeApi.PROVIDER_ID, externalId = id.toString()),
        kind = MediaKind.DRAMA,
        title = name,
        synopsis = stripHtmlSummary(summary),
        status = status,
        genres = genres,
        language = language,
        country = network?.country?.code ?: webChannel?.country?.code,
        network = network?.name ?: webChannel?.name,
        coverUrl = httpsOnly(image?.original ?: image?.medium),
        rating = rating?.average,
        firstAirDate = premiered?.toDayStartUtcOrNull(),
        lastAirDate = ended?.toDayStartUtcOrNull(),
        runtimeMinutes = runtime ?: averageRuntime,
        homepageUrl = safeLink(officialSite),
        externalIds = crossIds,
        providerAttribution = TvMazeApi.ATTRIBUTION,
    )
}

internal fun TvMazeEpisodeDto.toEpisodeInfo(): EpisodeInfo =
    EpisodeInfo(
        externalId = ExternalId(provider = TvMazeApi.PROVIDER_ID, externalId = id.toString()),
        seasonNumber = season,
        episodeNumber = number,
        title = name,
        synopsis = stripHtmlSummary(summary),
        // airstamp is the only air time with a zone. airdate + airtime without a zone
        // cannot become an Instant honestly, so a missing airstamp stays unknown (P6).
        airDate = airstamp?.toInstantOrNull(),
        runtimeMinutes = runtime,
        imageUrl = httpsOnly(image?.original ?: image?.medium),
        kind = if (type == "regular" || type == null) EpisodeKind.REGULAR else EpisodeKind.SPECIAL,
    )
