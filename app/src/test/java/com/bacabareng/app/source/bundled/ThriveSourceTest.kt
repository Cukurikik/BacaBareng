package com.bacabareng.app.source.bundled

import com.bacabareng.app.source.model.SManga
import io.kotest.matchers.shouldBe
import org.jsoup.Jsoup
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.ZoneOffset

/**
 * Fixtures are minimal trims of real HTML fetched with curl from
 * https://thrive.moe on 2026-12-06. No live fetch in tests.
 */
class ThriveSourceTest {

    private val source = ThriveSource()

    // From https://thrive.moe/ (2026-12-06).
    private val homeHtml = """
        <h2 class="text-3xl font-bold">Update Terbaru</h2>
        <div class="p-1 pt-4 flex overflow-y-hidden overflow-x-auto text-white">
        <div class="hover:scale-105 mr-3 h-72"><a href="/title/3a6977cb-3494-4f93-a2e7-48853dfe3325"><div class="relative h-52 w-36"><img alt="Thumbnail" class="rounded-md w-auto object-cover" src="https://cdn.thrive.moe/covers/3a6977cb-3494-4f93-a2e7-48853dfe3325/e1d750b3-a1b6-4245-8cef-bd6c765fbf73.jpg.256.jpg"/></div><div class="line-clamp-2 w-36">"Oppai Momitai" tte Sakendara, Imouto no Tomodachi to Tsukiau Koto ni Narimashita.</div></a><a class="text-gray-400 hover:text-gray-300 w-36" href="/read/9a84bf0f-2419-4ec6-a730-c603815457b6">Chapter 6</a></div>
        <div class="hover:scale-105 mr-3 h-72"><a href="/title/ded667f1-a499-4805-b930-2b06d138aca5"><div class="relative h-52 w-36"><img alt="Thumbnail" class="rounded-md w-auto object-cover" src="https://cdn.thrive.moe/covers/ded667f1-a499-4805-b930-2b06d138aca5/3288b8b2-81ce-4982-a372-7bcb00df7fdc.jpg.256.jpg"/></div><div class="line-clamp-2 w-36">Kuroneko Nyango no Bouken</div></a></div>
        </div>
        <h2 class="text-3xl font-bold">Populer</h2>
        <div class="p-1 pt-4 flex overflow-y-hidden overflow-x-auto text-white">
        <div class="hover:scale-105 mr-3 h-64"><a href="/title/547b5366-e71a-400d-b48e-7d4447ac1cf3"><div class="relative h-52 w-36"><img alt="Thumbnail" class="rounded-md w-auto object-cover" src="https://cdn.thrive.moe/covers/547b5366-e71a-400d-b48e-7d4447ac1cf3/390790a3-ca67-4e45-bbc5-fa8595a70357.jpg.256.jpg"/></div><div class="line-clamp-2 w-36">Danjohi 1:39 no Heikou Sekai wa Omoi no Hoka Futsuu</div></a></div>
        </div>
    """.trimIndent()

    // From https://thrive.moe/search?q=Kuroneko (2026-12-06).
    private val searchHtml = """
        <span class="px-4">Menampilkan hasil search "Kuroneko"</span>
        <div class="py-5 flex flex-wrap gap-4 justify-evenly overflow-y-hidden text-white">
        <div class="hover:scale-105"><a title="Kuroneko no Ohanashi" href="/title/d5427334-32a0-4a67-b93a-31d15a977c62"><div class="relative mx-0 h-52 w-36"><img alt="Thumbnail" class="rounded-md object-cover" src="https://cdn.thrive.moe/covers/d5427334-32a0-4a67-b93a-31d15a977c62/96a9d388-aa5a-4144-ab37-5f85a60ab425.png.256.jpg"/></div><div class="line-clamp-2 mx-0 w-36">Kuroneko no Ohanashi</div></a></div>
        </div>
    """.trimIndent()

