package bacabareng.data.provider

import bacabareng.domain.provider.ProviderError
import bacabareng.domain.provider.ProviderResult
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.seconds

/**
 * Retries [block] while it fails with [ProviderError.RateLimited], honouring Retry-After
 * when the provider sent one, capped at [retryAfterCapSeconds]. Without a header the wait
 * doubles per attempt (1s, 2s, …). Only rate limiting retries — every other failure returns
 * immediately. [sleep] is injectable so tests never wait for real.
 */
suspend fun <T> retryOnRateLimited(
    maxAttempts: Int = 3,
    retryAfterCapSeconds: Long = 30,
    sleep: suspend (seconds: Long) -> Unit = { delay(it.seconds) },
    block: suspend () -> ProviderResult<T>,
): ProviderResult<T> {
    require(maxAttempts >= 1) { "maxAttempts must be at least 1" }
    require(retryAfterCapSeconds >= 0) { "retryAfterCapSeconds must not be negative" }
    var attempt = 1
    while (true) {
        val result = block()
        val error = (result as? ProviderResult.Failure)?.error
        if (error !is ProviderError.RateLimited || attempt >= maxAttempts) return result
        val wait = (error.retryAfterSeconds ?: (1L shl (attempt - 1))).coerceIn(0, retryAfterCapSeconds)
        sleep(wait)
        attempt++
    }
}
