package bacabareng.data.provider.tmdb

import bacabareng.data.provider.ProviderLoggingInterceptor
import com.bacabareng.app.network.interceptor.UserAgentInterceptor
import com.bacabareng.app.network.interceptor.rateLimitHost
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds

/** TMDB constants (04-provider-research.md §7, §18.1). */
object TmdbApi {
    const val PROVIDER_ID = "tmdb"
    const val BASE_URL = "https://api.themoviedb.org/3"
    const val HOST = "api.themoviedb.org"

    /**
     * TMDB's documented upper limit sits "somewhere in the 40 requests per
     * second range" and can change at any time (rate-limiting page, updated
     * 2025-10-20; the old 40 req / 10 s limit was disabled 2019-12-16 — do not
     * quote it). The client-side cap below is deliberately far under that
     * ceiling: 30 requests per 10 seconds. 429s are still honoured by the
     * shared retry (max 3 attempts, Retry-After capped at 30 s).
     */
    const val MAX_REQUESTS_PER_WINDOW = 30
    val RATE_LIMIT_WINDOW = 10.seconds

    /**
     * Cache TTL for TMDB responses: 24 hours. The API Terms §1.C forbid
     * caching TMDB content longer than 6 months, so 24 hours is far inside
     * the allowed window; §1.D also requires purging all TMDB content if the
     * licence ends, which [bacabareng.data.provider.ProviderCache.clear]
     * supports per provider cache.
     */
    val METADATA_TTL = 24.hours

    /** TMDB image host. Sizes come from the official configuration sizes. */
    const val IMAGE_BASE_URL = "https://image.tmdb.org/t/p/"

    /** Poster size used for [bacabareng.domain.provider.MediaDetails.coverUrl]. */
    const val POSTER_SIZE = "w500"

    /** Episode still size used for [bacabareng.domain.provider.EpisodeInfo.imageUrl]. */
    const val STILL_SIZE = "w300"

    /**
     * Attribution notice, API Terms §3. The Terms print the notice with a
     * bracketed placeholder ("This [website, program, service, application,
     * product] uses TMDB …"); the word "application" is substituted here.
     * The TMDB logo must be shown next to it in the UI — the logo asset
     * itself is a UI follow-up, not part of this adapter.
     */
    const val ATTRIBUTION =
        "This application uses TMDB and the TMDB APIs but is not endorsed, certified, or otherwise approved by TMDB."
}

/**
 * Builds the TMDB client: per-host rate limiting (30 req / 10 s), a descriptive
 * User-Agent, and redacted logging. Auth is NOT added here — the provider
 * applies [TmdbAuth] per request so v3 (query) and v4 (header) stay swappable
 * without rebuilding the client.
 *
 * [userAgent] is injected (e.g. `BacaBareng/1.0.0 (Android; https://github.com/Cukurikik/BacaBareng)`)
 * so the adapter stays constructible in JVM tests without BuildConfig.
 */
fun createTmdbOkHttpClient(userAgent: String, log: (String) -> Unit = {}): OkHttpClient =
    OkHttpClient.Builder()
        .rateLimitHost(
            TmdbApi.BASE_URL.toHttpUrl(),
            TmdbApi.MAX_REQUESTS_PER_WINDOW,
            TmdbApi.RATE_LIMIT_WINDOW,
        )
        .addInterceptor(UserAgentInterceptor { userAgent })
        .addInterceptor(ProviderLoggingInterceptor(log))
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()
