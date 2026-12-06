package com.bacabareng.app.source.bundled

import com.bacabareng.app.source.model.SChapter
import com.bacabareng.app.source.model.SManga
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import org.jsoup.Jsoup
import org.junit.jupiter.api.Test

/**
 * Fixtures are minimal trims of real HTML fetched with curl from
 * https://jucelebrity.com on 2026-12-06. No live fetch in tests.
 * Note the site links at its mirror host (lk21layarkacafilm.vip); the
 * source stores path-only URLs.
 */
class JucelebritySourceTest {

    private val source = JucelebritySource()

    // From https://jucelebrity.com/ (2026-12-06).
    private val homeHtml = """
        <div class="gmr-item-modulepost">
        <a href="https://lk21layarkacafilm.vip/tv/agent-kim-reactivated-2026/" title="Permalink to: Agent Kim Reactivated (2026)"><img class="attachment-medium size-medium wp-post-image" src="https://lk21layarkacafilm.vip/wp-content/uploads/2026/10/Agent-Kim-Reactivated-2026-152x228-1.jpg" /></a>
        <header class="entry-header text-center"><h2 class="entry-title"><a href="https://lk21layarkacafilm.vip/tv/agent-kim-reactivated-2026/">Agent Kim Reactivated (2026)</a></h2></header>
        </div>
        <article class="item-infinite col-md-20 item has-post-thumbnail">
        <div class="content-thumbnail text-center"><a href="https://lk21layarkacafilm.vip/comedy/seriously-single-too-2026/"><img class="attachment-medium size-medium wp-post-image" src="https://lk21layarkacafilm.vip/wp-content/uploads/2026/10/Seriously-Single-Too-2026-152x228-1.jpg" /></a></div>
        <header class="entry-header text-center"><h2 class="entry-title"><a href="https://lk21layarkacafilm.vip/comedy/seriously-single-too-2026/">Seriously Single Too (2026)</a></h2></header>
        </article>
        <a class="next page-numbers" href="https://lk21layarkacafilm.vip/page/2/">Next</a>
    """.trimIndent()

    // From https://jucelebrity.com/?s=champion (2026-12-06).
    private val searchHtml = """
        <article class="item-infinite col-md-20 item has-post-thumbnail">
        <div class="content-thumbnail text-center"><a href="https://lk21layarkacafilm.vip/drama/champion-2018/"><img class="attachment-medium size-medium wp-post-image" src="https://lk21layarkacafilm.vip/wp-content/uploads/2024/01/Champion-2018-152x228.jpg" /></a></div>
        <header class="entry-header text-center"><h2 class="entry-title"><a href="https://lk21layarkacafilm.vip/drama/champion-2018/">Champion (2018)</a></h2></header>
        </article>
        <article class="item-infinite col-md-20 item has-post-thumbnail">
        <header class="entry-header text-center"><h2 class="entry-title"><a href="https://lk21layarkacafilm.vip/eps/fightland-season-1-episode-1/">Fightland Season 1 Episode 1</a></h2></header>
        </article>
    """.trimIndent()

    // From https://jucelebrity.com/tv/agent-kim-reactivated-2026/ (2026-12-06).
    private val tvDetailHtml = """
        <article class="hentry single-thumb has-post-thumbnail">
        <h1>Agent Kim Reactivated (2026)</h1>
        <div class="entry-content">Agent Kim Reactivated (2026) mengikuti Kim, seorang mantan agen rahasia yang telah meninggalkan dunia operasi berbahaya.By:CREATORPosted on:October 20, 2026October 21, 2026Views:0Genre: Action &amp; Adventure, Crime, Drama, TrendingQuality: HDYear: 2026Country:KoreaRelease:26 Jun 2026Last Air Date:25 Jul 2026Number Of Episode:10Network:SBS</div>
        <div class="gmr-listseries">
        <a href="https://lk21layarkacafilm.vip/eps/agent-kim-reactivated-season-1-episode-1/">S1 Eps1</a>
        <a href="https://lk21layarkacafilm.vip/eps/agent-kim-reactivated-season-1-episode-2/">S1 Eps2</a>
        </div>
        </article>
    """.trimIndent()

