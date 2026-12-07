package bacabareng.data.provider

import android.content.Context
import bacabareng.app.di.AppBindings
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
 * Registry + DI wiring for the TVmaze provider (M2). No real network: the provider
 * here only answers registry lookups, and the cache test only touches temp dirs.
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

    private fun fakeContext(): Context = mockk {
        every { cacheDir } returns File(root, "cache")
        every { noBackupFilesDir } returns File(root, "no_backup")
    }

    private fun TestScope.diCache(): ProviderCache =
        AppBindings.providesProviderCache(fakeContext(), Json { ignoreUnknownKeys = true }, backgroundScope)

    @Test
    fun `registry lists exactly one provider, TVmaze`() = runTest {
        val registry = MetadataProviderRegistry(tvMazeProvider())

        registry.providers.size shouldBe 1
        registry.providers.single().providerId shouldBe TvMazeApi.PROVIDER_ID
    }

    @Test
    fun `registered provider supports DRAMA only`() = runTest {
        val provider = tvMazeProvider()

        provider.supportedTypes shouldBe setOf(MediaKind.DRAMA)
    }

    @Test
    fun `providerFor returns TVmaze for DRAMA and nothing for ANIME or MANGA`() = runTest {
        val provider = tvMazeProvider()
        val registry = MetadataProviderRegistry(provider)

        registry.providerFor(MediaKind.DRAMA) shouldBe provider
        // TVmaze is not an anime basis: an anime lookup must not return it in disguise.
        registry.providerFor(MediaKind.ANIME) shouldBe null
        registry.providerFor(MediaKind.MANGA) shouldBe null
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
}
