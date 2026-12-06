package com.bacabareng.app.source.bundled

import com.bacabareng.app.source.model.SManga
import io.kotest.matchers.shouldBe
import org.jsoup.Jsoup
import org.junit.jupiter.api.Test

/**
 * Fixtures are minimal trims of real HTML fetched with curl from
 * https://www.asurascans.com on 2026-12-06 — except the detail fixture,
 * which assembles fragments that are verbatim from the homepage HTML
 * (see its comment), because detail and chapter pages answer Cloudflare
 * "Just a moment..." (403) to curl and their real HTML is unobtainable.
 * No live fetch in tests.
 */
class AsuraScansSourceTest {

    private val source = AsuraScansSource()

    // From https://www.asurascans.com/browse/comics (2026-12-06). The Overgeared
    // card appears twice on purpose: the live search page renders it twice.
    private val browseHtml = """
        <div id="series-grid" class="grid grid-cols-2 sm:grid-cols-3 md:grid-cols-4 lg:grid-cols-5 gap-4 mt-6">
        <div class="series-card group bg-[#1f1a2e] rounded-md overflow-hidden" data-series-id="6109">
        <a href="/comics/the-legendary-hero-is-an-academy-honors-student-ce13e3a9" class="block relative aspect-[3/4] overflow-hidden"><img src="https://cdn.asurascans.com/asura-images/covers/the-legendary-hero-is-an-academy-honors-student.9b782a-400.webp" alt="The Legendary Hero is an Academy Honors Student" class="w-full h-full object-cover" loading="lazy"/></a>
        <div class="p-3"><a href="/comics/the-legendary-hero-is-an-academy-honors-student-ce13e3a9"><h3 class="text-sm font-semibold text-white line-clamp-1">The Legendary Hero is an Academy Honors Student</h3></a>
        <div class="flex items-center gap-2 mt-2"><span class="text-xs font-medium text-white bg-white/10 px-2 py-1 rounded">117 <span>Chapters</span></span><span class="text-xs font-medium px-2 py-1 rounded capitalize bg-[#913FE2]/20 text-[#A78BFA]">ongoing</span></div></div></div>
        <div class="series-card group bg-[#1f1a2e] rounded-md overflow-hidden" data-series-id="1">
        <a href="/comics/overgeared-ce13e3a9" class="block relative aspect-[3/4] overflow-hidden"><img src="https://cdn.asurascans.com/asura-images/covers/overgeared.905990-400.webp" alt="Overgeared" class="w-full h-full object-cover" loading="lazy"/></a>
        <div class="p-3"><a href="/comics/overgeared-ce13e3a9"><h3 class="text-sm font-semibold text-white line-clamp-1">Overgeared</h3></a>
        <div class="flex items-center gap-2 mt-2"><span class="text-xs font-medium text-white bg-white/10 px-2 py-1 rounded">300 <span>Chapters</span></span><span class="text-xs font-medium px-2 py-1 rounded capitalize bg-[#913FE2]/20 text-[#A78BFA]">ongoing</span></div></div></div>
        <div class="series-card group bg-[#1f1a2e] rounded-md overflow-hidden" data-series-id="1">
        <a href="/comics/overgeared-ce13e3a9" class="block relative aspect-[3/4] overflow-hidden"><img src="https://cdn.asurascans.com/asura-images/covers/overgeared.905990-400.webp" alt="Overgeared" class="w-full h-full object-cover" loading="lazy"/></a>
        <div class="p-3"><a href="/comics/overgeared-ce13e3a9"><h3 class="text-sm font-semibold text-white line-clamp-1">Overgeared</h3></a>
        <div class="flex items-center gap-2 mt-2"><span class="text-xs font-medium text-white bg-white/10 px-2 py-1 rounded">300 <span>Chapters</span></span><span class="text-xs font-medium px-2 py-1 rounded capitalize bg-[#913FE2]/20 text-[#A78BFA]">ongoing</span></div></div></div>
        </div>
        <a href="/browse/comics?page=2">2</a>
    """.trimIndent()

