package com.bacabareng.app.source.bundled

import com.bacabareng.app.source.model.SManga
import io.kotest.matchers.shouldBe
import org.jsoup.Jsoup
import org.junit.jupiter.api.Test

/**
 * Fixture: cuplikan nyata payload RSC dari https://01.komiku.asia
 * (halaman /browse, /manga/swordmasters-youngest-son, dan
 * /read/id/swordmasters-youngest-son/ch1-122605), diambil 2026-12-06,
 * dipangkas seminimal mungkin. Tidak ada live fetch.
 */
class KomikuSourceTest {

    private val source = KomikuSource()

    private val listHtml = """
        <html><head><title>Daftar Komik — Komiku</title></head><body>
        <div class="container browse"><div class="browse-grid"></div></div>
        <script>self.__next_f.push([1,"7:[\"$\",\"\${'$'}L22\",null,{\"state\":{\"mutations\":[],\"queries\":[{\"dehydratedAt\":1796513864841,\"state\":{\"data\":{\"items\":[{\"hidden\":false,\"id\":460258,\"slug\":\"cataclysm-hunter-i-have-an-exp-system\",\"title\":\"Cataclysm Hunter: I Have an EXP System\",\"alt\":\"\",\"type\":\"Manhua\",\"genres\":[\"Action\"],\"status\":\"Ongoing\",\"author\":\"\",\"artist\":\"\",\"rating\":7.5,\"chapterCount\":31,\"latestChapter\":31,\"latestChapterAt\":1796400000000,\"views\":100,\"updatedHoursAgo\":6,\"addedHoursAgo\":100,\"hue\":[295,18],\"coverUrl\":\"https://content.komiku.me/wp-content/uploads/2026/05/2026-05-21-04-12-09-1779379929513.jpeg\",\"popularityRank\":5},{\"hidden\":false,\"id\":122554,\"slug\":\"swordmasters-youngest-son\",\"title\":\"Swordmaster’s Youngest Son\",\"alt\":\"검술명가 막내아들\",\"type\":\"Manhwa\",\"genres\":[\"Action\",\"Adventure\",\"Fantasy\",\"Martial Arts\"],\"status\":\"Ongoing\",\"author\":\"Emperor Penguin\",\"artist\":\"Emperor Penguin\",\"rating\":7.7,\"chapterCount\":224,\"latestChapter\":224,\"latestChapterAt\":1796490636000,\"views\":34379847,\"updatedHoursAgo\":6,\"addedHoursAgo\":40140,\"hue\":[247,306],\"coverUrl\":\"https://content.komiku.me/wp-content/uploads/2025/12/Swordmasters-Youngest-Son.jpeg\",\"popularityRank\":10}],\"total\":6673}}]}}]"])</script>
        </body></html>
    """.trimIndent()

    private val detailHtml = """
        <html><head><title>Komik Swordmaster’s Youngest Son - Komiku</title></head><body>
        <script>self.__next_f.push([1,"23:[\"$\",\"\${'$'}L22\",null,{\"comic\":{\"hidden\":false,\"id\":122554,\"slug\":\"swordmasters-youngest-son\",\"title\":\"Swordmaster’s Youngest Son\",\"alt\":\"검술명가 막내아들\",\"type\":\"Manhwa\",\"genres\":[\"Action\",\"Adventure\",\"Fantasy\",\"Martial Arts\"],\"status\":\"Ongoing\",\"author\":\"Emperor Penguin\",\"artist\":\"Emperor Penguin\",\"synopsis\":\"Jin Runcandel adalah putra bungsu dari swordmaster klan terhebat di kontinen.\",\"rating\":7.7,\"chapterCount\":224,\"latestChapter\":224,\"latestChapterAt\":1796490636000,\"views\":34379847,\"updatedHoursAgo\":6,\"addedHoursAgo\":40140,\"hue\":[247,306],\"coverUrl\":\"https://content.komiku.me/wp-content/uploads/2025/12/Swordmasters-Youngest-Son.jpeg\",\"popularityRank\":10},\"chapters\":[{\"n\":224,\"title\":\"Chapter 224\",\"releasedLabel\":\"6 jam lalu\",\"releasedAt\":1796490636000,\"id\":567338},{\"n\":223,\"title\":\"Chapter 223\",\"releasedLabel\":\"7 hari lalu\",\"releasedAt\":1795876220000,\"id\":565809}]}]"])</script>
        </body></html>
    """.trimIndent()

    private val chapterHtml = """
        <html><head><title>Swordmaster’s Youngest Son Chapter 1 Bahasa Indonesia - Komiku</title></head><body>
        <div class="rd-pages">
        <div class="rd-page"><img class="rd-page-image" src="https://cdnkomiku.xyz/wp-content/9/LhURQNspEDGvAew4YuSzWyixdrjo68/chapter-01/rbg7UuxokED9ThMfIWBcSj0A8sHOJZ.png" /></div>
        <div class="rd-page"><img class="rd-page-image" src="https://cdnkomiku.xyz/wp-content/9/LhURQNspEDGvAew4YuSzWyixdrjo68/chapter-01/tqFKen5QAGOCfUkjbsyvaS3X8xHNud.jpg" /></div>
        <div class="rd-page"><img class="rd-page-image" src="https://cdnkomiku.xyz/wp-content/9/LhURQNspEDGvAew4YuSzWyixdrjo68/chapter-01/OZopizHTw6IbvjP7LBGYkKg8nJ12QA.jpg" /></div>
        </div>
        </body></html>
    """.trimIndent()

