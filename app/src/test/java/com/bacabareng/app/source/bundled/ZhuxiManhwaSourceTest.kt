package com.bacabareng.app.source.bundled

import com.bacabareng.app.source.model.SManga
import io.kotest.matchers.shouldBe
import org.jsoup.Jsoup
import org.junit.jupiter.api.Test

/**
 * Fixtures are minimal trims of real HTML/JSON fetched with curl from
 * https://zhuximanhwa.blogspot.com on 2026-12-06. No live fetch in tests.
 */
class ZhuxiManhwaSourceTest {

    private val source = ZhuxiManhwaSource()

    // From https://zhuximanhwa.blogspot.com/ (2026-12-06).
    private val popularHtml = """
        <section class='post' role='article'><div class='post-content'>
        <div class='item-thumbnail relative overlay'><a class='block ov-img b-img' href='https://zhuximanhwa.blogspot.com/2026/08/cry-or-better-yet-beg.html?m=1'>
        <img alt='Gambar' src='https://blogger.googleusercontent.com/img/b/R29vZ2xl/AVvXsEhe8f7C8vCVbABJGINnG_QWJpN3cSoYjQrHEQrqg2XFK-yiH-j2YOI6zxCHoCnHaL2M0yF5a2Xcd0gu7Supl0IJn7wzSvLahnIfQ6-Ws9hfQh2AIeRndJToTKJA9NdYL1PK9QuCStt3BP726Z1YEBhQ0MpHz7GrExfFAHQMRhLbK_nHrETO8TIFTYrzhKeG/s200/Cry%20or%20Better%20Yet%20Beg.webp'/></a></div>
        <div class='ov-title'><h3 class='post-title'><a href='https://zhuximanhwa.blogspot.com/2026/08/cry-or-better-yet-beg.html?m=1'>Cry, or Better Yet, Beg</a></h3></div>
        </div></section>
        <section class='post' role='article'><div class='post-content'>
        <div class='item-thumbnail relative overlay'><a class='block ov-img b-img' href='https://zhuximanhwa.blogspot.com/2026/08/accidental-love.html?m=1'>
        <img alt='Gambar' src='https://blogger.googleusercontent.com/img/b/R29vZ2xl/AVvXsEihyphenhypheneBcidCni_s60HlCzbY5xcpmBOW4wmqqn5AS0JY_zom-FrQPIs8UYiS39mXrTpYbLxcd0pJ6T8BA_JOu0y8jBrsK83B_N0rvK_JUCi49xEXbS4aG230G2v5xdk_uIRcwEuX2lKecyPAwXbuLlyfNwSm8p-FeV7xF6G7xZt91rDhCMd1ZBKwXR8kVOu0/s200/Accidental%20Love.webp'/></a></div>
        <div class='ov-title'><h3 class='post-title'><a href='https://zhuximanhwa.blogspot.com/2026/08/accidental-love.html?m=1'>Accidental Love</a></h3></div>
        </div></section>
    """.trimIndent()

    // From https://zhuximanhwa.blogspot.com/feeds/posts/default?orderby=published&max-results=20&alt=json
    // (2026-12-06), trimmed to two entries; content trimmed to the synopsis paragraph.
    private val latestFeedJson = """
        {"feed": {"openSearch${'$'}totalResults": {"${'$'}t": "1040"}, "entry": [
          {"title": {"${'$'}t": "Accidental Love"},
           "published": {"${'$'}t": "2026-11-30T05:06:00.005-08:00"},
           "category": [{"term": "Accidental Love"}, {"term": "Comedy"}, {"term": "Ongoing"}],
           "link": [{"rel": "alternate", "href": "https://zhuximanhwa.blogspot.com/2026/08/accidental-love.html"}],
           "media${'$'}thumbnail": {"url": "https://blogger.googleusercontent.com/img/b/R29vZ2xl/AVvXsEihyphenhypheneBcidCni/s72-c/Accidental%20Love.webp"},
           "content": {"${'$'}t": "<p id=\"synopsis\">Kosong.</p>"}},
          {"title": {"${'$'}t": "Chapter 95"},
           "published": {"${'$'}t": "2026-11-30T05:06:00.005-08:00"},
           "category": [{"term": "Chapter"}, {"term": "Accidental Love"}],
           "link": [{"rel": "alternate", "href": "https://zhuximanhwa.blogspot.com/2026/11/chapter-95.html"}],
           "media${'$'}thumbnail": {"url": "https://blogger.googleusercontent.com/img/b/R29vZ2xl/AVvXsEjj/s72-c/x.webp"},
           "content": {"${'$'}t": ""}}
        ]}}
    """.trimIndent()

