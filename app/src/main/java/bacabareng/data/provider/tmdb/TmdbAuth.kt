package bacabareng.data.provider.tmdb

import okhttp3.HttpUrl
import okhttp3.Request

/**
 * How this adapter authenticates against TMDB (04-provider-research.md §7).
 *
 * TMDB issues two credentials for the same application: an API Key v3 (32 hex
 * characters, sent as `?api_key=`) and an API Read Access Token v4 (a long JWT,
 * sent as `Authorization: Bearer`). The docs recommend Bearer v4, and the
 * Stage 4 owner checklist decided Bearer v4 for the adapter — a token in a
 * header never lands in a logged URL (S6), while a v3 key does. The v3 shape
 * is kept only as a fallback for a 32-character key the user enters in
 * settings, and the [ProviderLoggingInterceptor] redacts `api_key=` from every
 * logged URL so the fallback cannot leak either.
 *
 * The credential is always the app user's own, entered at runtime and read
 * from the encrypted credential store (owner decision 2026-12-07: no
 * developer credential is baked into the app). Which mode was proven live is
 * recorded in `docs/feature-expansion/stage5-completion-f10.md`: at the time
 * this adapter was written the vault stored a TVmaze token, not a TMDB key,
 * so neither mode has a live proof yet — both are built and tested against
 * canned responses. Prefer [BearerV4] whenever both are present.
 *
 * [toString] never prints the credential: a data-class default would.
 */
sealed interface TmdbAuth {

    /** Adds this credential to a request built from [url]. */
    fun applyTo(url: HttpUrl.Builder, request: Request.Builder)

    companion object {
        private val v3KeyRegex = Regex("^[0-9a-f]{32}$")
        private val jwtShapeRegex = Regex("^[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+$")

        /**
         * Classifies a credential the user typed in settings, or null when it
         * matches neither TMDB shape (blank, or anything else). A 32-character
         * lowercase hex value is a v3 key; three non-empty base64url segments
         * are a v4 token. Shape only — a value is proven by a live call, never
         * by this check.
         */
        fun fromUserInput(value: String): TmdbAuth? {
            val trimmed = value.trim()
            if (trimmed.isEmpty()) return null
            if (v3KeyRegex.matches(trimmed)) return ApiKeyV3(trimmed)
            if (jwtShapeRegex.matches(trimmed)) return BearerV4(trimmed)
            return null
        }
    }

    /** TMDB API Key v3 — sent as the `api_key` query parameter (docs fallback). */
    data class ApiKeyV3(val key: String) : TmdbAuth {
        override fun applyTo(url: HttpUrl.Builder, request: Request.Builder) {
            url.addQueryParameter("api_key", key)
        }

        override fun toString(): String = "ApiKeyV3([REDACTED])"
    }

    /** TMDB API Read Access Token v4 — sent as `Authorization: Bearer` (preferred). */
    data class BearerV4(val token: String) : TmdbAuth {
        override fun applyTo(url: HttpUrl.Builder, request: Request.Builder) {
            request.header("Authorization", "Bearer $token")
        }

        override fun toString(): String = "BearerV4([REDACTED])"
    }
}