    private val chapterRscHtml = """
        <html><head><title>Swordmaster’s Youngest Son Chapter 1 Bahasa Indonesia - Komiku</title></head><body>
        <script>self.__next_f.push([1,"23:[\"$\",\"\${'$'}L22\",null,{\"comic\":{\"hidden\":false,\"id\":122554,\"slug\":\"swordmasters-youngest-son\",\"title\":\"Swordmaster’s Youngest Son\",\"popularityRank\":10},\"chapterId\":122605,\"chapter\":1,\"pages\":[{\"index\":0,\"url\":\"https://cdnkomiku.xyz/wp-content/9/LhURQNspEDGvAew4YuSzWyixdrjo68/chapter-01/rbg7UuxokED9ThMfIWBcSj0A8sHOJZ.png\"},{\"index\":1,\"url\":\"https://cdnkomiku.xyz/wp-content/9/LhURQNspEDGvAew4YuSzWyixdrjo68/chapter-01/tqFKen5QAGOCfUkjbsyvaS3X8xHNud.jpg\"}]}]"])</script>
        </body></html>
    """.trimIndent()

    @Test
    fun `parseKomikuList reads RSC items and total`() {
        val page = source.parseKomikuList(Jsoup.parse(listHtml), 1)

        page.mangas.size shouldBe 2
        page.mangas[0].title shouldBe "Cataclysm Hunter: I Have an EXP System"
        page.mangas[0].url shouldBe "/manga/cataclysm-hunter-i-have-an-exp-system"
        page.mangas[0].thumbnail_url shouldBe
            "https://content.komiku.me/wp-content/uploads/2026/05/2026-05-21-04-12-09-1779379929513.jpeg"
        page.mangas[1].title shouldBe "Swordmaster’s Youngest Son"
        page.mangas[1].url shouldBe "/manga/swordmasters-youngest-son"
        page.hasNextPage shouldBe true

        source.parseKomikuList(Jsoup.parse(listHtml), 334).hasNextPage shouldBe false
    }

    @Test
    fun `parseKomikuDetails and parseKomikuChapters read RSC comic`() {
        val manga = SManga.create().apply {
            url = "/manga/swordmasters-youngest-son"
            title = "Swordmaster’s Youngest Son"
        }
        val document = Jsoup.parse(detailHtml)

        val details = source.parseKomikuDetails(document, manga)
        details.title shouldBe "Swordmaster’s Youngest Son"
        details.author shouldBe "Emperor Penguin"
        details.artist shouldBe "Emperor Penguin"
        details.description shouldBe
            "Jin Runcandel adalah putra bungsu dari swordmaster klan terhebat di kontinen."
        details.genre shouldBe "Action, Adventure, Fantasy, Martial Arts"
        details.status shouldBe SManga.ONGOING
        details.thumbnail_url shouldBe
            "https://content.komiku.me/wp-content/uploads/2025/12/Swordmasters-Youngest-Son.jpeg"

        val chapters = source.parseKomikuChapters(document, manga)
        chapters.size shouldBe 2
        chapters[0].name shouldBe "Chapter 224"
        chapters[0].url shouldBe "/read/id/swordmasters-youngest-son/ch224-567338"
        chapters[0].chapter_number shouldBe 224f
        chapters[0].date_upload shouldBe 1796490636000L
        chapters[1].name shouldBe "Chapter 223"
        chapters[1].url shouldBe "/read/id/swordmasters-youngest-son/ch223-565809"
        chapters[1].date_upload shouldBe 1795876220000L
    }

    @Test
    fun `parseKomikuPages reads rd-page images`() {
        val pages = source.parseKomikuPages(Jsoup.parse(chapterHtml))

        pages.size shouldBe 3
        pages[0].imageUrl shouldBe
            "https://cdnkomiku.xyz/wp-content/9/LhURQNspEDGvAew4YuSzWyixdrjo68/chapter-01/rbg7UuxokED9ThMfIWBcSj0A8sHOJZ.png"
        pages[2].imageUrl shouldBe
            "https://cdnkomiku.xyz/wp-content/9/LhURQNspEDGvAew4YuSzWyixdrjo68/chapter-01/OZopizHTw6IbvjP7LBGYkKg8nJ12QA.jpg"
    }

    @Test
    fun `parseKomikuPages falls back to RSC pages`() {
        val pages = source.parseKomikuPages(Jsoup.parse(chapterRscHtml))

        pages.size shouldBe 2
        pages[1].imageUrl shouldBe
            "https://cdnkomiku.xyz/wp-content/9/LhURQNspEDGvAew4YuSzWyixdrjo68/chapter-01/tqFKen5QAGOCfUkjbsyvaS3X8xHNud.jpg"
    }
}
