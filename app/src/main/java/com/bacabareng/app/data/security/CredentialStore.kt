package com.bacabareng.app.data.security

import java.io.IOException
import java.security.GeneralSecurityException

/**
 * Encrypted storage for Stage 4 credentials: the TMDB API key / read access token,
 * OAuth client id/secret pairs, and user OAuth access/refresh tokens.
 *
 * Rules that bind every caller (security-privacy-review.md §7.3):
 * - S1: values are never hardcoded; they arrive from the user or from a provider
 *   registration the owner performed, and are only ever held here.
 * - S2: the Android implementation keeps its keys in the Android Keystore and its
 *   values in EncryptedSharedPreferences; nothing in this store is ever written to
 *   the default SharedPreferences, so backup never sees it (S5).
 * - S4: values stored here must never be logged, including in error messages.
 * - S6: values stored here must never be sent as URL query parameters; use headers.
 * - S10: rotating an app credential means replacing the value held here, never a
 *   code change; [clearAll] removes every credential on logout.
 *
 * Failure mode: the Android implementation creates its encrypted file lazily,
 * so the first call on any method below can throw [GeneralSecurityException]
 * (Keystore unavailable or corrupt) or [IOException] (the file cannot be read
 * or written). Callers that must survive that — background sync in particular
 * — have to catch it at the call site; a failed first use must never take the
 * app down with it. [InMemoryCredentialStore] never throws.
 */
interface CredentialStore {

    @Throws(GeneralSecurityException::class, IOException::class)
    fun put(key: CredentialKey, value: String)

    @Throws(GeneralSecurityException::class, IOException::class)
    fun get(key: CredentialKey): String?

    @Throws(GeneralSecurityException::class, IOException::class)
    fun remove(key: CredentialKey)

    @Throws(GeneralSecurityException::class, IOException::class)
    fun clearAll()
}

/**
 * A namespaced key inside a [CredentialStore]. Keys are built only through the
 * factories below so that adapters cannot collide with each other or with the
 * legacy plaintext `track_token_*` keys, which live elsewhere and are not
 * migrated by this store (SEC-02).
 */
@JvmInline
value class CredentialKey(val raw: String) {

    companion object {

        /** TMDB API key v3 (32 hex chars). Prefer the v4 read access token instead (S6). */
        fun tmdbApiKey(): CredentialKey = CredentialKey("tmdb_api_key_v3")

        /** TMDB API Read Access Token v4, sent as `Authorization: Bearer`. */
        fun tmdbReadAccessToken(): CredentialKey = CredentialKey("tmdb_read_access_token_v4")

        fun oauthClientId(providerId: String): CredentialKey =
            CredentialKey("oauth_${oauthProviderId(providerId)}_client_id")

        fun oauthClientSecret(providerId: String): CredentialKey =
            CredentialKey("oauth_${oauthProviderId(providerId)}_client_secret")

        fun oauthAccessToken(providerId: String): CredentialKey =
            CredentialKey("oauth_${oauthProviderId(providerId)}_access_token")

        fun oauthRefreshToken(providerId: String): CredentialKey =
            CredentialKey("oauth_${oauthProviderId(providerId)}_refresh_token")

        // Provider ids are normalized (trim + lowercase) so two spellings of
        // one provider cannot produce two different keys.
        private fun oauthProviderId(providerId: String): String {
            val normalized = providerId.trim().lowercase()
            require(normalized.isNotBlank()) { "providerId must not be blank" }
            return normalized
        }
    }
}
