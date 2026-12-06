package bacabareng.data.provider.tvmaze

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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/**
 * Contract tests for the TVmaze adapter. No real network: every response comes from a
 * canned [CannedInterceptor] serving [TvMazeFixtures].
 */
class TvMazeProviderTest {

    @TempDir
    lateinit var root: File

    private var time = 1_700_000_000_000L

    private fun TestScope.provider(
        ttl: Duration = 60.minutes,
        sleeps: MutableList<Long>? = null,
        handler: (Request) -> Response,
    ): Pair<TvMazeProvider, CannedInterceptor> {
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
        val provider = TvMazeProvider(
            client = client,
            cache = cache,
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

    private val domeId = ExternalId(provider = "tvmaze", externalId = "1")

    @Test
    fun `search maps show fields including attribution`() = runTest {
        val (provider, _) = provider { request -> request.testResponse(200, TvMazeFixtures.searchJson) }

        val page = provider.searchCatalog("under the dome", MediaKind.DRAMA, 1).success().value

        page.items.size shouldBe 2
        page.hasNextPage shouldBe false
        val dome = page.items[0]
        dome.title shouldBe "Under the Dome"
        dome.genres shouldBe listOf("Drama", "Science-Fiction", "Thriller")
        dome.status shouldBe "Ended"
        dome.language shouldBe "English"
        dome.network shouldBe "CBS"
        dome.country shouldBe "US"
        dome.rating shouldBe 6.5
        dome.runtimeMinutes shouldBe 60
        dome.coverUrl shouldBe "https://static.tvmaze.com/uploads/images/original_untouched/81/202627.jpg"
        dome.synopsis shouldBe "Under the Dome is the story of a small town sealed off by a dome."
        dome.firstAirDate shouldBe Instant.parse("2013-06-24T00:00:00Z")
        dome.lastAirDate shouldBe Instant.parse("2015-09-10T00:00:00Z")
        // Fixture officialSite is http: — dropped to null by the §7.4 https: allowlist.
        dome.homepageUrl shouldBe null
        dome.externalIds shouldBe mapOf("tvrage" to "25988", "thetvdb" to "264492", "imdb" to "tt1553656")
        dome.providerAttribution shouldBe TvMazeApi.ATTRIBUTION
    }

    @Test
    fun `search maps a show without image rating or summary as nulls`() = runTest {
        val (provider, _) = provider { request -> request.testResponse(200, TvMazeFixtures.searchJson) }

        val bay = provider.searchCatalog("mystery", MediaKind.DRAMA, 1).success().value.items[1]

        bay.title shouldBe "Mystery Bay"
        bay.coverUrl shouldBe null
        bay.rating shouldBe null
        bay.synopsis shouldBe null
        bay.lastAirDate shouldBe null
        bay.network shouldBe "StreamCo"
        bay.externalIds shouldBe emptyMap()
    }

    @Test
    fun `search answers blank queries other pages and other types without network`() = runTest {
        val (provider, canned) = provider { request -> request.testResponse(200, TvMazeFixtures.searchJson) }

        provider.searchCatalog("  ", MediaKind.DRAMA, 1).success().value.items shouldBe emptyList()
        provider.searchCatalog("dome", MediaKind.DRAMA, 2).success().value.items shouldBe emptyList()
        provider.searchCatalog("dome", MediaKind.ANIME, 1).success().value.items shouldBe emptyList()

        canned.calls shouldBe 0
    }

    @Test
    fun `detail maps a show and reports 404 as NotFound`() = runTest {
        val (provider, _) = provider { request ->
            when (request.url.encodedPath) {
                "/shows/1" -> request.testResponse(200, TvMazeFixtures.showOneJson)
                else -> request.testResponse(404, "Not Found")
            }
        }

        val details = provider.getDetails(domeId, MediaKind.DRAMA).success().value
        details.title shouldBe "Under the Dome"
        details.externalId shouldBe domeId

        provider.getDetails(ExternalId("tvmaze", "999"), MediaKind.DRAMA).failure() shouldBe
            ProviderError.NotFound(ExternalId("tvmaze", "999"))
    }

    @Test
    fun `detail refuses ids it cannot resolve without network`() = runTest {
        val (provider, canned) = provider { request -> request.testResponse(200, TvMazeFixtures.showOneJson) }

        provider.getDetails(ExternalId("tvmaze", "abc"), MediaKind.DRAMA).failure() shouldBe
            ProviderError.NotFound(ExternalId("tvmaze", "abc"))
        provider.getDetails(ExternalId("tmdb", "1"), MediaKind.DRAMA).failure() shouldBe
            ProviderError.NotFound(ExternalId("tmdb", "1"))
        provider.getDetails(domeId, MediaKind.ANIME).failure() shouldBe
            ProviderError.NotFound(domeId)

        canned.calls shouldBe 0
    }

    @Test
    fun `episodes request specials and map regular special and dateless rows`() = runTest {
        val (provider, canned) = provider { request -> request.testResponse(200, TvMazeFixtures.episodesJson) }

        val episodes = provider.getEpisodes(domeId, MediaKind.DRAMA).success().value

        canned.requests.single().url.queryParameter("specials") shouldBe "1"
        episodes.size shouldBe 3
        val pilot = episodes[0]
        pilot.title shouldBe "Pilot"
        pilot.seasonNumber shouldBe 1
        pilot.episodeNumber shouldBe 1
        pilot.kind shouldBe EpisodeKind.REGULAR
        pilot.airDate shouldBe Instant.parse("2013-06-25T02:00:00+00:00")
        pilot.synopsis shouldBe "When the dome appears, chaos follows."
        val special = episodes[2]
        special.title shouldBe "Behind the Dome"
        special.kind shouldBe EpisodeKind.SPECIAL
        // airstamp is missing: airdate + airtime without a zone stay unknown, never guessed.
        special.airDate shouldBe null
        special.imageUrl shouldBe null
        special.synopsis shouldBe null
    }

    @Test
    fun `seasonal reads the schedule of the season start and deduplicates shows`() = runTest {
        val (provider, canned) = provider { request -> request.testResponse(200, TvMazeFixtures.scheduleJson) }

        val page = provider.getSeasonal(2026, Season.SPRING, MediaKind.DRAMA).success().value

        canned.requests.single().url.queryParameter("date") shouldBe "2026-04-01"
        canned.requests.single().url.queryParameter("embed") shouldBe "show"
        page.items.map { it.title } shouldBe listOf("Under the Dome", "Mystery Bay")
        page.hasNextPage shouldBe false
    }

    @Test
    fun `seasonal uses the first day of each season`() = runTest {
        val (provider, canned) = provider { request -> request.testResponse(200, TvMazeFixtures.scheduleJson) }

        for (season in Season.entries) {
            provider.getSeasonal(2026, season, MediaKind.DRAMA).success()
        }

        canned.requests.map { it.url.queryParameter("date") } shouldBe
            listOf("2026-01-01", "2026-04-01", "2026-07-01", "2026-10-01")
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
                request.testResponse(200, TvMazeFixtures.searchJson)
            }
        }

        val page = provider.searchCatalog("dome", MediaKind.DRAMA, 1).success().value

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

        provider.searchCatalog("dome", MediaKind.DRAMA, 1).failure() shouldBe
            ProviderError.RateLimited(retryAfterSeconds = null)
        canned.calls shouldBe 3
        sleeps shouldBe listOf(1L, 2L)
    }

