package com.bacabareng.app.source.bundled

import com.bacabareng.app.source.model.SManga
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldStartWith
import org.jsoup.Jsoup
import org.junit.jupiter.api.Test

/**
 * Fixtures are minimal trims of real HTML/JSON fetched with curl from
 * https://lsscanlation.blogspot.com on 2026-12-06. No live fetch in tests.
 */
class LsScanlationSourceTest {

    private val source = LsScanlationSource()

    // From https://lsscanlation.blogspot.com/ (2026-12-06).
    private val popularHtml = """
        <section class='post' role='article'><div class='post-content'>
        <div class='item-thumbnail relative overlay'><a class='block ov-img b-img' href='https://lsscanlation.blogspot.com/2021/11/halloween-engage-daiya-no-ace-dj.html'>
        <img alt='Gambar' src='https://blogger.googleusercontent.com/img/a/AVvXsEjEoxA4BxGuaptOFr0T-iG683UlrcAvby7th4Ln5nBgwEg_c_rdhlXu_pfhs5hCwXCy5-w4TBnTlLQA4G2BIbNuvWzxA4bGQ_bWahsKc9NvGieLl2H9tpaC4lXLmQxlwn3jDnHacR7Bt26Cort3S2MO1otdiumc-PsHJjUNfGhAO8024CyL45666bR5Ng=s320'/></a></div>
        <div class='ov-title'><h3 class='post-title'><a href='https://lsscanlation.blogspot.com/2021/11/halloween-engage-daiya-no-ace-dj.html'>HALLOWEEN ENGAGE - Daiya no Ace dj</a></h3></div>
        </div></section>
        <section class='post' role='article'><div class='post-content'>
        <div class='item-thumbnail relative overlay'><a class='block ov-img b-img' href='https://lsscanlation.blogspot.com/2021/09/doseiai-no-pati-de-mottomo-miryoku.html'>
        <img alt='Gambar' src='https://blogger.googleusercontent.com/img/b/R29vZ2xl/AVvXsEjO2QSSxHg1fk-P8Lhilzt1obBzFaNELa8sFOXyL1HlfubAB1xw7I102VPNfuY30q-kXnbxR01pTZDxsMHUUV9ChB2ERTRQt3SaAmY0DFxnFifJYAy6yLpCPRtSGP9bN3z46CZ14Ho_Aic/s450/doseiai+chap+1+38+page_201224_0.jpg'/></a></div>
        <div class='ov-title'><h3 class='post-title'><a href='https://lsscanlation.blogspot.com/2021/09/doseiai-no-pati-de-mottomo-miryoku.html'>Doseiai no Pati de Mottomo Miryoku Tekina Ochinchin</a></h3></div>
        </div></section>
    """.trimIndent()

    // From https://lsscanlation.blogspot.com/feeds/posts/default/-/19%20days?orderby=published&max-results=500&alt=json
    // (2026-12-06), trimmed to the series post plus the newest chapter post.
    private val labelFeedJson = """
        {"feed": {"openSearch${'$'}totalResults": {"${'$'}t": "114"}, "entry": [
          {"title": {"${'$'}t": "19 Days"},
           "published": {"${'$'}t": "2023-06-16T08:00:00.000-07:00"},
           "category": [{"term": "19 days"}, {"term": "china"}, {"term": "Comedy"}, {"term": "Completed"}],
           "link": [{"rel": "alternate", "href": "https://lsscanlation.blogspot.com/2021/09/19-days.html"}],
           "media${'$'}thumbnail": {"url": "https://blogger.googleusercontent.com/img/b/R29vZ2xl/AVvXsEj22dcY1BoIfMJxkukJB_As5gAfMx_VflT1VyAJsDYfj8BHyT19wUSgejZXk-uS2Ddrc5kwRNewsNE86qlkbGT-HV79PjKEfZRfuO5OJQg1Q8s7fnMKHPjSQ_e6E23xTZUIxbNFlCeL5Eo/s72-c/0-cover+ori.jpg"},
           "content": {"${'$'}t": ""}},
          {"title": {"${'$'}t": "Chapter 400"},
           "published": {"${'$'}t": "2023-06-16T08:00:00.000-07:00"},
           "category": [{"term": "19 days"}, {"term": "Chapter"}],
           "link": [{"rel": "alternate", "href": "https://lsscanlation.blogspot.com/2023/06/chapter-400.html"}],
           "media${'$'}thumbnail": {"url": "https://blogger.googleusercontent.com/img/b/R29vZ2xl/AVvXsEgUwcoTJwgaYuJ_QsOBFKe/s72-c/x.png"},
           "content": {"${'$'}t": ""}}
        ]}}
    """.trimIndent()

