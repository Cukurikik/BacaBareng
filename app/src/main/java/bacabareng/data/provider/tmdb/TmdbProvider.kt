package bacabareng.data.provider.tmdb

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
 * TMDB metadata adapter (04-provider-research.md §7, §18.1). TV (drama) only:
 * TMDB has no manga, and anime exists in it only as a TV category with no
 * anime-specific fields, so [supportedTypes] is just [MediaKind.DRAMA].
 *
 * Auth is swappable per request ([TmdbAuth]): Bearer v4 (preferred — the
 * token travels in a header) or API key v3 (the `?api_key=` fallback for the
 * 32-character credential the owner sent). The credential comes from
 * [com.bacabareng.app.data.security.CredentialStore] via the [auth] supplier
 * in DI — never from code, never from a fixture. With no credential stored
 * the adapter answers [ProviderError.Unauthorized] without touching the
 * network, but still serves its own disk cache (public metadata already
 * fetched needs no key to re-read).
 *
 * Honest limits, all documented in `docs/feature-expansion/provider-tmdb.md`:
 * - Search results carry only `genre_ids`; names come from the stable
 *   documented TV genre list, never from a guess.
 * - [getSeasonal] has no true seasonal endpoint behind it — it reads
 *   `/discover/tv` for the calendar quarter, so the page is a
 *   popularity-sorted snapshot, not a full-season listing.
 * - Episode air dates are dates without times, so they map to the start of
 *   the day in UTC, never to a guessed time.
 * - [getAvailability] reports what TMDB's watch/providers say for the
 *   region — catalog availability data, not a legal streaming guarantee.
 *
 * TMDB Terms: cache is capped at 24 hours (Terms §1.C allow at most
 * 6 months); content must never train ML/AI (§1.C) — this adapter only
 * displays/sorts what TMDB returns; on licence end the cache must be purged
 * (§1.D, via [ProviderCache.clear]).
 */
