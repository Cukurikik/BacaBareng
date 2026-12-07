package bacabareng.data.provider.tmdb

import bacabareng.data.provider.CannedInterceptor
import bacabareng.data.provider.ProviderCache
import bacabareng.data.provider.testResponse
import bacabareng.domain.media.ExternalId
import bacabareng.domain.media.MediaKind
import bacabareng.domain.provider.AvailabilityKind
import bacabareng.domain.provider.EpisodeKind
import bacabareng.domain.provider.ProviderError
import bacabareng.domain.provider.ProviderResult
import bacabareng.domain.provider.Season
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/**
 * Contract tests for the TMDB adapter. No real network: every response comes from a
 * canned [CannedInterceptor] serving [TmdbFixtures]. No real credential is used
 * anywhere here — the auth values below are obvious fakes (`fake-…-for-tests`).
 */
class TmdbProviderTest {

    @TempDir
    lateinit var root: File

    private var time = 1_700_000_000_000L

    private fun TestScope.provider(
        ttl: Duration = 24.hours,
        auth: () -> TmdbAuth? = { TmdbAuth.BearerV4("fake-v4-token-for-tests") },
        sleeps: MutableList<Long>? = null,
        handler: (Request) -> Response,
    ): Pair<TmdbProvider, CannedInterceptor> {
        val canned = CannedInterceptor(handler)
        val client = OkHttpClient.Builder().addInterceptor(canned).build()
        val cache = ProviderCache(
            directory = File(root, "entries"),
            indexFile = File(root, "index/cache.index"),
            ttl = ttl,
            scope = backgroundScope,
            ioDispatcher = StandardTestDispatcher(testScheduler),
            now = { time },
        )
        val provider = TmdbProvider(
            client = client,
            cache = cache,
            auth = auth,
            nowMillis = { time },
            sleep = { seconds -> sleeps?.add(seconds) },
        )
        return provider to canned
    }

    private fun <T> ProviderResult<T>.success(): ProviderResult.Success<T> {
        check(this is ProviderResult.Success) { "expected success, got $this" }
        return this
    }

    private fun <T> ProviderResult<T>.failure(): ProviderError {
        check(this is ProviderResult.Failure) { "expected failure, got $this" }
        return this.error
    }

    private val harborId = ExternalId(provider = "tmdb", externalId = "12345")

    @Test
    fun `search maps tv fields including attribution and genre names`() = runTest {
        val (provider, canned) = provider { request -> request.testResponse(200, TmdbFixtures.searchJson) }

        val page = provider.searchCatalog("harbor", MediaKind.DRAMA, 1).success().value

        canned.requests.single().url.queryParameter("include_adult") shouldBe "false"
        canned.requests.single().url.queryParameter("language") shouldBe "en-US"
        canned.requests.single().url.queryParameter("page") shouldBe "1"
        page.items.size shouldBe 2
        page.hasNextPage shouldBe true
        val harbor = page.items[0]
        harbor.title shouldBe "Harbor Lights"
        harbor.originalTitle shouldBe "Harbor Lights"
        harbor.genres shouldBe listOf("Drama", "Mystery")
        harbor.language shouldBe "ko"
        harbor.country shouldBe "KR"
        harbor.rating shouldBe 8.2
        harbor.coverUrl shouldBe "https://image.tmdb.org/t/p/w500/poster123.jpg"
        harbor.synopsis shouldBe "A lighthouse keeper watches the town change."
        harbor.firstAirDate shouldBe Instant.parse("2021-03-05T00:00:00Z")
        harbor.providerAttribution shouldBe TmdbApi.ATTRIBUTION
    }

    @Test
    fun `search maps a sparse row with unknown genre and no votes as nulls`() = runTest {
        val (provider, _) = provider { request -> request.testResponse(200, TmdbFixtures.searchJson) }

        val bay = provider.searchCatalog("mystery", MediaKind.DRAMA, 1).success().value.items[1]

        bay.title shouldBe "Mystery Bay"
        bay.coverUrl shouldBe null
        bay.synopsis shouldBe null
        bay.firstAirDate shouldBe null
        bay.country shouldBe null
        // Unknown genre id 999999 is dropped, not guessed; vote_count 0 means unrated.
        bay.genres shouldBe emptyList()
        bay.rating shouldBe null
    }

