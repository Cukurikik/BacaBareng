package bacabareng.domain.source.model

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

/**
 * `Source.isBundled` marks the sources that ship with the app: extension
 * sources stay unbundled unless explicitly marked, so the "Sumber Bawaan"
 * section never claims an extension source as bundled.
 */
class SourceIsBundledTest {

    private fun source(isBundled: Boolean = false): Source {
        return Source(
            id = 1L,
            lang = "id",
            name = "Test",
            supportsLatest = true,
            isStub = false,
            isBundled = isBundled,
        )
    }

    @Test
    fun `sources are not bundled by default`() {
        source().isBundled shouldBe false
    }

    @Test
    fun `explicitly bundled sources keep the flag`() {
        source(isBundled = true).isBundled shouldBe true
    }
}
