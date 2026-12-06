package bacabareng.data.provider.tvmaze

import bacabareng.data.provider.ProviderCache
import bacabareng.data.provider.executeSuspend
import bacabareng.data.provider.retryOnRateLimited
import bacabareng.data.provider.toProviderError
import bacabareng.domain.media.ExternalId
import bacabareng.domain.media.MediaKind
import bacabareng.domain.provider.AvailabilityInfo
import bacabareng.domain.provider.AvailabilityKind
import bacabareng.domain.provider.CatalogPage
import bacabareng.domain.provider.EpisodeInfo
import bacabareng.domain.provider.MediaDetails
import bacabareng.domain.provider.MetadataProvider
import bacabareng.domain.provider.ProviderError
import bacabareng.domain.provider.ProviderResult
import bacabareng.domain.provider.Season
import kotlinx.coroutines.delay
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

private fun <A, B> ProviderResult<A>.map(transform: (A) -> B): ProviderResult<B> =
    when (this) {
        is ProviderResult.Success -> ProviderResult.Success(transform(value), fetchedAt, isCache)
        is ProviderResult.Failure -> this
    }

/**
 * TVmaze metadata adapter (04-provider-research.md §8, §18.1). No auth, no key, no signup.
 * TVmaze covers TV (drama) only, so [supportedTypes] is just [MediaKind.DRAMA] — anime
 * entries exist in TVmaze, but it is not an anime basis. Tracking is local-first: the free
 * tier has no user account to sync with (Premium sync needs an owner order).
 *
 * Honest limits, all documented in `docs/feature-expansion/provider-tvmaze.md`:
 * - Search has no pagination: only page 1 returns results.
 * - [getSeasonal] has no true seasonal endpoint behind it — it reads `/schedule` for the
 *   first day of the season, so the page is a one-day snapshot, not a full-season listing.
 * - [getAvailability] can only say METADATA_ONLY: TVmaze publishes no streaming availability.
 */