    @Test
    fun `search answers blank queries other types and pages below one without network`() = runTest {
        val (provider, canned) = provider { request -> request.testResponse(200, TmdbFixtures.searchJson) }

        provider.searchCatalog("  ", MediaKind.DRAMA, 1).success().value.items shouldBe emptyList()
        provider.searchCatalog("harbor", MediaKind.DRAMA, 0).success().value.items shouldBe emptyList()
        provider.searchCatalog("harbor", MediaKind.ANIME, 1).success().value.items shouldBe emptyList()
        provider.searchCatalog("harbor", MediaKind.MANGA, 1).success().value.items shouldBe emptyList()

        canned.calls shouldBe 0
    }

    @Test
    fun `search passes the requested page through and reports the last page`() = runTest {
        val (provider, canned) = provider { request ->
            // The canned fixture is page 1 of 2; answer page 2 with the same
            // body but its page number corrected, the way the real API would.
            val body = if (request.url.queryParameter("page") == "2") {
                TmdbFixtures.searchJson.replace("\"page\": 1", "\"page\": 2")
            } else {
                TmdbFixtures.searchJson
            }
            request.testResponse(200, body)
        }

        val page = provider.searchCatalog("harbor", MediaKind.DRAMA, 2).success().value

        canned.requests.single().url.queryParameter("page") shouldBe "2"
        // Fixture total_pages is 2, so page 2 has no next page.
        page.hasNextPage shouldBe false
    }

    @Test
    fun `detail maps a show and reports 404 as NotFound`() = runTest {
        val (provider, canned) = provider { request ->
            when (request.url.encodedPath) {
                "/3/tv/12345" -> request.testResponse(200, TmdbFixtures.showJson)
                else -> request.testResponse(404, "Not Found")
            }
        }

        val details = provider.getDetails(harborId, MediaKind.DRAMA).success().value
        details.title shouldBe "Harbor Lights"
        details.externalId shouldBe harborId
        details.status shouldBe "Ended"
        details.genres shouldBe listOf("Drama", "Mystery")
        details.network shouldBe "Harbor TV"
        details.country shouldBe "KR"
        details.language shouldBe "ko"
        details.rating shouldBe 8.2
        details.runtimeMinutes shouldBe 60
        details.firstAirDate shouldBe Instant.parse("2021-03-05T00:00:00Z")
        details.lastAirDate shouldBe Instant.parse("2023-11-20T00:00:00Z")
        details.coverUrl shouldBe "https://image.tmdb.org/t/p/w500/poster123.jpg"
        details.homepageUrl shouldBe "https://example.com/harbor-lights"
        details.externalIds shouldBe mapOf("imdb" to "tt1234567", "thetvdb" to "424242")
        details.providerAttribution shouldBe TmdbApi.ATTRIBUTION

        canned.requests.single().url.queryParameter("append_to_response") shouldBe "external_ids"

        provider.getDetails(ExternalId("tmdb", "999"), MediaKind.DRAMA).failure() shouldBe
            ProviderError.NotFound(ExternalId("tmdb", "999"))
    }

    @Test
    fun `detail refuses ids it cannot resolve without network`() = runTest {
        val (provider, canned) = provider { request -> request.testResponse(200, TmdbFixtures.showJson) }

        provider.getDetails(ExternalId("tmdb", "abc"), MediaKind.DRAMA).failure() shouldBe
            ProviderError.NotFound(ExternalId("tmdb", "abc"))
        provider.getDetails(ExternalId("tvmaze", "12345"), MediaKind.DRAMA).failure() shouldBe
            ProviderError.NotFound(ExternalId("tvmaze", "12345"))
        provider.getDetails(harborId, MediaKind.ANIME).failure() shouldBe
            ProviderError.NotFound(harborId)

        canned.calls shouldBe 0
    }