    // From https://lsscanlation.blogspot.com/2021/11/halloween-engage-daiya-no-ace-dj.html (2026-12-06).
    private val detailHtml = """
        <h1>HALLOWEEN ENGAGE - Daiya no Ace dj</h1>
        <figure class='grid min gg-10 mb-15'><a class='md-auto' href='https://lsscanlation.blogspot.com/2021/11/halloween-engage-daiya-no-ace-dj.html'>
        <img alt='HALLOWEEN ENGAGE - Daiya no Ace dj' class='full r2 md-w120' src='https://blogger.googleusercontent.com/img/a/AVvXsEjEoxA4BxGuaptOFr0T-iG683UlrcAvby7th4Ln5nBgwEg_c_rdhlXu_pfhs5hCwXCy5-w4TBnTlLQA4G2BIbNuvWzxA4bGQ_bWahsKc9NvGieLl2H9tpaC4lXLmQxlwn3jDnHacR7Bt26Cort3S2MO1otdiumc-PsHJjUNfGhAO8024CyL45666bR5Ng=w600'/></a></figure>
        <a href='https://lsscanlation.blogspot.com/search/label/Completed' rel='tag'> Completed </a>
        <a href='https://lsscanlation.blogspot.com/search/label/Doujinshi' rel='tag'> Doujinshi </a>
        <a href='https://lsscanlation.blogspot.com/search/label/H' rel='tag'> H </a>
        <a href='https://lsscanlation.blogspot.com/search/label/HALLOWEEN%20ENGAGE' rel='tag'> HALLOWEEN ENGAGE </a>
        <a href='https://lsscanlation.blogspot.com/search/label/Manga' rel='tag'> Manga </a>
        <a href='https://lsscanlation.blogspot.com/search/label/Mature' rel='tag'> Mature </a>
        <a href='https://lsscanlation.blogspot.com/search/label/One%20Shot' rel='tag'> One Shot </a>
        <a href='https://lsscanlation.blogspot.com/search/label/Score%207.5' rel='tag'> Score 7.5 </a>
        <a href='https://lsscanlation.blogspot.com/search/label/Smut' rel='tag'> Smut </a>
        <a href='https://lsscanlation.blogspot.com/search/label/Yaoi' rel='tag'> Yaoi </a>
        <script src='/feeds/posts/default/-/HALLOWEEN ENGAGE?orderby=published&max-results=500&alt=json-in-script&callback=autolist'></script>
    """.trimIndent()

    // From https://lsscanlation.blogspot.com/feeds/posts/default/-/HALLOWEEN%20ENGAGE?orderby=published&max-results=500&alt=json
    // (2026-12-06): the one-shot has a single entry — itself. Content trimmed to the synopsis.
    private val oneShotFeedJson = """
        {"feed": {"openSearch${'$'}totalResults": {"${'$'}t": "1"}, "entry": [
          {"title": {"${'$'}t": "HALLOWEEN ENGAGE - Daiya no Ace dj"},
           "published": {"${'$'}t": "2021-11-02T08:56:00.005-07:00"},
           "category": [{"term": "Completed"}, {"term": "Doujinshi"}, {"term": "HALLOWEEN ENGAGE"}, {"term": "Yaoi"}],
           "link": [{"rel": "alternate", "href": "https://lsscanlation.blogspot.com/2021/11/halloween-engage-daiya-no-ace-dj.html"}],
           "media${'$'}thumbnail": {"url": "https://blogger.googleusercontent.com/img/a/AVvXsEjEoxA4BxGuaptOFr0T-iG683UlrcAvby7th4Ln5nBgwEg_c_rdhlXu_pfhs5hCwXCy5-w4TBnTlLQA4G2BIbNuvWzxA4bGQ_bWahsKc9NvGieLl2H9tpaC4lXLmQxlwn3jDnHacR7Bt26Cort3S2MO1otdiumc-PsHJjUNfGhAO8024CyL45666bR5Ng/s72-c/x.png"},
           "content": {"${'$'}t": "<h3>Sinopsis</h3> <p> Sawamura adalah seorang pelajar di sebuah sekolah. Saat perayaan Halloween, dia terpilih menjadi incubus. Tanpa teman-temannya sadari, sebenarnya dia adalah incubus asli. Saat itu Sawamura merasa lapar. Lalu dia menjebak Miyuki, senpainya yang berperan sebagai pastur, di dalam ruangan bersamanya. Dan ternyata, Miyuki senpai sendiripun bukan manusia. </p> <div id=\"listItem\"> <div class=\"list-judul\"> <h3>HALLOWEEN ENGAGE</h3> </div> </div>"}}
        ]}}
    """.trimIndent()

