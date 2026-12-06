package bacabareng.domain.provider

import kotlin.time.Instant

/**
 * Result of a provider call. Adapters never throw a raw exception to callers — every failure
 * is a [Failure] carrying a [ProviderError] (P9).
 */
sealed interface ProviderResult<out T> {
    data class Success<T>(val value: T, val fetchedAt: Instant, val isCache: Boolean) : ProviderResult<T>
    data class Failure(val error: ProviderError) : ProviderResult<Nothing>
}