class TmdbProvider(
    private val client: OkHttpClient,
    private val cache: ProviderCache,
    private val auth: () -> TmdbAuth? = { null },
    private val json: Json = tmdbJson,
    private val language: String = "en-US",
    private val nowMillis: () -> Long = System::currentTimeMillis,
    private val sleep: suspend (Long) -> Unit = { delay(it.seconds) },
) : MetadataProvider {

    override val providerId: String = TmdbApi.PROVIDER_ID
    override val supportedTypes: Set<MediaKind> = setOf(MediaKind.DRAMA)

    override suspend fun searchCatalog(query: String, type: MediaKind, page: Int): ProviderResult<CatalogPage> {
        if (type != MediaKind.DRAMA || query.isBlank() || page < 1) return emptyPage()
        val trimmed = query.trim()
        val url = TmdbApi.BASE_URL.toHttpUrl().newBuilder()
            .addPathSegment("search")
            .addPathSegment("tv")
            .addQueryParameter("query", trimmed)
            .addQueryParameter("include_adult", "false")
            .addQueryParameter("language", language)
            .addQueryParameter("page", page.toString())
            .build()
        return fetchAndDecode(url.toRequest(), cacheKey = "search:$trimmed:$page") { body ->
            val dto = json.decodeFromString<TmdbSearchPageDto<TmdbTvSearchItemDto>>(body)
            CatalogPage(dto.results.map { it.toMediaDetails() }, hasNextPage = dto.page < dto.totalPages)
        }
    }

    override suspend fun getDetails(externalId: ExternalId, type: MediaKind): ProviderResult<MediaDetails> =
        fetchShow(externalId, type).map { it.toMediaDetails() }

    override suspend fun getEpisodes(externalId: ExternalId, type: MediaKind): ProviderResult<List<EpisodeInfo>> {
        if (!resolvable(externalId, type)) return ProviderResult.Failure(ProviderError.NotFound(externalId))
        val id = externalId.externalId
        val details = when (val result = fetchShow(externalId, type)) {
            is ProviderResult.Failure -> return result
            is ProviderResult.Success -> result.value
        }
        val episodes = mutableListOf<EpisodeInfo>()
        val seasons = details.seasons
            .mapNotNull { it.seasonNumber }
            .distinct()
            .sorted()
        for (seasonNumber in seasons) {
            val url = TmdbApi.BASE_URL.toHttpUrl().newBuilder()
                .addPathSegment("tv")
                .addPathSegment(id)
                .addPathSegment("season")
                .addPathSegment(seasonNumber.toString())
                .addQueryParameter("language", language)
                .build()
            val season = when (
                val result = fetchAndDecode(url.toRequest(), cacheKey = "episodes:$id:$seasonNumber") { body ->
                    json.decodeFromString<TmdbSeasonDto>(body)
                }
            ) {
                is ProviderResult.Failure -> return result
                is ProviderResult.Success -> result.value
            }
            episodes += season.episodes.map { it.toEpisodeInfo() }
        }
        return ProviderResult.Success(episodes, Instant.fromEpochMilliseconds(nowMillis()), isCache = false)
    }

    override suspend fun getSeasonal(year: Int, season: Season, type: MediaKind): ProviderResult<CatalogPage> {
        if (type != MediaKind.DRAMA) return emptyPage()
        val (from, to) = when (season) {
            Season.WINTER -> "$year-01-01" to "$year-03-31"
            Season.SPRING -> "$year-04-01" to "$year-06-30"
            Season.SUMMER -> "$year-07-01" to "$year-09-30"
            Season.FALL -> "$year-10-01" to "$year-12-31"
        }
        val url = TmdbApi.BASE_URL.toHttpUrl().newBuilder()
            .addPathSegment("discover")
            .addPathSegment("tv")
            .addQueryParameter("air_date.gte", from)
            .addQueryParameter("air_date.lte", to)
            .addQueryParameter("sort_by", "popularity.desc")
            .addQueryParameter("include_adult", "false")
            .addQueryParameter("language", language)
            .addQueryParameter("page", "1")
            .build()
        return fetchAndDecode(url.toRequest(), cacheKey = "discover:$from:$to") { body ->
            val dto = json.decodeFromString<TmdbSearchPageDto<TmdbTvSearchItemDto>>(body)
            CatalogPage(dto.results.map { it.toMediaDetails() }, hasNextPage = false)
        }
    }

    override suspend fun getAvailability(externalId: ExternalId, region: String): ProviderResult<AvailabilityInfo> {
        if (!resolvable(externalId, MediaKind.DRAMA)) {
            return ProviderResult.Failure(ProviderError.NotFound(externalId))
        }
        val id = externalId.externalId
        val url = TmdbApi.BASE_URL.toHttpUrl().newBuilder()
            .addPathSegment("tv")
            .addPathSegment(id)
            .addPathSegment("watch")
            .addPathSegment("providers")
            .build()
        val fetched = fetchAndDecode(url.toRequest(), cacheKey = "providers:$id") { body ->
            json.decodeFromString<TmdbWatchProvidersDto>(body)
        }
        if (fetched is ProviderResult.Failure) return fetched
        val dto = (fetched as ProviderResult.Success).value
        // TMDB keys the map by uppercase country code ("US", "ID"); normalize
        // so a lowercase caller gets the same answer instead of a silent
        // downgrade to METADATA_ONLY.
        val normalizedRegion = region.uppercase()
        val entry = dto.results[normalizedRegion]
        val offers = entry?.let { listOf(it.flatrate, it.rent, it.buy, it.free, it.ads) }.orEmpty()
        val hasOffer = offers.any { it.isNotEmpty() }
        return ProviderResult.Success(
            AvailabilityInfo(
                externalId = externalId,
                region = normalizedRegion,
                kind = if (hasOffer) AvailabilityKind.STREAMING_VERIFIED else AvailabilityKind.METADATA_ONLY,
                detailUrl = safeLink(entry?.link) ?: tmdbTvPageUrl(id),
                fetchedAt = fetched.fetchedAt,
            ),
            fetchedAt = fetched.fetchedAt,
            isCache = fetched.isCache,
        )
    }

    private fun tmdbTvPageUrl(id: String): String = "https://www.themoviedb.org/tv/$id"

    private suspend fun fetchShow(externalId: ExternalId, type: MediaKind): ProviderResult<TmdbTvDetailsDto> {
        if (!resolvable(externalId, type)) return ProviderResult.Failure(ProviderError.NotFound(externalId))
        val id = externalId.externalId
        val url = TmdbApi.BASE_URL.toHttpUrl().newBuilder()
            .addPathSegment("tv")
            .addPathSegment(id)
            .addQueryParameter("append_to_response", "external_ids")
            .addQueryParameter("language", language)
            .build()
        return fetchAndDecode(url.toRequest(), cacheKey = "show:$id", externalId = externalId) { body ->
            json.decodeFromString<TmdbTvDetailsDto>(body)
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
        val credential = auth()
            ?: return ProviderResult.Failure(ProviderError.Unauthorized(providerId))
        val urlBuilder = request.url.newBuilder()
        val requestBuilder = request.newBuilder()
        credential.applyTo(urlBuilder, requestBuilder)
        val authed = requestBuilder.url(urlBuilder.build()).build()
        val fetchedAt = Instant.fromEpochMilliseconds(nowMillis())
        return when (val result = retryOnRateLimited(sleep = sleep) { executeOnce(authed, externalId) }) {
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