    // From https://lsscanlation.blogspot.com/2023/06/chapter-400.html (2026-12-06):
    // the first three page separators.
    private val chapterHtml = """
        <div class="separator" style="clear: both;"><a href="https://blogger.googleusercontent.com/img/b/R29vZ2xl/AVvXsEgUwcoTJwgaYuJ_QsOBFKe6nmr66rVEcykDM0-wAwR8D9dTaHPoMABxgjIeEMY-U7RhrLkXs-KKILORHU8yvV7XZ7l1E9ppORQJsNLYEvUU7KU7bA8M9WFnnJQck8RNgQP4b_d2X5hfoXZa2sV53z2dkvqG4Y0aiCbAzK9--cSXv3fIV28eCY-4HA6tKA/s1600/0%20-%20cover%2019Days.png"><img src="https://blogger.googleusercontent.com/img/b/R29vZ2xl/AVvXsEgUwcoTJwgaYuJ_QsOBFKe6nmr66rVEcykDM0-wAwR8D9dTaHPoMABxgjIeEMY-U7RhrLkXs-KKILORHU8yvV7XZ7l1E9ppORQJsNLYEvUU7KU7bA8M9WFnnJQck8RNgQP4b_d2X5hfoXZa2sV53z2dkvqG4Y0aiCbAzK9--cSXv3fIV28eCY-4HA6tKA/s1600/0%20-%20cover%2019Days.png"/></a></div>
        <div class="separator" style="clear: both;"><a href="https://blogger.googleusercontent.com/img/b/R29vZ2xl/AVvXsEjzVfPMUQOs2fQmQX4Co7cTnMxzxVtvLKvTfGPYSakEaL2ml856SEzNl0LAjhK2ZtrHPgkcUz-nt5pMhavxAjEobCC5FKQFhaaEAKN90J_acY4ZzlgUY7U3JdohwowiFEjqx_0mJ3cKjqc-oRZ3-r1JIkgxYNPfR9T303BOglahM7-D_n54JYdJ5ZrLQA/s1600/0%20-%20warning%2019Days.png"><img src="https://blogger.googleusercontent.com/img/b/R29vZ2xl/AVvXsEjzVfPMUQOs2fQmQX4Co7cTnMxzxVtvLKvTfGPYSakEaL2ml856SEzNl0LAjhK2ZtrHPgkcUz-nt5pMhavxAjEobCC5FKQFhaaEAKN90J_acY4ZzlgUY7U3JdohwowiFEjqx_0mJ3cKjqc-oRZ3-r1JIkgxYNPfR9T303BOglahM7-D_n54JYdJ5ZrLQA/s1600/0%20-%20warning%2019Days.png"/></a></div>
        <div class="separator" style="clear: both;"><a href="https://blogger.googleusercontent.com/img/b/R29vZ2xl/AVvXsEh-YcNBXSWf3JPqbnkT6whMah_1N7gp-eDR0a4EqSigLNSxTbhaK2g2xUjovXSVMQNGHQ_HAKWGLvrfH6LJLo8IIINDHE5NbzBgI-fHiaYu0iqc9hFCVOJDGW95I82UrWFJN6AdxdMwjsZRgNCoTtrIiC1gCYGQ_Q_Qe7ORW-_mtU35z_vr-Z8zCs3aVA/s1600/1.png"><img src="https://blogger.googleusercontent.com/img/b/R29vZ2xl/AVvXsEh-YcNBXSWf3JPqbnkT6whMah_1N7gp-eDR0a4EqSigLNSxTbhaK2g2xUjovXSVMQNGHQ_HAKWGLvrfH6LJLo8IIINDHE5NbzBgI-fHiaYu0iqc9hFCVOJDGW95I82UrWFJN6AdxdMwjsZRgNCoTtrIiC1gCYGQ_Q_Qe7ORW-_mtU35z_vr-Z8zCs3aVA/s1600/1.png"/></a></div>
    """.trimIndent()