    // From https://zhuximanhwa.blogspot.com/2026/08/cry-or-better-yet-beg.html (2026-12-06).
    private val detailHtml = """
        <h1>Cry, or Better Yet, Beg</h1>
        <figure class='grid min gg-10 mb-15'><a class='md-auto' href='https://zhuximanhwa.blogspot.com/2026/08/cry-or-better-yet-beg.html?m=1'>
        <img alt='Cry, or Better Yet, Beg' class='full r2 md-w120' src='https://blogger.googleusercontent.com/img/b/R29vZ2xl/AVvXsEhe8f7C8vCVbABJGINnG_QWJpN3cSoYjQrHEQrqg2XFK-yiH-j2YOI6zxCHoCnHaL2M0yF5a2Xcd0gu7Supl0IJn7wzSvLahnIfQ6-Ws9hfQh2AIeRndJToTKJA9NdYL1PK9QuCStt3BP726Z1YEBhQ0MpHz7GrExfFAHQMRhLbK_nHrETO8TIFTYrzhKeG/w600/Cry%20or%20Better%20Yet%20Beg.webp'/></a></figure>
        <a class='label mr-7 mb-6 fs-13 r4 i-block' href='https://zhuximanhwa.blogspot.com/search/label/Ongoing?m=1' rel='tag'> Ongoing </a>
        <a class='label mr-7 mb-6 fs-13 r4 i-block' href='https://zhuximanhwa.blogspot.com/search/label/Manhwa?m=1' rel='tag'> Manhwa </a>
        <a class='label mr-7 mb-6 fs-13 r4 i-block' href='https://zhuximanhwa.blogspot.com/search/label/Drama?m=1' rel='tag'> Drama </a>
        <a class='label mr-7 mb-6 fs-13 r4 i-block' href='https://zhuximanhwa.blogspot.com/search/label/Fantasy?m=1' rel='tag'> Fantasy </a>
        <a class='label mr-7 mb-6 fs-13 r4 i-block' href='https://zhuximanhwa.blogspot.com/search/label/Romance?m=1' rel='tag'> Romance </a>
        <a class='label mr-7 mb-6 fs-13 r4 i-block' href='https://zhuximanhwa.blogspot.com/search/label/Action?m=1' rel='tag'> Action </a>
        <a class='label mr-7 mb-6 fs-13 r4 i-block' href='https://zhuximanhwa.blogspot.com/search/label/Cry%20or%20Better%20Yet%20Beg?m=1' rel='tag'> Cry or Better Yet, Beg </a>
        <script src='/feeds/posts/default/-/Cry%20or%20Better%20Yet%20Beg?orderby=published&amp;alt=json-in-script&amp;callback=chapterlist&amp;max-results=999'></script>
    """.trimIndent()

    // From https://zhuximanhwa.blogspot.com/feeds/posts/default/-/Cry%20or%20Better%20Yet%20Beg?orderby=published&max-results=999&alt=json
    // (2026-12-06), trimmed to the series post plus two chapter posts.
    private val labelFeedJson = """
        {"feed": {"openSearch${'$'}totalResults": {"${'$'}t": "35"}, "entry": [
          {"title": {"${'$'}t": "Cry, or Better Yet, Beg"},
           "published": {"${'$'}t": "2026-11-20T08:53:00.005-08:00"},
           "category": [{"term": "Cry or Better Yet Beg"}, {"term": "Drama"}, {"term": "Ongoing"}],
           "link": [{"rel": "alternate", "href": "https://zhuximanhwa.blogspot.com/2026/08/cry-or-better-yet-beg.html"}],
           "media${'$'}thumbnail": {"url": "https://blogger.googleusercontent.com/img/b/R29vZ2xl/AVvXsEhe/s72-c/x.webp"},
           "content": {"${'$'}t": "<p id=\"synopsis\">Kosong.</p>"}},
          {"title": {"${'$'}t": "Chapter 93 ENG"},
           "published": {"${'$'}t": "2026-11-20T08:53:00.005-08:00"},
           "category": [{"term": "Chapter"}, {"term": "Cry or Better Yet Beg"}],
           "link": [{"rel": "alternate", "href": "https://zhuximanhwa.blogspot.com/2026/11/chapter-93-eng.html"}],
           "media${'$'}thumbnail": {"url": "https://blogger.googleusercontent.com/img/b/R29vZ2xl/AVvXsEhU/s72-c/x.webp"},
           "content": {"${'$'}t": ""}},
          {"title": {"${'$'}t": "Chapter 93 IND"},
           "published": {"${'$'}t": "2026-11-20T08:53:00.005-08:00"},
           "category": [{"term": "Chapter"}, {"term": "Cry or Better Yet Beg"}],
           "link": [{"rel": "alternate", "href": "https://zhuximanhwa.blogspot.com/2026/11/chapter-93.html"}],
           "media${'$'}thumbnail": {"url": "https://blogger.googleusercontent.com/img/b/R29vZ2xl/AVvXsEhG/s72-c/x.webp"},
           "content": {"${'$'}t": ""}}
        ]}}
    """.trimIndent()

