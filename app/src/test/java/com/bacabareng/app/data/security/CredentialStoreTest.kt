package com.bacabareng.app.data.security

import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode

@Execution(ExecutionMode.CONCURRENT)
class CredentialStoreTest {

    private val store: CredentialStore = InMemoryCredentialStore()

    @Test
    fun `put then get returns the value`() {
        store.put(CredentialKey.tmdbReadAccessToken(), "token-value")

        store.get(CredentialKey.tmdbReadAccessToken()) shouldBe "token-value"
    }

    @Test
    fun `get of a missing key returns null`() {
        store.get(CredentialKey.tmdbApiKey()) shouldBe null
    }

    @Test
    fun `put overwrites the previous value`() {
        store.put(CredentialKey.oauthAccessToken("mal"), "first")
        store.put(CredentialKey.oauthAccessToken("mal"), "second")

        store.get(CredentialKey.oauthAccessToken("mal")) shouldBe "second"
    }

    @Test
    fun `remove deletes only that key`() {
        store.put(CredentialKey.oauthAccessToken("mal"), "access")
        store.put(CredentialKey.oauthRefreshToken("mal"), "refresh")

        store.remove(CredentialKey.oauthAccessToken("mal"))

        store.get(CredentialKey.oauthAccessToken("mal")) shouldBe null
        store.get(CredentialKey.oauthRefreshToken("mal")) shouldBe "refresh"
    }

    @Test
    fun `clearAll removes every credential`() {
        store.put(CredentialKey.tmdbApiKey(), "tmdb")
        store.put(CredentialKey.oauthClientId("shikimori"), "client-id")
        store.put(CredentialKey.oauthClientSecret("shikimori"), "client-secret")
        store.put(CredentialKey.oauthAccessToken("bangumi"), "access")
        store.put(CredentialKey.oauthRefreshToken("bangumi"), "refresh")

        store.clearAll()

        store.get(CredentialKey.tmdbApiKey()) shouldBe null
        store.get(CredentialKey.oauthClientId("shikimori")) shouldBe null
        store.get(CredentialKey.oauthClientSecret("shikimori")) shouldBe null
        store.get(CredentialKey.oauthAccessToken("bangumi")) shouldBe null
        store.get(CredentialKey.oauthRefreshToken("bangumi")) shouldBe null
    }

    @Test
    fun `keys for different providers do not collide`() {
        store.put(CredentialKey.oauthAccessToken("mal"), "mal-token")
        store.put(CredentialKey.oauthAccessToken("kitsu"), "kitsu-token")

        store.get(CredentialKey.oauthAccessToken("mal")) shouldBe "mal-token"
        store.get(CredentialKey.oauthAccessToken("kitsu")) shouldBe "kitsu-token"
        CredentialKey.oauthAccessToken("mal").raw shouldNotBe CredentialKey.oauthAccessToken("kitsu").raw
    }

    @Test
    fun `oauth key factories reject a blank provider id`() {
        assertThrows<IllegalArgumentException> { CredentialKey.oauthAccessToken("") }
        assertThrows<IllegalArgumentException> { CredentialKey.oauthClientSecret("   ") }
    }

    @Test
    fun `oauth key factories normalize provider id case and whitespace`() {
        CredentialKey.oauthAccessToken(" MAL ").raw shouldBe CredentialKey.oauthAccessToken("mal").raw

        store.put(CredentialKey.oauthAccessToken("MAL"), "mal-token")

        store.get(CredentialKey.oauthAccessToken("  mal ")) shouldBe "mal-token"
    }
}