    @Test
    fun `episodes fetch every season and mark season zero as specials`() = runTest {
        val (provider, canned) = provider { request ->
            when (request.url.encodedPath) {
                "/3/tv/12345" -> request.testResponse(200, TmdbFixtures.showJson)
                "/3/tv/12345/season/0" -> request.testResponse(200, TmdbFixtures.seasonZeroJson)
                "/3/tv/12345/season/1" -> request.testResponse(200, TmdbFixtures.seasonOneJson)
                "/3/tv/12345/season/2" -> request.testResponse(200, TmdbFixtures.seasonTwoJson)
                else -> request.testResponse(404, "Not Found")
            }
        }

        val episodes = provider.getEpisodes(harborId, MediaKind.DRAMA).success().value

        canned.calls shouldBe 4
        episodes.size shouldBe 5
        val special = episodes[0]
        special.title shouldBe "Behind the Light"
        special.seasonNumber shouldBe 0
        special.episodeNumber shouldBe 1
        special.kind shouldBe EpisodeKind.SPECIAL
        special.airDate shouldBe Instant.parse("2022-01-01T00:00:00Z")
        special.imageUrl shouldBe "https://image.tmdb.org/t/p/w300/still555.jpg"
        val pilot = episodes[1]
        pilot.title shouldBe "First Light"
        pilot.seasonNumber shouldBe 1
        pilot.episodeNumber shouldBe 1
        pilot.kind shouldBe EpisodeKind.REGULAR
        pilot.airDate shouldBe Instant.parse("2021-03-05T00:00:00Z")
        pilot.runtimeMinutes shouldBe 60
        val dateless = episodes[2]
        dateless.title shouldBe "Low Tide"
        // No air_date from TMDB stays unknown, never a guessed date.
        dateless.airDate shouldBe null
        dateless.runtimeMinutes shouldBe null
        dateless.imageUrl shouldBe null
        dateless.synopsis shouldBe null
    }

    @Test
    fun `seasonal reads discover for the calendar quarter`() = runTest {
        val (provider, canned) = provider { request -> request.testResponse(200, TmdbFixtures.searchJson) }

        val page = provider.getSeasonal(2026, Season.SPRING, MediaKind.DRAMA).success().value

        val request = canned.requests.single()
        request.url.encodedPath shouldBe "/3/discover/tv"
        request.url.queryParameter("air_date.gte") shouldBe "2026-04-01"
        request.url.queryParameter("air_date.lte") shouldBe "2026-06-30"
        request.url.queryParameter("sort_by") shouldBe "popularity.desc"
        page.items.size shouldBe 2
        page.hasNextPage shouldBe false
    }

    @Test
    fun `seasonal uses the first and last day of each quarter`() = runTest {
        val (provider, canned) = provider { request -> request.testResponse(200, TmdbFixtures.searchJson) }

        for (season in Season.entries) {
            provider.getSeasonal(2026, season, MediaKind.DRAMA).success()
        }

        canned.requests.map { it.url.queryParameter("air_date.gte") } shouldBe
            listOf("2026-01-01", "2026-04-01", "2026-07-01", "2026-10-01")
        canned.requests.map { it.url.queryParameter("air_date.lte") } shouldBe
            listOf("2026-03-31", "2026-06-30", "2026-09-30", "2026-12-31")
    }

    @Test
    fun `availability reports streaming verified when the region has an offer`() = runTest {
        val (provider, _) = provider { request -> request.testResponse(200, TmdbFixtures.watchProvidersJson) }

        val availability = provider.getAvailability(harborId, "ID").success().value
        availability.kind shouldBe AvailabilityKind.STREAMING_VERIFIED
        availability.region shouldBe "ID"
        availability.detailUrl shouldBe
            "https://www.themoviedb.org/tv/12345-harbor-lights/watch?locale=ID"

        val rented = provider.getAvailability(harborId, "US").success().value
        rented.kind shouldBe AvailabilityKind.STREAMING_VERIFIED
    }

