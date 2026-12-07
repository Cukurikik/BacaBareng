package bacabareng.data.provider

import okhttp3.Interceptor
import okhttp3.Response

/** Header names whose values must never reach a log (S4). Compared case-insensitively. */
object SensitiveHeaders {
    private val sensitiveNames = setOf("authorization", "cookie", "set-cookie")

    fun isSensitive(name: String): Boolean = name.lowercase() in sensitiveNames

    fun redactedValue(name: String, value: String): String =
        if (isSensitive(name)) "[REDACTED]" else value
}

/**
 * Query parameters whose values must never reach a log (S6). TMDB v3 sends
 * its API key as `?api_key=` — the key is in the URL by the provider's own
 * design, so the logger strips it here instead of trusting every caller.
 */
private val sensitiveQueryParamRegex =
    Regex("([?&](?:api_key|access_token)=)[^&]*")

fun redactSensitiveQueryParams(url: String): String =
    sensitiveQueryParamRegex.replace(url, "$1[REDACTED]")

/**
 * Logs one line per request and one per response, with sensitive header values redacted.
 * No body is ever logged: bodies may carry tokens, and request URLs must stay secret-free (S6).
 */
class ProviderLoggingInterceptor(private val log: (String) -> Unit) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val headers = request.headers.joinToString(", ") { (name, value) ->
            "$name: ${SensitiveHeaders.redactedValue(name, value)}"
        }
        log("${request.method} ${redactSensitiveQueryParams(request.url.toString())} [$headers]")
        val response = chain.proceed(request)
        log("${request.method} ${redactSensitiveQueryParams(request.url.toString())} -> ${response.code}")
        return response
    }
}