class TvMazeProvider(
    private val client: OkHttpClient,
    private val cache: ProviderCache,
    private val json: Json = tvMazeJson,
    private val nowMillis: () -> Long = System::currentTimeMillis,
    private val sleep: suspend (Long) -> Unit = { delay(it.seconds) },
) : MetadataProvider {

    override val providerId: String = TvMazeApi.PROVIDER_ID
    override val supportedTypes: Set<MediaKind> = setOf(MediaKind.DRAMA)

    override suspend fun searchCatalog(query: String, type: MediaKind, page: Int): ProviderResult<CatalogPage> {
        if (type != MediaKind.DRAMA || query.isBlank() || page != 1) return emptyPage()
        val trimmed = query.trim()
        val url = TvMazeApi.BASE_URL.toHttpUrl().newBuilder()
            .addPathSegment("search")
            .addPathSegment("shows")
            .addQueryParameter("q", trimmed)
            .build()
        return fetchAndDecode(url.toRequest(), cacheKey = "search:$trimmed") { body ->
            val shows = json.decodeFromString<List<TvMazeSearchResultDto>>(body)
                .map { it.show.toMediaDetails() }
            CatalogPage(shows, hasNextPage = false)
        }
    }

    override suspend fun getDetails(externalId: ExternalId, type: MediaKind): ProviderResult<MediaDetails> =
        fetchShow(externalId, type).map { it.toMediaDetails() }

    override suspend fun getEpisodes(externalId: ExternalId, type: MediaKind): ProviderResult<List<EpisodeInfo>> {
        if (!resolvable(externalId, type)) return ProviderResult.Failure(ProviderError.NotFound(externalId))
        val id = externalId.externalId
        val url = TvMazeApi.BASE_URL.toHttpUrl().newBuilder()
            .addPathSegment("shows")
            .addPathSegment(id)
            .addPathSegment("episodes")
            .addQueryParameter("specials", "1")
            .build()
        return fetchAndDecode(url.toRequest(), cacheKey = "episodes:$id", externalId = externalId) { body ->
            json.decodeFromString<List<TvMazeEpisodeDto>>(body).map { it.toEpisodeInfo() }
        }
    }

    override suspend fun getSeasonal(year: Int, season: Season, type: MediaKind): ProviderResult<CatalogPage> {
        if (type != MediaKind.DRAMA) return emptyPage()
        val date = when (season) {
            Season.WINTER -> "$year-01-01"
            Season.SPRING -> "$year-04-01"
            Season.SUMMER -> "$year-07-01"
            Season.FALL -> "$year-10-01"
        }
        val url = TvMazeApi.BASE_URL.toHttpUrl().newBuilder()
            .addPathSegment("schedule")
            .addQueryParameter("date", date)
            .addQueryParameter("embed", "show")
            .build()
        return fetchAndDecode(url.toRequest(), cacheKey = "schedule:$date") { body ->
            val shows = json.decodeFromString<List<TvMazeScheduleEpisodeDto>>(body)
                .mapNotNull { it.embedded?.show }
                .distinctBy { it.id }
                .map { it.toMediaDetails() }
            CatalogPage(shows, hasNextPage = false)
        }
    }

    override suspend fun getAvailability(externalId: ExternalId, region: String): ProviderResult<AvailabilityInfo> {
        return when (val show = fetchShow(externalId, MediaKind.DRAMA)) {
            is ProviderResult.Failure -> show
            is ProviderResult.Success -> ProviderResult.Success(
                AvailabilityInfo(
                    externalId = externalId,
                    region = region,
                    kind = AvailabilityKind.METADATA_ONLY,
                    detailUrl = safeLink(show.value.url ?: show.value.officialSite),
                    fetchedAt = show.fetchedAt,
                ),
                fetchedAt = show.fetchedAt,
                isCache = show.isCache,
            )
        }
    }

    private suspend fun fetchShow(externalId: ExternalId, type: MediaKind): ProviderResult<TvMazeShowDto> {
        if (!resolvable(externalId, type)) return ProviderResult.Failure(ProviderError.NotFound(externalId))
        val id = externalId.externalId
        val url = TvMazeApi.BASE_URL.toHttpUrl().newBuilder()
            .addPathSegment("shows")
            .addPathSegment(id)
            .build()
        return fetchAndDecode(url.toRequest(), cacheKey = "show:$id", externalId = externalId) { body ->
            json.decodeFromString<TvMazeShowDto>(body)
        }
    }

    /** Only this provider's own numeric drama ids can resolve here; anything else is NotFound. */
    private fun resolvable(externalId: ExternalId, type: MediaKind): Boolean =
        type == MediaKind.DRAMA &&
            externalId.provider == providerId &&
            externalId.externalId.toLongOrNull() != null

    private fun emptyPage(): ProviderResult<CatalogPage> =
        ProviderResult.Success(
            CatalogPage(emptyList(), hasNextPage = false),
            Instant.fromEpochMilliseconds(nowMillis()),
            isCache = false,
        )

    private data class FetchedBody(val body: String, val fetchedAt: Instant, val isCache: Boolean)

    private suspend fun <T> fetchAndDecode(
        request: Request,
        cacheKey: String,
        externalId: ExternalId? = null,
        decode: (String) -> T,
    ): ProviderResult<T> {
        val fetched = fetchBody(request, cacheKey, externalId)
        if (fetched is ProviderResult.Failure) return fetched
        val body = (fetched as ProviderResult.Success).value
        return try {
            ProviderResult.Success(decode(body.body), body.fetchedAt, body.isCache)
        } catch (_: SerializationException) {
            ProviderResult.Failure(ProviderError.InvalidResponse(providerId))
        } catch (_: IllegalArgumentException) {
            ProviderResult.Failure(ProviderError.InvalidResponse(providerId))
        }
    }

    private suspend fun fetchBody(
        request: Request,
        cacheKey: String,
        externalId: ExternalId? = null,
    ): ProviderResult<FetchedBody> {
        cache.get(cacheKey)?.let { cached ->
            val hit = FetchedBody(cached.body, cached.fetchedAt, isCache = true)
            return ProviderResult.Success(hit, cached.fetchedAt, isCache = true)
        }
        val fetchedAt = Instant.fromEpochMilliseconds(nowMillis())
        return when (val result = retryOnRateLimited(sleep = sleep) { executeOnce(request, externalId) }) {
            is ProviderResult.Failure -> result
            is ProviderResult.Success -> {
                cache.put(cacheKey, result.value, fetchedAt)
                ProviderResult.Success(
                    FetchedBody(result.value, fetchedAt, isCache = false),
                    fetchedAt,
                    isCache = false,
                )
            }
        }
    }

    private suspend fun executeOnce(request: Request, externalId: ExternalId?): ProviderResult<String> {
        return try {
            val response = client.executeSuspend(request)
            response.use {
                if (!it.isSuccessful) {
                    return ProviderResult.Failure(it.toProviderError(providerId, externalId))
                }
                ProviderResult.Success(it.body.string(), Instant.fromEpochMilliseconds(nowMillis()), isCache = false)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            ProviderResult.Failure(e.toProviderError(providerId))
        }
    }

    private fun HttpUrl.toRequest(): Request = Request.Builder().url(this).get().build()
}
