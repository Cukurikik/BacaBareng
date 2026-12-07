package bacabareng.data.provider.tmdb

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

/** Structural check that the TMDB client carries the wiring the provider contract needs. */
class TmdbClientFactoryTest {

    @Test
    fun `the factory wires rate limiting user agent redacted logging and timeouts`() {
        val client = createTmdbOkHttpClient(
            "BacaBareng/1.0.0-test (https://github.com/Cukurikik/BacaBareng)",
        )

        client.interceptors.map { it::class.java.simpleName } shouldBe listOf(
            "RateLimitInterceptor",
            "UserAgentInterceptor",
            "ProviderLoggingInterceptor",
        )
        client.connectTimeoutMillis shouldBe 10_000
        client.readTimeoutMillis shouldBe 30_000
    }
}