    // From https://jucelebrity.com/drama/champion-2018/ (2026-12-06).
    private val filmDetailHtml = """
        <article class="hentry single-thumb has-post-thumbnail">
        <h1>Champion (2018)</h1>
        <div class="entry-content">Nonton Film Champion (2018)Seorang mantan juara panco yang dibesarkan di AS kembali ke Korea Selatan.By:SARANGFILM21Posted on:January 12, 2024January 12, 2024Views:2316Tagline:There’s nothing he can’t knock down.Genre: DramaQuality: HDYear: 2018</div>
        </article>
    """.trimIndent()

    @Test
    fun `parses homepage trending rail`() {
        val page = source.parseCardList(Jsoup.parse(homeHtml), ".gmr-item-modulepost")

        page.mangas.size shouldBe 1
        page.mangas[0].title shouldBe "Agent Kim Reactivated (2026)"
        page.mangas[0].url shouldBe "/tv/agent-kim-reactivated-2026/"
        page.mangas[0].thumbnail_url shouldBe
            "https://lk21layarkacafilm.vip/wp-content/uploads/2026/10/Agent-Kim-Reactivated-2026-152x228-1.jpg"
        page.hasNextPage shouldBe true
    }

    @Test
    fun `parses latest list and skips episode posts in search`() {
        val latest = source.parseCardList(Jsoup.parse(homeHtml), "article.item-infinite")

        latest.mangas.size shouldBe 1
        latest.mangas[0].title shouldBe "Seriously Single Too (2026)"
        latest.mangas[0].url shouldBe "/comedy/seriously-single-too-2026/"

        val search = source.parseCardList(Jsoup.parse(searchHtml), "article.item-infinite")
        search.mangas.size shouldBe 1
        search.mangas[0].title shouldBe "Champion (2018)"
        search.mangas[0].url shouldBe "/drama/champion-2018/"
        search.hasNextPage shouldBe false
    }

    @Test
    fun `parses TV series details and episode list`() {
        val document = Jsoup.parse(tvDetailHtml)
        val manga = source.parseDetails(
            document,
            SManga.create().apply {
                url = "/tv/agent-kim-reactivated-2026/"
                title = "Agent Kim Reactivated (2026)"
            },
        )

        manga.title shouldBe "Agent Kim Reactivated (2026)"
        manga.genre shouldBe "Action & Adventure, Crime, Drama, Trending"
        manga.description shouldBe
            "mengikuti Kim, seorang mantan agen rahasia yang telah meninggalkan dunia operasi berbahaya."

        val episodes = source.parseEpisodes(document, manga)
        episodes.size shouldBe 2
        episodes[0].name shouldBe "Episode 1"
        episodes[0].url shouldBe "/eps/agent-kim-reactivated-season-1-episode-1/"
        episodes[0].chapter_number shouldBe 1f
        episodes[1].name shouldBe "Episode 2"
    }

    @Test
    fun `film without episode list gets a single episode entry`() {
        val document = Jsoup.parse(filmDetailHtml)
        val manga = source.parseDetails(
            document,
            SManga.create().apply {
                url = "/drama/champion-2018/"
                title = "Champion (2018)"
            },
        )

        manga.genre shouldBe "Drama"
        manga.description shouldBe
            "Seorang mantan juara panco yang dibesarkan di AS kembali ke Korea Selatan."

        val episodes = source.parseEpisodes(document, manga)
        episodes.size shouldBe 1
        episodes[0].name shouldBe "Episode 1"
        episodes[0].url shouldBe "/drama/champion-2018/"
    }

    @Test
    fun `page list is always empty because video cannot play`() = runTest {
        val chapter = SChapter.create().apply {
            url = "/eps/agent-kim-reactivated-season-1-episode-1/"
            name = "Episode 1"
        }

        source.getPageList(chapter) shouldBe emptyList()
    }
}