    @Test
    fun `availability normalizes a lowercase region to the tmdb country code`() = runTest {
        val (provider, _) = provider { request -> request.testResponse(200, TmdbFixtures.watchProvidersJson) }

        // TMDB keys its watch/providers map by uppercase country code ("ID",
        // "US"); a caller passing "id" must get the same answer, not a silent
        // downgrade to METADATA_ONLY.
        val lower = provider.getAvailability(harborId, "id").success().value
        lower.kind shouldBe AvailabilityKind.STREAMING_VERIFIED
        lower.region shouldBe "ID"
        lower.detailUrl shouldBe
            "https://www.themoviedb.org/tv/12345-harbor-lights/watch?locale=ID"

        val rented = provider.getAvailability(harborId, "us").success().value
        rented.kind shouldBe AvailabilityKind.STREAMING_VERIFIED
        rented.region shouldBe "US"

        lower shouldBe provider.getAvailability(harborId, "ID").success().value
    }

    @Test
    fun `availability without a region entry is metadata only with the tmdb page`() = runTest {
        val (provider, _) = provider { request -> request.testResponse(200, TmdbFixtures.watchProvidersEmptyJson) }

        val availability = provider.getAvailability(harborId, "ID").success().value
        availability.kind shouldBe AvailabilityKind.METADATA_ONLY
        availability.detailUrl shouldBe "https://www.themoviedb.org/tv/12345"
    }

    @Test
    fun `rate limit retries once the server says so and then succeeds`() = runTest {
        val sleeps = mutableListOf<Long>()
        var first = true
        val (provider, canned) = provider(sleeps = sleeps) { request ->
            if (first) {
                first = false
                request.testResponse(429, "Slow down", mapOf("Retry-After" to "2"))
            } else {
                request.testResponse(200, TmdbFixtures.searchJson)
            }
        }

        val page = provider.searchCatalog("harbor", MediaKind.DRAMA, 1).success().value

        page.items.size shouldBe 2
        canned.calls shouldBe 2
        sleeps shouldBe listOf(2L)
    }

    @Test
    fun `rate limit without Retry-After backs off and gives up after three attempts`() = runTest {
        val sleeps = mutableListOf<Long>()
        val (provider, canned) = provider(sleeps = sleeps) { request ->
            request.testResponse(429, "Slow down")
        }

        provider.searchCatalog("harbor", MediaKind.DRAMA, 1).failure() shouldBe
            ProviderError.RateLimited(retryAfterSeconds = null)
        canned.calls shouldBe 3
        sleeps shouldBe listOf(1L, 2L)
    }

    @Test
    fun `timeout is provider unavailable and unknown host is offline`() = runTest {
        val (timeoutProvider, _) = provider { throw SocketTimeoutException("Read timed out") }
        timeoutProvider.searchCatalog("harbor", MediaKind.DRAMA, 1).failure() shouldBe
            ProviderError.ProviderUnavailable(providerId = "tmdb", httpCode = null)

        val (offlineProvider, _) = provider { throw UnknownHostException("api.themoviedb.org") }
        offlineProvider.searchCatalog("harbor", MediaKind.DRAMA, 1).failure() shouldBe
            ProviderError.Offline
    }

    @Test
    fun `a body that does not match the schema is an invalid response`() = runTest {
        val (provider, _) = provider { request -> request.testResponse(200, TmdbFixtures.MALFORMED_JSON) }

        provider.getDetails(harborId, MediaKind.DRAMA).failure() shouldBe
            ProviderError.InvalidResponse(providerId = "tmdb")
    }

