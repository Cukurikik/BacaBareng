package bacabareng.domain.provider

import bacabareng.domain.media.ExternalId

/** Shared failure taxonomy for every metadata provider. */
sealed interface ProviderError {
    /** No connectivity at all (DNS/connect failure). */
    data object Offline : ProviderError

    /** HTTP 429. [retryAfterSeconds] comes from the Retry-After header, null when absent. */
    data class RateLimited(val retryAfterSeconds: Long?) : ProviderError

    /** HTTP 404, or an id this provider cannot resolve. */
    data class NotFound(val externalId: ExternalId?) : ProviderError

    /** HTTP 401/403 — token expired, revoked, or missing. */
    data class Unauthorized(val providerId: String) : ProviderError

    /** Timeout, or any other HTTP failure. [httpCode] is null for transport failures. */
    data class ProviderUnavailable(val providerId: String, val httpCode: Int?) : ProviderError

    /** The response did not match the expected schema. */
    data class InvalidResponse(val providerId: String) : ProviderError
}