    @Test
    fun `parses Popular Posts cards`() {
        val page = source.parsePopularPosts(Jsoup.parse(popularHtml))

        page.mangas.size shouldBe 2
        page.mangas[0].title shouldBe "HALLOWEEN ENGAGE - Daiya no Ace dj"
        page.mangas[0].url shouldBe "/2021/11/halloween-engage-daiya-no-ace-dj.html"
        page.mangas[1].title shouldBe "Doseiai no Pati de Mottomo Miryoku Tekina Ochinchin"
        page.mangas[1].url shouldBe "/2021/09/doseiai-no-pati-de-mottomo-miryoku.html"
        page.hasNextPage shouldBe false
    }

    @Test
    fun `parses label feed JSON skipping chapter posts`() {
        val feed = BloggerFeed.parse(labelFeedJson)

        feed.totalResults shouldBe 114
        feed.entries.size shouldBe 2
        val series = feed.entries.filterNot { BloggerFeed.isChapter(it) }
        series.size shouldBe 1
        BloggerFeed.mangaFromEntry(series[0], source.baseUrl).title shouldBe "19 Days"
        val chapter = BloggerFeed.chapterFromEntry(feed.entries[1], source.baseUrl)
        chapter.name shouldBe "Chapter 400"
        chapter.url shouldBe "/2023/06/chapter-400.html"
        chapter.chapter_number shouldBe 400f
        // Newest entry in the feed is dated 2023-06-16: the site looks stale since June 2023.
        (chapter.date_upload > 0L) shouldBe true
    }

    @Test
    fun `parses details and one-shot chapter from detail page and label feed`() {
        val document = Jsoup.parse(detailHtml)
        val feed = BloggerFeed.parse(oneShotFeedJson)

        BloggerFeed.chapterFeedLabel(document) shouldBe "HALLOWEEN ENGAGE"

        val manga = source.parseDetails(
            document,
            SManga.create().apply {
                url = "/2021/11/halloween-engage-daiya-no-ace-dj.html"
                title = "HALLOWEEN ENGAGE - Daiya no Ace dj"
            },
            feed,
        )
        manga.title shouldBe "HALLOWEEN ENGAGE - Daiya no Ace dj"
        manga.genre shouldBe "Doujinshi, H, HALLOWEEN ENGAGE, Manga, Mature, One Shot, Smut, Yaoi"
        manga.status shouldBe SManga.COMPLETED
        manga.description shouldStartWith "Sinopsis Sawamura adalah seorang pelajar"

        // The one-shot has no chapter posts, so the post itself is the chapter.
        val chapters = source.parseChapters(document, manga, feed)
        chapters.size shouldBe 1
        chapters[0].name shouldBe "HALLOWEEN ENGAGE - Daiya no Ace dj"
        chapters[0].url shouldBe "/2021/11/halloween-engage-daiya-no-ace-dj.html"
    }

    @Test
    fun `parses reading pages from separators`() {
        val pages = source.parsePageList(Jsoup.parse(chapterHtml))

        pages.size shouldBe 3
        pages[0].imageUrl?.endsWith("0%20-%20cover%2019Days.png") shouldBe true
        pages[2].imageUrl?.endsWith("/1.png") shouldBe true
    }
}