    // Assembled from verbatim homepage fragments (2026-12-06): the Trending
    // slide anchor (cover img + title span), the Popular item genre links,
    // and a Latest Updates row (series link + "Chapter 116" link). The real
    // detail page could not be fetched (Cloudflare challenge), so this only
    // pins the generic detail/chapter parsing against proven patterns.
    private val detailHtml = """
        <h1>The Legendary Hero is an Academy Honors Student</h1>
        <a href="/comics/the-legendary-hero-is-an-academy-honors-student-ce13e3a9" class="block cursor-pointer group">
        <div class="relative aspect-[3/4] overflow-hidden rounded-md"><img src="https://cdn.asurascans.com/asura-images/covers/the-legendary-hero-is-an-academy-honors-student.9b782a-400.webp" alt="The Legendary Hero is an Academy Honors Student" class="w-full h-full object-cover object-top" loading="lazy"/></div>
        <div class="mt-2"><span class="block text-[13px] font-bold text-white truncate">The Legendary Hero is an Academy Honors Student</span></div></a>
        <p class="text-[12px] text-[#888] mt-1 leading-tight"><span>Genres: </span><a href="/browse?genres=action" class="font-semibold text-white/80">Action</a>, <a href="/browse?genres=fantasy" class="font-semibold text-white/80">Fantasy</a></p>
        <a href="/comics/the-legendary-hero-is-an-academy-honors-student-ce13e3a9" class="font-bold text-base line-clamp-1">The Legendary Hero is an Academy Honors Student</a>
        <a href="/comics/the-legendary-hero-is-an-academy-honors-student-ce13e3a9/chapter/116" class="group grid items-center grid-cols-[minmax(0,1fr)_auto] gap-3"><div class="flex min-w-0 items-center gap-1.5"><span class="text-[14px] font-medium text-white/90">Chapter 116</span></div></a>
        <a href="/comics/the-legendary-hero-is-an-academy-honors-student-ce13e3a9/chapter/115" class="group grid items-center grid-cols-[minmax(0,1fr)_auto] gap-3"><div class="flex min-w-0 items-center gap-1.5"><span class="text-[14px] font-medium text-white/90">Chapter 115</span></div></a>
    """.trimIndent()

    // No real reader HTML is obtainable (Cloudflare challenge). The UI-asset
    // URLs below are verbatim from the homepage; the two page-image URLs are
    // illustrative — this test only pins the exclusion of proven UI assets.
    private val readerHtml = """
        <img src="/images/logo.webp"/>
        <img src="https://cdn.asurascans.com/images/default-pp.webp"/>
        <img src="https://cdn.asurascans.com/asura-images/covers/the-legendary-hero-is-an-academy-honors-student.9b782a-400.webp"/>
        <img src="https://cdn.asurascans.com/asura-images/chapters/6109/116/1.webp"/>
        <img src="https://cdn.asurascans.com/asura-images/chapters/6109/116/2.webp"/>
    """.trimIndent()

    @Test
    fun `parses browse grid cards deduplicating search duplicates`() {
        val page = source.parseBrowseGrid(Jsoup.parse(browseHtml), 1)

        page.mangas.size shouldBe 2
        page.mangas[0].title shouldBe "The Legendary Hero is an Academy Honors Student"
        page.mangas[0].url shouldBe "/comics/the-legendary-hero-is-an-academy-honors-student-ce13e3a9"
        page.mangas[0].thumbnail_url shouldBe
            "https://cdn.asurascans.com/asura-images/covers/the-legendary-hero-is-an-academy-honors-student.9b782a-400.webp"
        page.mangas[0].status shouldBe SManga.ONGOING
        page.mangas[1].title shouldBe "Overgeared"
        page.hasNextPage shouldBe true
    }

    @Test
    fun `parses details and chapters from proven homepage patterns`() {
        val document = Jsoup.parse(detailHtml)
        val manga = source.parseDetails(
            document,
            SManga.create().apply {
                url = "/comics/the-legendary-hero-is-an-academy-honors-student-ce13e3a9"
                title = "The Legendary Hero is an Academy Honors Student"
            },
        )

        manga.title shouldBe "The Legendary Hero is an Academy Honors Student"
        manga.genre shouldBe "Action, Fantasy"
        manga.thumbnail_url shouldBe
            "https://cdn.asurascans.com/asura-images/covers/the-legendary-hero-is-an-academy-honors-student.9b782a-400.webp"

        val chapters = source.parseChapters(document)
        chapters.size shouldBe 2
        chapters[0].name shouldBe "Chapter 116"
        chapters[0].url shouldBe "/comics/the-legendary-hero-is-an-academy-honors-student-ce13e3a9/chapter/116"
        chapters[0].chapter_number shouldBe 116f
        chapters[1].chapter_number shouldBe 115f
    }

    @Test
    fun `parses reading pages excluding UI assets`() {
        val pages = source.parsePageList(Jsoup.parse(readerHtml))

        pages.size shouldBe 2
        pages[0].imageUrl shouldBe "https://cdn.asurascans.com/asura-images/chapters/6109/116/1.webp"
        pages[1].imageUrl shouldBe "https://cdn.asurascans.com/asura-images/chapters/6109/116/2.webp"
    }
}
