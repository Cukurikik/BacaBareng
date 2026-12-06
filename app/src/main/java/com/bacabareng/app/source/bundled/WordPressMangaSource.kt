package com.bacabareng.app.source.bundled

import com.bacabareng.app.source.model.FilterList
import com.bacabareng.app.source.model.MangasPage
import com.bacabareng.app.source.model.Page
import com.bacabareng.app.source.model.SChapter
import com.bacabareng.app.source.model.SManga
import com.bacabareng.app.source.model.SMangaUpdate
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element

/**
 * Base class for WordPress manga sites (Madara theme first, MangaThemes
 * as fallback, then generic article cards).
 *
 * The selectors below are the public template structures of those themes
 * (Madara `div.page-item-detail`, MangaThemes `.bs .bsx`). They are a
 * starting point only: every subclass must confirm them against raw HTML
 * fetched with curl from its own site (see docs/SCRAPER-PLAN.md §1.5)
 * and override the `*Selector` properties when its theme differs.
 */
abstract class WordPressMangaSource : BundledHttpSource() {

    /** Card element selectors, tried in order; first non-empty match wins. */
    protected open val cardSelectors: List<String> = listOf(
        "div.page-item-detail",
        ".bs .bsx",
        "article",
    )

    protected open fun popularMangaUrl(page: Int): String = "$baseUrl/manga/?m_orderby=views&page=$page"

    protected open fun latestUpdatesUrl(page: Int): String = "$baseUrl/manga/?m_orderby=latest&page=$page"

    protected open fun searchMangaUrl(page: Int, query: String): String =
        "$baseUrl/?s=$query&post_type=wp-manga&page=$page"

    protected open fun nextPageSelector(): String? = "a.next.page-numbers, li.next a, a[rel=next]"

    override suspend fun getPopularManga(page: Int): MangasPage =
        parseMangaList(fetchDocument(popularMangaUrl(page)))

    override suspend fun getLatestUpdates(page: Int): MangasPage =
        parseMangaList(fetchDocument(latestUpdatesUrl(page)))

    override suspend fun getSearchManga(page: Int, query: String, filters: FilterList): MangasPage =
        parseMangaList(fetchDocument(searchMangaUrl(page, query)))

    override suspend fun getMangaUpdate(
        manga: SManga,
        chapters: List<SChapter>,
        fetchDetails: Boolean,
        fetchChapters: Boolean,
    ): SMangaUpdate {
        val document = fetchDocument(baseUrl + manga.url)
        val updatedManga = if (fetchDetails) parseDetails(document, manga) else manga
        val updatedChapters = if (fetchChapters) parseChapters(document) else chapters
        return SMangaUpdate(updatedManga, updatedChapters)
    }

    override suspend fun getPageList(chapter: SChapter): List<Page> =
        parsePageList(fetchDocument(baseUrl + chapter.url))

    internal fun parseMangaList(document: Document): MangasPage {
        val cards = cardSelectors.firstNotNullOfOrNull { selector ->
            document.select(selector).takeIf { it.isNotEmpty() }
        }.orEmpty()
        val mangas = cards.mapNotNull { mangaFromCard(it) }
        val hasNextPage = nextPageSelector()?.let { document.select(it).first() } != null
        return MangasPage(mangas, hasNextPage)
    }

    internal fun mangaFromCard(element: Element): SManga? {
        val link = element.selectFirst(".post-title a, h3 a, .tt a, a[title], a") ?: return null
        val title = link.text().trim().ifEmpty { link.attr("title").trim() }.ifEmpty { return null }
        val image = element.selectFirst("img")
        return SManga.create().apply {
            this.url = link.attr("href").removePrefix(baseUrl)
            this.title = title
            this.thumbnail_url = image?.let {
                it.attr("data-src").ifEmpty { it.attr("src") }.ifEmpty { null }
            }
        }
    }

    internal open fun parseDetails(document: Document, manga: SManga): SManga {
        return manga.copy().apply {
            title = document.selectFirst(".post-title h1, h1")?.text()?.trim().orEmpty().ifEmpty { title }
            author = document.selectFirst(".author-content a, .author-content")?.text()?.trim()
            artist = document.selectFirst(".artist-content a, .artist-content")?.text()?.trim()
            description = document.selectFirst(
                ".description-summary .summary__content, .summary__content, .post-content .summary__content",
            )?.text()?.trim()
            genre = document.select(".genres-content a").joinToString(", ") { it.text().trim() }
                .ifEmpty { null }
            status = document.selectFirst(".post-status .summary-content, .post-status")?.text()
                ?.let { if (it.contains("Ongoing", ignoreCase = true)) SManga.ONGOING else SManga.COMPLETED }
                ?: SManga.UNKNOWN
            thumbnail_url = document.selectFirst(".summary_image img, .post-thumb img")
                ?.attr("data-src")?.ifEmpty { null }
                ?: thumbnail_url
            initialized = true
        }
    }

    internal fun parseChapters(document: Document): List<SChapter> {
        val links = document.select("ul.main.version-chap li.wp-manga-chapter a, .wp-manga-chapter a")
            .ifEmpty { document.select(".list-chapter a, .chapter-list a") }
        return links.map { link ->
            val name = link.text().trim()
            SChapter.create().apply {
                url = link.attr("href").removePrefix(baseUrl)
                this.name = name
                chapter_number = parseChapterNumber(name)
                date_upload = link.parent()?.selectFirst(".chapter-release-date")?.attr("data-time")
                    ?.toLongOrNull()?.times(1000L) ?: 0L
            }
        }
    }

    internal fun parsePageList(document: Document): List<Page> {
        val images = document.select("div.reading-content img")
            .ifEmpty { document.select("div.page-break img, .entry-content img") }
        return images.mapIndexed { index, img ->
            val src = img.attr("data-src").ifEmpty { img.attr("data-lazy-src") }.ifEmpty { img.attr("src") }
            Page(index, imageUrl = src)
        }.filter { it.imageUrl?.isNotBlank() == true }
    }
}
