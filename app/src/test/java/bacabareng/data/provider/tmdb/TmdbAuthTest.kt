package bacabareng.data.provider.tmdb

import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import org.junit.jupiter.api.Test

/**
 * Classification of a credential the user typed in settings
 * ([TmdbAuth.fromUserInput]). Shape only — no real credential is used here;
 * the values below are obvious fakes.
 */
class TmdbAuthTest {

    @Test
    fun `a 32 character lowercase hex value is a v3 key`() {
        TmdbAuth.fromUserInput("0123456789abcdef0123456789abcdef") shouldBe
            TmdbAuth.ApiKeyV3("0123456789abcdef0123456789abcdef")
    }

    @Test
    fun `a three segment token is a v4 token`() {
        val token = "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiIxIn0.abc-def_123"

        TmdbAuth.fromUserInput(token) shouldBe TmdbAuth.BearerV4(token)
    }

    @Test
    fun `blank input classifies as no credential`() {
        TmdbAuth.fromUserInput("") shouldBe null
        TmdbAuth.fromUserInput("   ") shouldBe null
    }

    @Test
    fun `surrounding whitespace is trimmed before classifying`() {
        TmdbAuth.fromUserInput("  0123456789abcdef0123456789abcdef  ") shouldBe
            TmdbAuth.ApiKeyV3("0123456789abcdef0123456789abcdef")
    }

    @Test
    fun `values matching neither shape classify as no credential`() {
        TmdbAuth.fromUserInput("not-a-tmdb-credential") shouldBe null
        // 31 hex characters: one short of a v3 key.
        TmdbAuth.fromUserInput("0123456789abcdef0123456789abcde") shouldBe null
        // Uppercase hex is not the documented v3 shape.
        TmdbAuth.fromUserInput("0123456789ABCDEF0123456789ABCDEF") shouldBe null
        // Two segments are not a JWT.
        TmdbAuth.fromUserInput("header.payload") shouldBe null
        // An empty segment is not a JWT.
        TmdbAuth.fromUserInput("header..signature") shouldBe null
    }

    @Test
    fun `auth values never print the credential`() {
        TmdbAuth.ApiKeyV3("0123456789abcdef0123456789abcdef").toString() shouldBe
            "ApiKeyV3([REDACTED])"
        TmdbAuth.BearerV4("header.payload.signature").toString() shouldBe
            "BearerV4([REDACTED])"
        TmdbAuth.fromUserInput("0123456789abcdef0123456789abcdef")
            .shouldBeInstanceOf<TmdbAuth.ApiKeyV3>()
    }
}
