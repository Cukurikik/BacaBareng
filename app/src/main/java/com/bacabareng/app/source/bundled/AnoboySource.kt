package com.bacabareng.app.source.bundled

import com.bacabareng.app.source.model.FilterList
import com.bacabareng.app.source.model.MangasPage
import com.bacabareng.app.source.model.Page
import com.bacabareng.app.source.model.SChapter
import com.bacabareng.app.source.model.SManga
import com.bacabareng.app.source.model.SMangaUpdate
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import java.net.URLEncoder

/**
 * Anoboy (https://anoboy.be) — anime subtitle Indonesia.
 *
 * Selectors verified against raw HTML fetched with curl on 2026-12-06:
 * homepage, `?abch_view=anime`, `?abch_view=latest`, `?s=one+piece`,
 * `/anime/one-piece/` (50 episodes per page, `?episode_page=N`) and
 * `/anime/meitantei-conan-movie-29-highway-no-datenshi/` (movie, 1 entry).
 * Search results render server-side in `.absearch-grid`; a query with no
 * match (e.g. `?s=naruto`) renders an empty grid plus "Anime tidak
 * ditemukan", which this source reports as an empty page.
 *
 * Anime is video and BacaBareng has no video player, so this source only
 * provides catalogue + details + episode list (see docs/SCRAPER-PLAN.md
 * §1.3). Episode entries link to the episode page on the site; tapping
 * one plays nothing.
 */
class AnoboySource : BundledHttpSource() {

    override val name: String = "Anoboy"

    override val baseUrl: String = "https://anoboy.be"

    override val lang: String = "id"

    override suspend fun getPopularManga(page: Int): MangasPage =
        parseAnimeList(fetchDocument("$baseUrl/?abch_view=anime&list_page=$page"))

    override suspend fun getLatestUpdates(page: Int): MangasPage {
        val url = if (page <= 1) baseUrl else "$baseUrl/page/$page/"
        return parseSeriesCards(fetchDocument(url))
    }

    override suspend fun getSearchManga(page: Int, query: String, filters: FilterList): MangasPage {
        if (page > 1) return MangasPage(emptyList(), false)
        val encoded = URLEncoder.encode(query, "UTF-8")
        return parseSearchResults(fetchDocument("$baseUrl/?s=$encoded"))
    }

    override suspend fun getMangaUpdate(
        manga: SManga,
        chapters: List<SChapter>,
        fetchDetails: Boolean,
        fetchChapters: Boolean,
    ): SMangaUpdate {
        val document = fetchDocument(baseUrl + manga.url)
        val updatedManga = if (fetchDetails) parseDetails(document, manga) else manga
        val updatedChapters = if (fetchChapters) fetchAllEpisodes(manga.url) else chapters
        return SMangaUpdate(updatedManga, updatedChapters)
    }

    /**
     * Anime is video and BacaBareng has no video player (see
     * docs/SCRAPER-PLAN.md §1.3): episode entries only list what exists on
     * the site, so the page list is always empty. No video URL is fabricated.
     */
    override suspend fun getPageList(chapter: SChapter): List<Page> = emptyList()

    internal fun parseAnimeList(document: Document): MangasPage {
        val mangas = document.select("ul.abmenu-names li a").mapNotNull { link ->
            val title = link.text().trim().ifEmpty { return@mapNotNull null }
            SManga.create().apply {
                url = relativeUrl(link.attr("href"))
                this.title = title
            }
        }
        val hasNextPage = document.selectFirst(".abch-pagination a.next.page-numbers") != null
        return MangasPage(mangas, hasNextPage)
    }

    internal fun parseSeriesCards(document: Document): MangasPage {
        val mangas = document.select(".abch-card.abch-series").mapNotNull { seriesFromCard(it) }
        val hasNextPage =
            document.selectFirst(".abch-pagination a[aria-label='Halaman selanjutnya']") != null
        return MangasPage(mangas, hasNextPage)
    }

    internal fun parseSearchResults(document: Document): MangasPage {
        val mangas = document.select(".absearch-grid a.abch-card.abch-series")
            .mapNotNull { seriesFromCard(it) }
        return MangasPage(mangas, false)
    }

    internal fun seriesFromCard(card: Element): SManga? {
        val title = card.attr("title").trim()
            .ifEmpty { card.selectFirst("h3")?.text()?.trim().orEmpty() }
            .ifEmpty { return null }
        val image = card.selectFirst("img")
        return SManga.create().apply {
            url = relativeUrl(card.attr("href"))
            this.title = title
            thumbnail_url = image?.attr("src")?.ifEmpty { null }
        }
    }

    internal fun parseDetails(document: Document, manga: SManga): SManga {
        val info = document.selectFirst(".abseries-information")
        val rows = info?.select("table tr")?.associate { row ->
            row.selectFirst("th")?.text()?.trim().orEmpty() to
                row.selectFirst("td")
        }.orEmpty()
        return manga.copy().apply {
            title = info?.selectFirst("h1")?.text()?.trim().orEmpty().ifEmpty { title }
            author = rows["Studio"]?.text()?.trim()?.ifEmpty { null }
            description = info?.selectFirst("header + p")?.text()?.trim()?.ifEmpty { null }
            genre = rows["Genre"]?.select("a")?.joinToString(", ") { it.text().trim() }
                ?.ifEmpty { null }
            status = when (rows["Status"]?.text()?.trim()) {
                "Ongoing" -> SManga.ONGOING
                "Completed" -> SManga.COMPLETED
                else -> SManga.UNKNOWN
            }
            initialized = true
        }
    }

    internal fun parseEpisodes(document: Document): List<SChapter> {
        val cards = document.select(".abseries-grid a.abch-card.abch-episode")
        return cards.mapIndexedNotNull { index, card ->
            val cardTitle = card.attr("title").trim()
                .ifEmpty { card.selectFirst("h3")?.text()?.trim().orEmpty() }
            val number = episodeNumber(cardTitle) ?: (index + 1)
            SChapter.create().apply {
                url = relativeUrl(card.attr("href"))
                name = "Episode $number"
                chapter_number = number.toFloat()
            }
        }
    }

    private suspend fun fetchAllEpisodes(seriesUrl: String): List<SChapter> {
        val episodes = mutableListOf<SChapter>()
        var page = 1
        while (page <= 50) {
            val url = if (page == 1) {
                baseUrl + seriesUrl
            } else {
                baseUrl + seriesUrl + "?episode_page=$page"
            }
            val document = fetchDocument(url)
            episodes += parseEpisodes(document)
            if (document.selectFirst(".abch-pagination a.next.page-numbers") == null) break
            page++
        }
        return episodes
    }

    private fun episodeNumber(cardTitle: String): Int? {
        return Regex("""Episode\s+(\d+)""", RegexOption.IGNORE_CASE)
            .find(cardTitle)?.groupValues?.getOrNull(1)?.toIntOrNull()
    }

    /** Drops scheme + host from absolute links; relative links pass through unchanged. */
    private fun relativeUrl(href: String): String {
        if (!href.contains("://")) return href
        return "/" + href.substringAfter("://").substringAfter("/", "")
    }
}
