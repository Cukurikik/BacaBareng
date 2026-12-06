package com.bacabareng.app.source.bundled

import com.bacabareng.app.source.model.SChapter
import com.bacabareng.app.source.model.SManga
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import org.jsoup.Jsoup
import org.junit.jupiter.api.Test

/**
 * Fixtures are minimal trims of real HTML fetched with curl from
 * https://anoboy.be on 2026-12-06. No live fetch in tests.
 */
class AnoboySourceTest {

    private val source = AnoboySource()

    // From https://anoboy.be/?abch_view=anime (2026-12-06).
    private val animeListHtml = """
        <ul class="abmenu-names">
          <li><a href="https://anoboy.be/anime/one-piece/">One Piece</a></li>
          <li><a href="https://anoboy.be/anime/zombie-sagashitemasu/">#Zombie Sagashitemasu</a></li>
        </ul>
        <nav class="abch-pagination"><span aria-current="page" class="page-numbers current">1</span>
        <a class="page-numbers" href="/?abch_view=anime&amp;list_page=2">2</a>
        <a class="next page-numbers" href="/?abch_view=anime&amp;list_page=2">Next »</a></nav>
    """.trimIndent()

    // From https://anoboy.be/ (2026-12-06).
    private val homeHtml = """
        <a class="abch-card abch-series" href="https://anoboy.be/anime/meitantei-conan-movie-29-highway-no-datenshi/" title="Meitantei Conan Movie 29: Highway no Datenshi">
        <span class="abch-art"><img src="https://anoboy.be/wp-content/uploads/2026/11/1795785375-5116-155583.jpg" />
        </span><h3>Meitantei Conan Movie 29: Highway no Datenshi</h3></a>
        <nav aria-label="Navigasi halaman" class="abch-pagination"><span>Page 1 of 545</span>
        <span aria-current="page" class="current">1</span>
        <a aria-label="Halaman selanjutnya" href="https://anoboy.be/page/2/">»</a></nav>
    """.trimIndent()

    // From https://anoboy.be/anime/one-piece/ (2026-12-06).
    private val detailHtml = """
        <section class="abep-information abseries-information"><header><h1>One Piece</h1><p>Selengkapnya :</p></header>
        <p><strong>One Piece</strong> · One Piece, OP, ONE PIECE</p>
        <table><tbody>
        <tr><th>Studio</th><td><a href="https://anoboy.be/studio/toei-animation/" rel="tag">Toei Animation</a></td></tr>
        <tr><th>Genre</th><td><a href="https://anoboy.be/genres/action/" rel="tag">Action</a>, <a href="https://anoboy.be/genres/adventure/" rel="tag">Adventure</a></td></tr>
        <tr><th>Durasi</th><td>24 min.</td></tr>
        <tr><th>Score</th><td>8.72</td></tr>
        <tr><th>Status</th><td>Ongoing</td></tr>
        </tbody></table></section>
        <div aria-label="Daftar episode" class="abseries-grid">
        <a class="abch-card abch-episode" href="https://anoboy.be/one-piece-episode-1180-subtitle-indonesia/" title="One Piece Episode 1180">
        <span class="abch-art"><img src="https://anoboy.be/wp-content/uploads/2024/03/1711820157-9513-138851.jpg" />
        <h3>One Piece Episode 1180</h3><span class="abch-time">UP Minggu, 23:48 Wib</span></span></a>
        <a class="abch-card abch-episode" href="https://anoboy.be/one-piece-episode-1179-subtitle-indonesia/" title="One Piece Episode 1179">
        <span class="abch-art"><img src="https://anoboy.be/wp-content/uploads/2024/03/1711820157-9513-138851.jpg" />
        <h3>One Piece Episode 1179</h3><span class="abch-time">UP Senin, 00:00 Wib</span></span></a>
        </div>
    """.trimIndent()

    // From https://anoboy.be/?s=one+piece (2026-12-06).
    private val searchHtml = """
        <div class="absearch-grid">
        <a class="abch-card abch-series" href="https://anoboy.be/anime/one-piece-heroines/" title="One Piece: Heroines">
        <span class="abch-art"><img src="https://anoboy.be/wp-content/uploads/2026/07/1783252610-1990-151415.jpg" />
        </span><h3>One Piece: Heroines</h3></a>
        </div>
    """.trimIndent()

    @Test
    fun `parses AnimeList page`() {
        val page = source.parseAnimeList(Jsoup.parse(animeListHtml))

        page.mangas.size shouldBe 2
        page.mangas[0].title shouldBe "One Piece"
        page.mangas[0].url shouldBe "/anime/one-piece/"
        page.mangas[1].title shouldBe "#Zombie Sagashitemasu"
        page.hasNextPage shouldBe true
    }

    @Test
    fun `parses homepage series cards`() {
        val page = source.parseSeriesCards(Jsoup.parse(homeHtml))

        page.mangas.size shouldBe 1
        page.mangas[0].title shouldBe "Meitantei Conan Movie 29: Highway no Datenshi"
        page.mangas[0].url shouldBe "/anime/meitantei-conan-movie-29-highway-no-datenshi/"
        page.mangas[0].thumbnail_url shouldBe
            "https://anoboy.be/wp-content/uploads/2026/11/1795785375-5116-155583.jpg"
        page.hasNextPage shouldBe true
    }

    @Test
    fun `parses series details and episode list`() {
        val document = Jsoup.parse(detailHtml)
        val manga = source.parseDetails(
            document,
            SManga.create().apply {
                url = "/anime/one-piece/"
                title = "One Piece"
            },
        )

        manga.title shouldBe "One Piece"
        manga.author shouldBe "Toei Animation"
        manga.genre shouldBe "Action, Adventure"
        manga.status shouldBe SManga.ONGOING
        manga.description shouldBe "One Piece · One Piece, OP, ONE PIECE"

        val episodes = source.parseEpisodes(document)
        episodes.size shouldBe 2
        episodes[0].name shouldBe "Episode 1180"
        episodes[0].url shouldBe "/one-piece-episode-1180-subtitle-indonesia/"
        episodes[0].chapter_number shouldBe 1180f
        episodes[1].name shouldBe "Episode 1179"
    }

    @Test
    fun `parses search results`() {
        val page = source.parseSearchResults(Jsoup.parse(searchHtml))

        page.mangas.size shouldBe 1
        page.mangas[0].title shouldBe "One Piece: Heroines"
        page.mangas[0].url shouldBe "/anime/one-piece-heroines/"
        page.hasNextPage shouldBe false
    }

    @Test
    fun `page list is always empty because video cannot play`() = runTest {
        val chapter = SChapter.create().apply {
            url = "/one-piece-episode-1180-subtitle-indonesia/"
            name = "Episode 1180"
        }

        source.getPageList(chapter) shouldBe emptyList()
    }
}
