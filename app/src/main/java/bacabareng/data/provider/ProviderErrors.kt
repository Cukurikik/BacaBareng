package bacabareng.data.provider

import bacabareng.domain.media.ExternalId
import bacabareng.domain.provider.ProviderError
import okhttp3.Headers
import okhttp3.Response
import java.io.IOException
import java.net.ConnectException
import java.net.UnknownHostException
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import kotlin.coroutines.cancellation.CancellationException

/** Maps an HTTP response to the shared [ProviderError] taxonomy (§6.2). Reads headers only. */
fun Response.toProviderError(providerId: String, externalId: ExternalId? = null): ProviderError =
    when (code) {
        429 -> ProviderError.RateLimited(retryAfterSeconds = headers.parseRetryAfterSeconds())
        404 -> ProviderError.NotFound(externalId)
        401, 403 -> ProviderError.Unauthorized(providerId)
        else -> ProviderError.ProviderUnavailable(providerId, httpCode = code)
    }

/**
 * Seconds from [Retry-After]: a bare number, or an HTTP-date minus [nowMillis].
 * Null when the header is absent or unparseable — the caller falls back to its own backoff.
 */
fun Headers.parseRetryAfterSeconds(nowMillis: Long = System.currentTimeMillis()): Long? {
    val raw = get("Retry-After")?.trim() ?: return null
    raw.toLongOrNull()?.let { return it.coerceAtLeast(0) }
    return try {
        val at = ZonedDateTime.parse(raw, DateTimeFormatter.RFC_1123_DATE_TIME).toInstant().toEpochMilli()
        ((at - nowMillis) / 1000).coerceAtLeast(0)
    } catch (_: DateTimeParseException) {
        null
    }
}

/**
 * Maps a transport failure to the shared taxonomy. Cancellation is never converted —
 * it must keep propagating so the caller can stop work.
 */
fun Throwable.toProviderError(providerId: String): ProviderError {
    if (this is CancellationException) throw this
    return when (this) {
        is UnknownHostException, is ConnectException -> ProviderError.Offline
        is IOException -> ProviderError.ProviderUnavailable(providerId, httpCode = null)
        else -> ProviderError.ProviderUnavailable(providerId, httpCode = null)
    }
}
