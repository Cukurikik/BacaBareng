package bacabareng.data.provider.tvmaze

import bacabareng.data.provider.ProviderLoggingInterceptor
import com.bacabareng.app.network.interceptor.UserAgentInterceptor
import com.bacabareng.app.network.interceptor.rateLimitHost
import okhttp3.ConnectionPool
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** TVmaze constants (04-provider-research.md §8, §18.1). */
object TvMazeApi {
    const val PROVIDER_ID = "tvmaze"
    const val BASE_URL = "https://api.tvmaze.com"
    const val HOST = "api.tvmaze.com"

    /** At least 20 requests every 10 seconds per IP; 429 means back off and retry. */
    const val MAX_REQUESTS_PER_WINDOW = 20
    val RATE_LIMIT_WINDOW = 10.seconds

    /** The TVmaze load balancer caches output for 60 minutes; so does this client. */
    val METADATA_TTL = 60.minutes

    /** CC BY-SA 4.0 attribution, carried on every [bacabareng.domain.provider.MediaDetails]. */
    const val ATTRIBUTION =
        "Data provided by TVmaze (https://www.tvmaze.com), licensed under CC BY-SA 4.0"
}

/**
 * Builds the TVmaze client: per-host rate limiting (20 req / 10 s), a descriptive
 * User-Agent, and redacted logging. Only one idle connection is kept — TVmaze docs warn
 * an IP can be blocked for leaving more than one idle connection open.
 *
 * [userAgent] is injected (e.g. `BacaBareng/1.0.0 (Android; https://github.com/Cukurikik/BacaBareng)`)
 * so the adapter stays constructible in JVM tests without BuildConfig.
 */
fun createTvMazeOkHttpClient(userAgent: String, log: (String) -> Unit = {}): OkHttpClient =
    OkHttpClient.Builder()
        .rateLimitHost(
            TvMazeApi.BASE_URL.toHttpUrl(),
            TvMazeApi.MAX_REQUESTS_PER_WINDOW,
            TvMazeApi.RATE_LIMIT_WINDOW,
        )
        .addInterceptor(UserAgentInterceptor { userAgent })
        .addInterceptor(ProviderLoggingInterceptor(log))
        .connectionPool(ConnectionPool(maxIdleConnections = 1, keepAliveDuration = 5, timeUnit = TimeUnit.MINUTES))
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()
