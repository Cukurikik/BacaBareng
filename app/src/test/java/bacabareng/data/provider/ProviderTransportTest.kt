package bacabareng.data.provider

import bacabareng.domain.media.ExternalId
import bacabareng.domain.provider.ProviderError
import bacabareng.domain.provider.ProviderResult
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import kotlinx.coroutines.test.runTest
import okhttp3.Headers
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Instant

/** Unit tests for the shared provider transport: no network, no adapter involved. */
class ProviderTransportTest {

    private val id = ExternalId(provider = "tvmaze", externalId = "1")

    private fun response(code: Int, headers: Map<String, String> = emptyMap()) =
        Request.Builder().url("https://api.tvmaze.com/shows/1").build()
            .testResponse(code, "", headers)

    @Test
    fun `http statuses map to the shared taxonomy`() {
        response(429, mapOf("Retry-After" to "120")).toProviderError("tvmaze", id) shouldBe
            ProviderError.RateLimited(retryAfterSeconds = 120)
        response(429).toProviderError("tvmaze", id) shouldBe
            ProviderError.RateLimited(retryAfterSeconds = null)
        response(404).toProviderError("tvmaze", id) shouldBe ProviderError.NotFound(id)
        response(401).toProviderError("tvmaze", id) shouldBe ProviderError.Unauthorized("tvmaze")
        response(403).toProviderError("tvmaze", id) shouldBe ProviderError.Unauthorized("tvmaze")
        response(500).toProviderError("tvmaze", id) shouldBe
            ProviderError.ProviderUnavailable(providerId = "tvmaze", httpCode = 500)
    }

    @Test
    fun `retry-after parses seconds and http dates`() {
        Headers.headersOf("Retry-After", "120").parseRetryAfterSeconds() shouldBe 120
        Headers.headersOf("Retry-After", "-5").parseRetryAfterSeconds() shouldBe 0
        Headers.headersOf("Retry-After", "soon").parseRetryAfterSeconds() shouldBe null
        Headers.headersOf().parseRetryAfterSeconds() shouldBe null
        // Wed, 21 Oct 2015 07:28:00 GMT is 1445412480 seconds after the epoch.
        val date = Headers.headersOf("Retry-After", "Wed, 21 Oct 2015 07:28:00 GMT")
        date.parseRetryAfterSeconds(nowMillis = 1_445_412_480_000 - 60_000) shouldBe 60
        date.parseRetryAfterSeconds(nowMillis = 1_445_412_480_000 + 60_000) shouldBe 0
    }

    @Test
    fun `transport failures map to offline or unavailable and cancellation escapes`() {
        UnknownHostException("api.tvmaze.com").toProviderError("tvmaze") shouldBe ProviderError.Offline
        ConnectException("refused").toProviderError("tvmaze") shouldBe ProviderError.Offline
        SocketTimeoutException("read timed out").toProviderError("tvmaze") shouldBe
            ProviderError.ProviderUnavailable(providerId = "tvmaze", httpCode = null)
        IOException("broken pipe").toProviderError("tvmaze") shouldBe
            ProviderError.ProviderUnavailable(providerId = "tvmaze", httpCode = null)
        assertThrows<CancellationException> {
            CancellationException("cancelled").toProviderError("tvmaze")
        }
    }

    @Test
    fun `retry honours retry-after then backs off and stops after three attempts`() = runTest {
        val sleeps = mutableListOf<Long>()
        var attempts = 0
        val result = retryOnRateLimited(
            sleep = { seconds -> sleeps += seconds },
        ) {
            attempts++
            when (attempts) {
                1 -> ProviderResult.Failure(ProviderError.RateLimited(retryAfterSeconds = 5))
                2 -> ProviderResult.Failure(ProviderError.RateLimited(retryAfterSeconds = null))
                else -> ProviderResult.Success("ok", fetchedAt = Instant.fromEpochMilliseconds(0), isCache = false)
            }
        }

        (result as ProviderResult.Success).value shouldBe "ok"
        attempts shouldBe 3
        sleeps shouldBe listOf(5L, 2L)
    }

    @Test
    fun `retry does not retry other failures`() = runTest {
        val sleeps = mutableListOf<Long>()
        var attempts = 0
        val result = retryOnRateLimited(
            sleep = { seconds -> sleeps += seconds },
        ) {
            attempts++
            ProviderResult.Failure(ProviderError.NotFound(id))
        }

        (result as ProviderResult.Failure).error shouldBe ProviderError.NotFound(id)
        attempts shouldBe 1
        sleeps shouldBe emptyList()
    }

    @Test
    fun `sensitive header values are redacted`() {
        SensitiveHeaders.redactedValue("Authorization", "Bearer fake-token-xyz") shouldBe "[REDACTED]"
        SensitiveHeaders.redactedValue("AUTHORIZATION", "Bearer fake-token-xyz") shouldBe "[REDACTED]"
        SensitiveHeaders.redactedValue("Cookie", "session=abc") shouldBe "[REDACTED]"
        SensitiveHeaders.redactedValue("Set-Cookie", "session=abc") shouldBe "[REDACTED]"
        SensitiveHeaders.redactedValue("User-Agent", "BacaBareng/1.0.0") shouldBe "BacaBareng/1.0.0"
        SensitiveHeaders.redactedValue("X-Custom", "visible") shouldBe "visible"
    }

    @Test
    fun `the logging interceptor never logs a token`() {
        val lines = mutableListOf<String>()
        val client = OkHttpClient.Builder()
            .addInterceptor(ProviderLoggingInterceptor(lines::add))
            .addInterceptor(CannedInterceptor { request -> request.testResponse(200, "{}") })
            .build()
        val request = Request.Builder()
            .url("https://api.tvmaze.com/shows/1")
            .header("Authorization", "Bearer fake-token-xyz")
            .header("Cookie", "session=abc")
            .build()

        client.newCall(request).execute().close()

        val logged = lines.joinToString("\n")
        logged shouldContain "[REDACTED]"
        logged shouldContain "-> 200"
        logged shouldNotContain "fake-token-xyz"
        logged shouldNotContain "session=abc"
    }

    @Test
    fun `the logging interceptor redacts api key query parameters`() {
        val lines = mutableListOf<String>()
        val client = OkHttpClient.Builder()
            .addInterceptor(ProviderLoggingInterceptor(lines::add))
            .addInterceptor(CannedInterceptor { request -> request.testResponse(200, "{}") })
            .build()
        val request = Request.Builder()
            .url("https://api.themoviedb.org/3/search/tv?query=harbor&api_key=fake-v3-key-for-tests")
            .build()

        client.newCall(request).execute().close()

        val logged = lines.joinToString("\n")
        logged shouldContain "api_key=[REDACTED]"
        logged shouldNotContain "fake-v3-key-for-tests"
    }

    @Test
    fun `redactSensitiveQueryParams leaves other parameters alone`() {
        redactSensitiveQueryParams("https://example.com/search?query=harbor&page=2") shouldBe
            "https://example.com/search?query=harbor&page=2"
        redactSensitiveQueryParams("https://example.com/x?api_key=abc&other=1") shouldBe
            "https://example.com/x?api_key=[REDACTED]&other=1"
        redactSensitiveQueryParams("https://example.com/x?access_token=tok") shouldBe
            "https://example.com/x?access_token=[REDACTED]"
    }
}