    // From https://thrive.moe/title/3a6977cb-3494-4f93-a2e7-48853dfe3325 (2026-12-06).
    private val detailHtml = """
        <h1 class="text-3xl mt-4 md:-mt-2 mb-2 md:text-5xl font-bold">"Oppai Momitai" tte Sakendara, Imouto no Tomodachi to Tsukiau Koto ni Narimashita.</h1>
        <h2 class="text-xl mt-4 md:-mt-2 mb-2 md:text-2xl"></h2>
        <div class=""><div><p class="scrollbar-thin scrollbar-thumb-rounded-md scrollbar-track-slate-600 scrollbar-thumb-slate-300 max-h-36 mb-2 overflow-y-auto md:max-h-24 xl:max-h-36">"Aku ingin membelai payudara!" Doanya dijawab oleh seorang gadis bidadari bernama Miko-chan.</p></div></div>
        <div><h3>Status</h3><div class="bg-green-500 p-2 mb-2 mr-auto rounded-md">Ongoing</div></div>
        <div class=""><h3>Tags</h3><div class="flex flex-wrap"><div class="bg-light p-1 mb-2 mr-2 rounded-md">Romance</div><div class="bg-light p-1 mb-2 mr-2 rounded-md">Comedy</div><div class="bg-light p-1 mb-2 mr-2 rounded-md">School Life</div><div class="bg-light p-1 mb-2 mr-2 rounded-md">Adaptation</div></div></div>
        <img alt="Thumbnail" src="https://cdn.thrive.moe/covers/3a6977cb-3494-4f93-a2e7-48853dfe3325/e1d750b3-a1b6-4245-8cef-bd6c765fbf73.jpg.512.jpg"/>
        <div class="mb-4 flex"><h3 class="text-xl md:text-2xl font-bold">Chapter list</h3></div>
        <div class="scrollbar-thin scrollbar-thumb-rounded-md scrollbar-track-slate-600 pr-1 scrollbar-thumb-slate-300 max-h-80 mb-2 overflow-y-auto">
        <a href="/read/9a84bf0f-2419-4ec6-a730-c603815457b6"><div class="bg-light w-full mb-4 flex flex-row rounded-md text-white"><div class="flex flex-col py-2 px-4 mr-auto"><span>Chapter 6</span><span>The Manga</span></div><div class="my-auto px-4"><span>Dec 5, 2026</span></div></div></a>
        <a href="/read/7c747f61-44f6-4533-b65c-a1e99a329d21"><div class="bg-light w-full mb-4 flex flex-row rounded-md text-white"><div class="flex flex-col py-2 px-4 mr-auto"><span>Chapter 5 - Ch. 5</span><span>Mager Translation</span></div><div class="my-auto px-4"><span>Jun 17, 2024</span></div></div></a>
        <a class="bg-light rounded-md flex px-3 py-2" href="/read/false"><div class="my-auto">Baca dari awal</div></a>
        </div>
    """.trimIndent()

    // From https://thrive.moe/read/9a84bf0f-2419-4ec6-a730-c603815457b6 (2026-12-06):
    // the search icon plus the first three page images.
    private val readerHtml = """
        <img alt="search icon" src="/_next/static/media/search.6b1c6e8d.png"/>
        <img src="https://cdn.thrive.moe/data/344a57ae4cb0158dfad14bce96a2ff24/1-2ee3699fa8053aacf96dff550871500072c805c9e7a83a703850c89fe45f544d.png"/>
        <img src="https://cdn.thrive.moe/data/344a57ae4cb0158dfad14bce96a2ff24/2-c70e9b3d87badeff8bb8c26c87c50debbc9c23d1cef3c6ed0869819e86864a46.png"/>
        <img src="https://cdn.thrive.moe/data/344a57ae4cb0158dfad14bce96a2ff24/3-63a9acdc29b9245ae628a508a289b596296c9baa1e0d911a2affd6c9d27ec9e0.png"/>
    """.trimIndent()