    // From https://zhuximanhwa.blogspot.com/2026/11/chapter-93.html (2026-12-06):
    // the header logo img plus the first two page separators.
    private val chapterHtml = """
        <img alt='Zhuxi Manhwa' src='https://blogger.googleusercontent.com/img/b/R29vZ2xl/AVvXsEgeCwWHOGJRn3xewX_JsDqejLke-JpgFOUtz34gyoHqfE78O1AZWvonQg2jJEORWq_JkdBrg6h_JD651_IGV0rrwVdVUUVbDoYKc1LS_uFzpKF8Xl9dtp2tfG1ndvgfQ20tC0n2mKYJBKAO/s1541/Watermark+1.png'/>
        <div class="separator" style="clear: both;"><a href="https://blogger.googleusercontent.com/img/b/R29vZ2xl/AVvXsEhGXiLhaB7yQdzc7vxbilIaa60Vr28GhQCaHUd_RfNiqryBQ3J0xnUGb6TScKxlyyYJx2MioKuyxJu4cJHEoE21DMkgs-J4nuN98R1wICUgIy9jlYrNhptiSKPRrdk3CYH4qj-sv1KIqOq4qhcIoVwFCK5BjDtiSIgNMOkeoHA0WMW9lJhSDoa4nuna3j8/s1600/part001_1280x2000.webp"><img alt="" border="0" src="https://blogger.googleusercontent.com/img/b/R29vZ2xl/AVvXsEhGXiLhaB7yQdzc7vxbilIaa60Vr28GhQCaHUd_RfNiqryBQ3J0xnUGb6TScKxlyyYJx2MioKuyxJu4cJHEoE21DMkgs-J4nuN98R1wICUgIy9jlYrNhptiSKPRrdk3CYH4qj-sv1KIqOq4qhcIoVwFCK5BjDtiSIgNMOkeoHA0WMW9lJhSDoa4nuna3j8/s1600/part001_1280x2000.webp"/></a></div>
        <div class="separator" style="clear: both;"><a href="https://blogger.googleusercontent.com/img/b/R29vZ2xl/AVvXsEhxRoii-_E24AEe7asizycnnV-egbPo4cS9vWUeAUGQII6i4ZhqkchXJI2qX1t2ARQUyUgalXXgwK4LHi56HCJeTfmjBHjAD-OEDJxOloEsBKM-YBFroloonaReTA3UO_WB5v_tSEDliAyuPSR_h_ZKJAbz0ytCCJ7e9iNAg7k4BWmoFTQALXo5t0gnquI/s1600/part002_1280x2000.webp"><img alt="" border="0" src="https://blogger.googleusercontent.com/img/b/R29vZ2xl/AVvXsEhxRoii-_E24AEe7asizycnnV-egbPo4cS9vWUeAUGQII6i4ZhqkchXJI2qX1t2ARQUyUgalXXgwK4LHi56HCJeTfmjBHjAD-OEDJxOloEsBKM-YBFroloonaReTA3UO_WB5v_tSEDliAyuPSR_h_ZKJAbz0ytCCJ7e9iNAg7k4BWmoFTQALXo5t0gnquI/s1600/part002_1280x2000.webp"/></a></div>
    """.trimIndent()

