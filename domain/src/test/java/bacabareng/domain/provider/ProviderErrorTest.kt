package bacabareng.domain.provider

import bacabareng.domain.media.ExternalId
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

/**
 * Pins the §6.2 error taxonomy: an exhaustive `when` over [ProviderError] must keep
 * compiling — and keep a distinct label — when a variant is added or renamed.
 */
class ProviderErrorTest {

    @Test
    fun `every provider error maps to a distinct category`() {
        val errors = listOf(
            ProviderError.Offline,
            ProviderError.RateLimited(retryAfterSeconds = 2),
            ProviderError.NotFound(ExternalId(provider = "tvmaze", externalId = "1")),
            ProviderError.Unauthorized(providerId = "tvmaze"),
            ProviderError.ProviderUnavailable(providerId = "tvmaze", httpCode = 503),
            ProviderError.InvalidResponse(providerId = "tvmaze"),
        )
        val labels = errors.map { error ->
            when (error) {
                ProviderError.Offline -> "offline"
                is ProviderError.RateLimited -> "rate-limited"
                is ProviderError.NotFound -> "not-found"
                is ProviderError.Unauthorized -> "unauthorized"
                is ProviderError.ProviderUnavailable -> "unavailable"
                is ProviderError.InvalidResponse -> "invalid-response"
            }
        }
        labels.toSet().size shouldBe errors.size
    }
}