    @Test
    fun `a cached search answers from disk and refetches after expiry`() = runTest {
        val (provider, canned) = provider(
            handler = { request -> request.testResponse(200, TmdbFixtures.searchJson) },
            ttl = 1.seconds,
        )

        val first = provider.searchCatalog("harbor", MediaKind.DRAMA, 1).success()
        first.isCache shouldBe false
        first.fetchedAt shouldBe Instant.fromEpochMilliseconds(time)
        canned.calls shouldBe 1

        val second = provider.searchCatalog("harbor", MediaKind.DRAMA, 1).success()
        second.isCache shouldBe true
        second.fetchedAt shouldBe Instant.fromEpochMilliseconds(time)
        canned.calls shouldBe 1

        time += 2_000
        val third = provider.searchCatalog("harbor", MediaKind.DRAMA, 1).success()
        third.isCache shouldBe false
        canned.calls shouldBe 2
    }

    @Test
    fun `bearer v4 travels in a header and never in the url`() = runTest {
        val (provider, canned) = provider(
            auth = { TmdbAuth.BearerV4("fake-v4-token-for-tests") },
        ) { request -> request.testResponse(200, TmdbFixtures.searchJson) }

        provider.searchCatalog("harbor", MediaKind.DRAMA, 1).success()

        val request = canned.requests.single()
        request.header("Authorization") shouldBe "Bearer fake-v4-token-for-tests"
        request.url.queryParameter("api_key") shouldBe null
    }

    @Test
    fun `api key v3 travels as a query parameter`() = runTest {
        val (provider, canned) = provider(
            auth = { TmdbAuth.ApiKeyV3("fake-v3-key-for-tests") },
        ) { request -> request.testResponse(200, TmdbFixtures.searchJson) }

        provider.searchCatalog("harbor", MediaKind.DRAMA, 1).success()

        val request = canned.requests.single()
        request.header("Authorization") shouldBe null
        request.url.queryParameter("api_key") shouldBe "fake-v3-key-for-tests"
    }

    @Test
    fun `no stored credential answers unauthorized without network`() = runTest {
        val (provider, canned) = provider(
            auth = { null },
        ) { request -> request.testResponse(200, TmdbFixtures.searchJson) }

        provider.searchCatalog("harbor", MediaKind.DRAMA, 1).failure() shouldBe
            ProviderError.Unauthorized(providerId = "tmdb")
        provider.getDetails(harborId, MediaKind.DRAMA).failure() shouldBe
            ProviderError.Unauthorized(providerId = "tmdb")

        canned.calls shouldBe 0
    }

    @Test
    fun `auth values never print in toString`() {
        TmdbAuth.ApiKeyV3("fake-v3-key-for-tests").toString() shouldBe "ApiKeyV3([REDACTED])"
        TmdbAuth.BearerV4("fake-v4-token-for-tests").toString() shouldBe "BearerV4([REDACTED])"
    }

    @Test
    fun `non-https images and unsafe links are dropped by mapping`() {
        val show = TmdbTvDetailsDto(
            id = 1,
            name = "X",
            posterPath = "http://example.com/poster.jpg",
            homepage = "javascript:alert(1)",
        )
        val details = show.toMediaDetails()
        details.coverUrl shouldBe null
        details.homepageUrl shouldBe null

        val episode = TmdbEpisodeDto(id = 1, stillPath = "http://example.com/still.jpg")
        episode.toEpisodeInfo().imageUrl shouldBe null
    }

    @Test
    fun `safeLink accepts https and drops http and active schemes`() {
        safeLink("https://example.com/show") shouldBe "https://example.com/show"
        safeLink("http://example.com/show") shouldBe null
        safeLink("javascript:alert(1)") shouldBe null
        safeLink("data:text/html,hi") shouldBe null
        safeLink("intent://example.com#Intent;end") shouldBe null
        safeLink("file:///etc/passwd") shouldBe null
        safeLink(null) shouldBe null
    }

    @Test
    fun `unknown tv genre ids are dropped and known ones map to names`() {
        TMDB_TV_GENRES[18] shouldBe "Drama"
        TMDB_TV_GENRES[10765] shouldBe "Sci-Fi & Fantasy"
        TMDB_TV_GENRES[999999] shouldBe null
    }
}
