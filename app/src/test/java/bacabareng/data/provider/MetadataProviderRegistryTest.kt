package bacabareng.data.provider

import android.content.Context
import bacabareng.app.di.AppBindings
import bacabareng.data.provider.tmdb.TmdbApi
import bacabareng.data.provider.tmdb.TmdbAuth
import bacabareng.data.provider.tmdb.TmdbProvider
import bacabareng.data.provider.tvmaze.TvMazeApi
import bacabareng.data.provider.tvmaze.TvMazeProvider
import bacabareng.domain.media.MediaKind
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.time.Instant

/**
 * Registry + DI wiring for the TVmaze and TMDB providers. No real network: the
 * providers here only answer registry lookups, and the cache test only touches
 * temp dirs. No real credential is used — the TMDB auth below is an obvious fake.
 */
class MetadataProviderRegistryTest {

    @TempDir
    lateinit var root: File

    private fun TestScope.tvMazeProvider(): TvMazeProvider {
        val canned = CannedInterceptor { request -> request.testResponse(200, "{}") }
        val client = OkHttpClient.Builder().addInterceptor(canned).build()
        val cache = ProviderCache(
            directory = File(root, "entries"),
            indexFile = File(root, "index/cache.index"),
            ttl = TvMazeApi.METADATA_TTL,
            scope = backgroundScope,
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )
        return TvMazeProvider(client, cache)
    }

    private fun TestScope.tmdbProvider(): TmdbProvider {
        val canned = CannedInterceptor { request -> request.testResponse(200, "{}") }
        val client = OkHttpClient.Builder().addInterceptor(canned).build()
        val cache = ProviderCache(
            directory = File(root, "tmdb-entries"),
            indexFile = File(root, "tmdb-index/cache.index"),
            ttl = TmdbApi.METADATA_TTL,
            scope = backgroundScope,
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )
        return TmdbProvider(
            client = client,
            cache = cache,
            auth = { TmdbAuth.BearerV4("fake-v4-token-for-tests") },
        )
    }

    private fun TestScope.registry(): MetadataProviderRegistry =
        MetadataProviderRegistry(tvMazeProvider(), tmdbProvider())

    private fun fakeContext(): Context = mockk {
        every { cacheDir } returns File(root, "cache")
        every { noBackupFilesDir } returns File(root, "no_backup")
    }

    private fun TestScope.diCache(): ProviderCache =
        AppBindings.providesProviderCache(fakeContext(), Json { ignoreUnknownKeys = true }, backgroundScope)

    @Test
    fun `registry lists TVmaze first and TMDB second`() = runTest {
        val registry = registry()

        registry.providers.map { it.providerId } shouldBe listOf(
            TvMazeApi.PROVIDER_ID,
            TmdbApi.PROVIDER_ID,
        )
    }

    @Test
    fun `registered providers support DRAMA only`() = runTest {
        val registry = registry()

        registry.providers.forEach { provider ->
            provider.supportedTypes shouldBe setOf(MediaKind.DRAMA)
        }
    }

    @Test
    fun `providerFor returns TVmaze first for DRAMA and nothing for ANIME or MANGA`() = runTest {
        val tvMaze = tvMazeProvider()
        val registry = MetadataProviderRegistry(tvMaze, tmdbProvider())

        registry.providerFor(MediaKind.DRAMA) shouldBe tvMaze
        // TVmaze is not an anime basis: an anime lookup must not return it in disguise.
        registry.providerFor(MediaKind.ANIME) shouldBe null
        registry.providerFor(MediaKind.MANGA) shouldBe null
    }

    @Test
    fun `tmdb provider is reachable from the registry by id`() = runTest {
        val registry = registry()

        val tmdb = registry.providers.single { it.providerId == TmdbApi.PROVIDER_ID }
        tmdb.supportedTypes shouldBe setOf(MediaKind.DRAMA)
    }

    @Test
    fun `DI provider cache writes entries under the app cache directory`() = runTest {
        val cache = diCache()

        cache.put("search:dome", "{}", Instant.fromEpochMilliseconds(1_700_000_000_000L))

        val entries = File(root, "cache/provider_cache")
        entries.isDirectory shouldBe true
        entries.listFiles().orEmpty().isNotEmpty() shouldBe true
        // A second cache over the same directories reads the entry back.
        diCache().get("search:dome")?.body shouldBe "{}"
    }

    @Test
    fun `DI factory builds a TVmaze provider backed by the DI cache`() = runTest {
        val provider = AppBindings.providesTvMazeProvider(diCache())

        provider.providerId shouldBe TvMazeApi.PROVIDER_ID
        provider.supportedTypes shouldBe setOf(MediaKind.DRAMA)
    }

    @Test
    fun `DI factory builds a TMDB provider backed by its own cache`() = runTest {
        val store: com.bacabareng.app.data.security.CredentialStore = mockk {
            every { get(any()) } returns null
        }
        val provider = AppBindings.providesTmdbProvider(
            fakeContext(),
            Json { ignoreUnknownKeys = true },
            backgroundScope,
            store,
        )

        provider.providerId shouldBe TmdbApi.PROVIDER_ID
        provider.supportedTypes shouldBe setOf(MediaKind.DRAMA)
    }
}