    @Test
    fun `parses latest section`() {
        val page = source.parseSection(Jsoup.parse(homeHtml), "Update Terbaru")

        page.mangas.size shouldBe 2
        page.mangas[0].title shouldBe
            "\"Oppai Momitai\" tte Sakendara, Imouto no Tomodachi to Tsukiau Koto ni Narimashita."
        page.mangas[0].url shouldBe "/title/3a6977cb-3494-4f93-a2e7-48853dfe3325"
        page.mangas[0].thumbnail_url shouldBe
            "https://cdn.thrive.moe/covers/3a6977cb-3494-4f93-a2e7-48853dfe3325/e1d750b3-a1b6-4245-8cef-bd6c765fbf73.jpg.256.jpg"
        page.mangas[1].title shouldBe "Kuroneko Nyango no Bouken"
        page.hasNextPage shouldBe false
    }

    @Test
    fun `parses popular section`() {
        val page = source.parseSection(Jsoup.parse(homeHtml), "Populer")

        page.mangas.size shouldBe 1
        page.mangas[0].title shouldBe "Danjohi 1:39 no Heikou Sekai wa Omoi no Hoka Futsuu"
        page.mangas[0].url shouldBe "/title/547b5366-e71a-400d-b48e-7d4447ac1cf3"
    }

    @Test
    fun `parses search results`() {
        val page = source.parseSearchResults(Jsoup.parse(searchHtml))

        page.mangas.size shouldBe 1
        page.mangas[0].title shouldBe "Kuroneko no Ohanashi"
        page.mangas[0].url shouldBe "/title/d5427334-32a0-4a67-b93a-31d15a977c62"
    }

    @Test
    fun `parses details and chapters`() {
        val document = Jsoup.parse(detailHtml)
        val manga = source.parseDetails(
            document,
            SManga.create().apply {
                url = "/title/3a6977cb-3494-4f93-a2e7-48853dfe3325"
                title = "\"Oppai Momitai\" tte Sakendara, Imouto no Tomodachi to Tsukiau Koto ni Narimashita."
            },
        )

        manga.description shouldBe
            "\"Aku ingin membelai payudara!\" Doanya dijawab oleh seorang gadis bidadari bernama Miko-chan."
        manga.genre shouldBe "Romance, Comedy, School Life, Adaptation"
        manga.status shouldBe SManga.ONGOING
        manga.thumbnail_url shouldBe
            "https://cdn.thrive.moe/covers/3a6977cb-3494-4f93-a2e7-48853dfe3325/e1d750b3-a1b6-4245-8cef-bd6c765fbf73.jpg.512.jpg"

        val chapters = source.parseChapters(document)
        chapters.size shouldBe 2
        chapters[0].name shouldBe "Chapter 6"
        chapters[0].url shouldBe "/read/9a84bf0f-2419-4ec6-a730-c603815457b6"
        chapters[0].chapter_number shouldBe 6f
        chapters[0].scanlator shouldBe "The Manga"
        chapters[0].date_upload shouldBe
            LocalDate.of(2026, 12, 5).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        chapters[1].name shouldBe "Chapter 5 - Ch. 5"
        chapters[1].chapter_number shouldBe 5f
        chapters[1].scanlator shouldBe "Mager Translation"
    }

    @Test
    fun `parses reading pages`() {
        val pages = source.parsePageList(Jsoup.parse(readerHtml))

        pages.size shouldBe 3
        pages[0].imageUrl shouldBe
            "https://cdn.thrive.moe/data/344a57ae4cb0158dfad14bce96a2ff24/1-2ee3699fa8053aacf96dff550871500072c805c9e7a83a703850c89fe45f544d.png"
        pages[2].imageUrl?.endsWith("3-63a9acdc29b9245ae628a508a289b596296c9baa1e0d911a2affd6c9d27ec9e0.png") shouldBe
            true
    }
}