    @Test
    fun `timeout is provider unavailable and unknown host is offline`() = runTest {
        val (timeoutProvider, _) = provider { throw SocketTimeoutException("Read timed out") }
        timeoutProvider.searchCatalog("dome", MediaKind.DRAMA, 1).failure() shouldBe
            ProviderError.ProviderUnavailable(providerId = "tvmaze", httpCode = null)

        val (offlineProvider, _) = provider { throw UnknownHostException("api.tvmaze.com") }
        offlineProvider.searchCatalog("dome", MediaKind.DRAMA, 1).failure() shouldBe
            ProviderError.Offline
    }

    @Test
    fun `a body that does not match the schema is an invalid response`() = runTest {
        val (provider, _) = provider { request -> request.testResponse(200, TvMazeFixtures.MALFORMED_JSON) }

        provider.getDetails(domeId, MediaKind.DRAMA).failure() shouldBe
            ProviderError.InvalidResponse(providerId = "tvmaze")
    }

    @Test
    fun `a cached search answers from disk and refetches after expiry`() = runTest {
        val (provider, canned) = provider(
            handler = { request -> request.testResponse(200, TvMazeFixtures.searchJson) },
            ttl = 1.seconds,
        )

        val first = provider.searchCatalog("dome", MediaKind.DRAMA, 1).success()
        first.isCache shouldBe false
        first.fetchedAt shouldBe Instant.fromEpochMilliseconds(time)
        canned.calls shouldBe 1

        val second = provider.searchCatalog("dome", MediaKind.DRAMA, 1).success()
        second.isCache shouldBe true
        second.fetchedAt shouldBe Instant.fromEpochMilliseconds(time)
        canned.calls shouldBe 1

        time += 2_000
        val third = provider.searchCatalog("dome", MediaKind.DRAMA, 1).success()
        third.isCache shouldBe false
        canned.calls shouldBe 2
    }

    @Test
    fun `availability is metadata only with the show page as detail url`() = runTest {
        val (provider, _) = provider { request ->
            when (request.url.encodedPath) {
                "/shows/1" -> request.testResponse(200, TvMazeFixtures.showOneJson)
                else -> request.testResponse(404, "Not Found")
            }
        }

        val availability = provider.getAvailability(domeId, "ID").success().value
        availability.kind shouldBe AvailabilityKind.METADATA_ONLY
        availability.region shouldBe "ID"
        availability.detailUrl shouldBe "https://www.tvmaze.com/shows/1/under-the-dome"

        provider.getAvailability(ExternalId("tvmaze", "999"), "ID").failure() shouldBe
            ProviderError.NotFound(ExternalId("tvmaze", "999"))
    }

    @Test
    fun `non-https images and unsafe links are dropped by mapping`() {
        val show = TvMazeShowDto(
            id = 1,
            name = "X",
            image = TvMazeImageDto(
                medium = "http://example.com/m.jpg",
                original = "http://example.com/o.jpg",
            ),
            officialSite = "javascript:alert(1)",
        )
        val details = show.toMediaDetails()
        details.coverUrl shouldBe null
        details.homepageUrl shouldBe null

        val episode = TvMazeEpisodeDto(id = 1, image = TvMazeImageDto(original = "http://example.com/e.jpg"))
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
    fun `cancelling search cancels the underlying call`() {
        runBlocking {
            val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
            try {
                val slow = Interceptor { chain ->
                    while (!chain.call().isCanceled()) Thread.sleep(10)
                    throw IOException("Canceled")
                }
                val client = OkHttpClient.Builder().addInterceptor(slow).build()
                val cache = ProviderCache(
                    directory = File(root, "entries"),
                    indexFile = File(root, "index/cache.index"),
                    ttl = 60.minutes,
                    scope = scope,
                    now = { time },
                )
                val provider = TvMazeProvider(client, cache, nowMillis = { time })
                val deferred = async { provider.searchCatalog("dome", MediaKind.DRAMA, 1) }
                delay(200)
                deferred.cancel()
                assertThrows<CancellationException> { deferred.await() }
            } finally {
                scope.cancel()
            }
        }
    }
}
