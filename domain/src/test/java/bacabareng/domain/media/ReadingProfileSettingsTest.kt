package bacabareng.domain.media

import bacabareng.domain.media.model.ReadingProfileSettings
import bacabareng.domain.media.model.ReadingProfileSettingsParser
import bacabareng.domain.media.model.ReadingProfileSettingsResolver
import bacabareng.domain.media.model.ResolvedReadingSettings
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class ReadingProfileSettingsTest {

    private val global = ResolvedReadingSettings(
        readingMode = 2,
        imageScaleType = 1,
        zoomStart = 1,
        cropBorders = false,
        cropBordersWebtoon = false,
        webtoonSidePadding = 0,
        navigationModePager = 0,
        navigationModeWebtoon = 0,
    )

    @Test
    fun `settings round-trip through json exactly`() {
        val settings = ReadingProfileSettings(
            readingMode = 4,
            imageScaleType = 3,
            zoomStart = 2,
            cropBorders = true,
            cropBordersWebtoon = true,
            webtoonSidePadding = 10,
            navigationModePager = 1,
            navigationModeWebtoon = 4,
        )
        ReadingProfileSettingsParser.parse(settings.toJson()) shouldBe settings
    }

    @Test
    fun `version-only json parses to empty settings`() {
        val parsed = ReadingProfileSettingsParser.parse("""{"v":1}""")
        parsed shouldBe ReadingProfileSettings()
        parsed?.isEmpty shouldBe true
    }

    @Test
    fun `partial settings keep the unset fields null`() {
        val parsed = ReadingProfileSettingsParser.parse("""{"v":1,"readingMode":4}""")
        parsed?.readingMode shouldBe 4
        parsed?.imageScaleType shouldBe null
        parsed?.isEmpty shouldBe false
    }

    @Test
    fun `malformed json parses to null`() {
        ReadingProfileSettingsParser.parse("{not json") shouldBe null
        ReadingProfileSettingsParser.parse("") shouldBe null
        ReadingProfileSettingsParser.parse("[1,2]") shouldBe null
    }

    @Test
    fun `wrong version parses to null`() {
        ReadingProfileSettingsParser.parse("""{"v":2,"readingMode":4}""") shouldBe null
        ReadingProfileSettingsParser.parse("""{"readingMode":4}""") shouldBe null
    }

    @Test
    fun `unknown field parses to null`() {
        ReadingProfileSettingsParser.parse("""{"v":1,"theme":1}""") shouldBe null
    }

    @Test
    fun `out-of-range value parses to null`() {
        ReadingProfileSettingsParser.parse("""{"v":1,"readingMode":0}""") shouldBe null
        ReadingProfileSettingsParser.parse("""{"v":1,"readingMode":6}""") shouldBe null
        ReadingProfileSettingsParser.parse("""{"v":1,"imageScaleType":7}""") shouldBe null
        ReadingProfileSettingsParser.parse("""{"v":1,"zoomStart":0}""") shouldBe null
        ReadingProfileSettingsParser.parse("""{"v":1,"webtoonSidePadding":26}""") shouldBe null
        ReadingProfileSettingsParser.parse("""{"v":1,"navigationModePager":6}""") shouldBe null
    }

    @Test
    fun `wrong value type parses to null`() {
        ReadingProfileSettingsParser.parse("""{"v":1,"readingMode":"webtoon"}""") shouldBe null
        ReadingProfileSettingsParser.parse("""{"v":1,"cropBorders":1}""") shouldBe null
    }

    @Test
    fun `object array or null values parse to null, never throw`() {
        ReadingProfileSettingsParser.parse("""{"v":{"a":1}}""") shouldBe null
        ReadingProfileSettingsParser.parse("""{"v":[1]}""") shouldBe null
        ReadingProfileSettingsParser.parse("""{"v":null}""") shouldBe null
        ReadingProfileSettingsParser.parse("""{"v":1,"readingMode":{"a":1}}""") shouldBe null
        ReadingProfileSettingsParser.parse("""{"v":1,"readingMode":[4]}""") shouldBe null
        ReadingProfileSettingsParser.parse("""{"v":1,"cropBorders":[true]}""") shouldBe null
        ReadingProfileSettingsParser.parse("""{"v":1,"cropBorders":null}""") shouldBe null
        ReadingProfileSettingsParser.parse("""{"v":1,"readingMode":null}""") shouldBe null
    }

    @Test
    fun `profile overrides global only where it sets a field`() {
        val profile = ReadingProfileSettings(readingMode = 4, cropBorders = true)
        val resolved = ReadingProfileSettingsResolver.resolve(global, profile, mangaReadingModeFlag = 0)
        resolved.readingMode shouldBe 4
        resolved.cropBorders shouldBe true
        resolved.imageScaleType shouldBe 1
        resolved.webtoonSidePadding shouldBe 0
    }

    @Test
    fun `per-manga reading mode wins over the profile`() {
        val profile = ReadingProfileSettings(readingMode = 4)
        val resolved = ReadingProfileSettingsResolver.resolve(global, profile, mangaReadingModeFlag = 1)
        resolved.readingMode shouldBe 1
        resolved.cropBorders shouldBe false
    }

    @Test
    fun `manga flag zero means no per-manga override`() {
        val profile = ReadingProfileSettings(readingMode = 4)
        val resolved = ReadingProfileSettingsResolver.resolve(global, profile, mangaReadingModeFlag = 0)
        resolved.readingMode shouldBe 4
    }

    @Test
    fun `no profile resolves to global`() {
        ReadingProfileSettingsResolver.resolve(global, null, mangaReadingModeFlag = 0) shouldBe global
    }

    @Test
    fun `per-manga reading mode wins with no profile`() {
        val resolved = ReadingProfileSettingsResolver.resolve(global, null, mangaReadingModeFlag = 3)
        resolved.readingMode shouldBe 3
        resolved.imageScaleType shouldBe 1
    }
}