    @Test
    fun `parses Popular Posts cards`() {
        val page = source.parsePopularPosts(Jsoup.parse(popularHtml))

        page.mangas.size shouldBe 2
        page.mangas[0].title shouldBe "Cry, or Better Yet, Beg"
        page.mangas[0].url shouldBe "/2026/08/cry-or-better-yet-beg.html"
        page.mangas[0].thumbnail_url shouldBe
            "https://blogger.googleusercontent.com/img/b/R29vZ2xl/AVvXsEhe8f7C8vCVbABJGINnG_QWJpN3cSoYjQrHEQrqg2XFK-yiH-j2YOI6zxCHoCnHaL2M0yF5a2Xcd0gu7Supl0IJn7wzSvLahnIfQ6-Ws9hfQh2AIeRndJToTKJA9NdYL1PK9QuCStt3BP726Z1YEBhQ0MpHz7GrExfFAHQMRhLbK_nHrETO8TIFTYrzhKeG/s200/Cry%20or%20Better%20Yet%20Beg.webp"
        page.mangas[1].title shouldBe "Accidental Love"
        page.mangas[1].url shouldBe "/2026/08/accidental-love.html"
        page.hasNextPage shouldBe false
    }

    @Test
    fun `parses latest feed JSON skipping chapter posts`() {
        val feed = BloggerFeed.parse(latestFeedJson)

        feed.totalResults shouldBe 1040
        feed.entries.size shouldBe 2
        val series = feed.entries.filterNot { BloggerFeed.isChapter(it) }
        series.size shouldBe 1
        val manga = BloggerFeed.mangaFromEntry(series[0], source.baseUrl)
        manga.title shouldBe "Accidental Love"
        manga.url shouldBe "/2026/08/accidental-love.html"
        // The 72px feed thumbnail is upgraded to the 400px variant.
        manga.thumbnail_url shouldBe
            "https://blogger.googleusercontent.com/img/b/R29vZ2xl/AVvXsEihyphenhypheneBcidCni/s400/Accidental%20Love.webp"
        BloggerFeed.isChapter(feed.entries[1]) shouldBe true
        BloggerFeed.chapterFromEntry(feed.entries[1], source.baseUrl).chapter_number shouldBe 95f
    }

    @Test
    fun `parses details and chapters from detail page and label feed`() {
        val document = Jsoup.parse(detailHtml)
        val feed = BloggerFeed.parse(labelFeedJson)

        BloggerFeed.chapterFeedLabel(document) shouldBe "Cry or Better Yet, Beg"

        val manga = source.parseDetails(
            document,
            SManga.create().apply {
                url = "/2026/08/cry-or-better-yet-beg.html"
                title = "Cry, or Better Yet, Beg"
            },
            feed,
        )
        manga.title shouldBe "Cry, or Better Yet, Beg"
        manga.genre shouldBe "Manhwa, Drama, Fantasy, Romance, Action"
        manga.status shouldBe SManga.ONGOING
        manga.thumbnail_url shouldBe
            "https://blogger.googleusercontent.com/img/b/R29vZ2xl/AVvXsEhe8f7C8vCVbABJGINnG_QWJpN3cSoYjQrHEQrqg2XFK-yiH-j2YOI6zxCHoCnHaL2M0yF5a2Xcd0gu7Supl0IJn7wzSvLahnIfQ6-Ws9hfQh2AIeRndJToTKJA9NdYL1PK9QuCStt3BP726Z1YEBhQ0MpHz7GrExfFAHQMRhLbK_nHrETO8TIFTYrzhKeG/w600/Cry%20or%20Better%20Yet%20Beg.webp"
        // The site's own synopsis is "Kosong." (empty), so there is no description.
        manga.description shouldBe null

        val chapters = source.parseChapters(document, manga, feed)
        chapters.size shouldBe 2
        chapters[0].name shouldBe "Chapter 93 ENG"
        chapters[0].url shouldBe "/2026/11/chapter-93-eng.html"
        chapters[0].chapter_number shouldBe 93f
        chapters[1].name shouldBe "Chapter 93 IND"
        chapters[1].url shouldBe "/2026/11/chapter-93.html"
    }

    @Test
    fun `parses reading pages from separators`() {
        val pages = source.parsePageList(Jsoup.parse(chapterHtml))

        pages.size shouldBe 2
        pages[0].imageUrl shouldBe
            "https://blogger.googleusercontent.com/img/b/R29vZ2xl/AVvXsEhGXiLhaB7yQdzc7vxbilIaa60Vr28GhQCaHUd_RfNiqryBQ3J0xnUGb6TScKxlyyYJx2MioKuyxJu4cJHEoE21DMkgs-J4nuN98R1wICUgIy9jlYrNhptiSKPRrdk3CYH4qj-sv1KIqOq4qhcIoVwFCK5BjDtiSIgNMOkeoHA0WMW9lJhSDoa4nuna3j8/s1600/part001_1280x2000.webp"
        pages[1].imageUrl?.endsWith("part002_1280x2000.webp") shouldBe true
    }
}
