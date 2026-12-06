package com.bacabareng.app.source.bundled

import bacabareng.domain.extension.model.ContentWarning
import com.bacabareng.app.network.GET
import com.bacabareng.app.network.awaitSuccess
import com.bacabareng.app.source.model.FilterList
import com.bacabareng.app.source.model.MangasPage
import com.bacabareng.app.source.model.Page
import com.bacabareng.app.source.model.SChapter
import com.bacabareng.app.source.model.SManga
import com.bacabareng.app.source.model.SMangaUpdate
import org.jsoup.nodes.Document
import java.net.URLEncoder

/**
 * LS Scanlation — Blogger blog, Bahasa Indonesia.
 *
 * Keyakinan: Terverifikasi-curl (2026-12-06). Homepage, halaman detail
 * dan halaman chapter di-curl mentah: template custom situs ini tidak
 * punya `.post-outer` / `.post-body` sama sekali (0 kemunculan, UA desktop
 * maupun mobile), jadi selector bawaan [BloggerMangaSource] tidak cocok
 * dan kelas ini meng-override semuanya. Yang terverifikasi dari HTML:
 * daftar Popular Posts (`section.post` + `h3.post-title a` +
 * `.item-thumbnail img`, 9 kartu di homepage), detail (`h1`,
 * `figure img` cover, label `a[rel=tag]`, sinopsis di `<h3>Sinopsis</h3>`
 * + `<p>`), halaman baca (`div.separator img`, 10 gambar di chapter
 * yang di-curl). Terbaru/cari/chapter memakai JSON feed Blogger yang
 * situs ini sendiri muat (lihat [BloggerFeed]); label feed chapter
 * diambil dari tag `<script src='/feeds/...&callback=autolist'>` di
 * halaman detail.
 *
 * Situs ini tampak tak update sejak Jun 2023: entri terbaru di feed
 * adalah "Chapter 400" (19 Days) bertanggal 2023-06-16.
 *
 * Label situs ini mencakup Yaoi/Smut/Mature, maka [contentWarning]
 * adalah MIXED.
 */
class LsScanlationSource : BloggerMangaSource() {

    override val name: String = "LS Scanlation"

    override val baseUrl: String = "https://lsscanlation.blogspot.com"

    override val lang: String = "id"

    override val contentWarning: ContentWarning = ContentWarning.MIXED

    override suspend fun getPopularManga(page: Int): MangasPage {
        if (page > 1) return MangasPage(emptyList(), false)
        return parsePopularPosts(fetchDocument(baseUrl))
    }

    override suspend fun getLatestUpdates(page: Int): MangasPage {
        val startIndex = (page - 1) * PAGE_SIZE + 1
        val feed = BloggerFeed.parse(fetchFeedText(latestFeedUrl(startIndex)))
        val mangas = feed.entries
            .filterNot { BloggerFeed.isChapter(it) }
            .map { BloggerFeed.mangaFromEntry(it, baseUrl) }
        return MangasPage(mangas, feed.totalResults > startIndex + feed.entries.size - 1)
    }

    override suspend fun getSearchManga(page: Int, query: String, filters: FilterList): MangasPage {
        val startIndex = (page - 1) * PAGE_SIZE + 1
        val feed = BloggerFeed.parse(fetchFeedText(searchFeedUrl(query, startIndex)))
        val mangas = feed.entries
            .filterNot { BloggerFeed.isChapter(it) }
            .map { BloggerFeed.mangaFromEntry(it, baseUrl) }
        return MangasPage(mangas, feed.totalResults > startIndex + feed.entries.size - 1)
    }

    override suspend fun getMangaUpdate(
        manga: SManga,
        chapters: List<SChapter>,
        fetchDetails: Boolean,
        fetchChapters: Boolean,
    ): SMangaUpdate {
        val document = fetchDocument(baseUrl + manga.url)
        val feed = feedForDetail(document)
        val updatedManga = if (fetchDetails) parseDetails(document, manga, feed) else manga
        val updatedChapters = if (fetchChapters) parseChapters(document, manga, feed) else chapters
        return SMangaUpdate(updatedManga, updatedChapters)
    }

    override suspend fun getPageList(chapter: SChapter): List<Page> =
        parsePageList(fetchDocument(baseUrl + chapter.url))

    private suspend fun fetchFeedText(url: String): String {
        return client.newCall(GET(url, headers)).awaitSuccess().use { it.body.string() }
    }

    private suspend fun feedForDetail(document: Document): BloggerFeed.FeedPage? {
        val label = BloggerFeed.chapterFeedLabel(document) ?: return null
        val encodedLabel = URLEncoder.encode(label, "UTF-8").replace("+", "%20")
        return BloggerFeed.parse(
            fetchFeedText("$baseUrl/feeds/posts/default/-/$encodedLabel?orderby=published&max-results=500&alt=json"),
        )
    }

    private fun latestFeedUrl(startIndex: Int): String =
        "$baseUrl/feeds/posts/default?orderby=published&max-results=$PAGE_SIZE&start-index=$startIndex&alt=json"

    private fun searchFeedUrl(query: String, startIndex: Int): String {
        val encodedQuery = URLEncoder.encode(query, "UTF-8")
        return "$baseUrl/feeds/posts/default?q=$encodedQuery&max-results=$PAGE_SIZE&start-index=$startIndex&alt=json"
    }

    /** Popular Posts widget on the homepage: `section.post` cards. */
    internal fun parsePopularPosts(document: Document): MangasPage {
        val mangas = document.select("section.post").mapNotNull { card ->
            val link = card.selectFirst("h3.post-title a") ?: return@mapNotNull null
            val title = link.text().trim().ifEmpty { return@mapNotNull null }
            val image = card.selectFirst(".item-thumbnail img")
            SManga.create().apply {
                // Drop the `?m=1` mobile-view query so the stored path matches
                // the feed's alternate links.
                url = link.attr("href").substringBefore("?").removePrefix(baseUrl)
                this.title = title
                thumbnail_url = image?.attr("src")?.ifEmpty { null }
            }
        }
        return MangasPage(mangas, false)
    }

    internal fun parseDetails(document: Document, manga: SManga, feed: BloggerFeed.FeedPage?): SManga {
        val labels = document.select("a[rel=tag]").map { it.text().trim() }
        return manga.copy().apply {
            title = document.selectFirst("h1")?.text()?.trim().orEmpty().ifEmpty { title }
            thumbnail_url = document.selectFirst("figure img")?.attr("src")?.ifEmpty { null }
                ?: thumbnail_url
            genre = labels.filterNot {
                it in IGNORED_LABELS || BloggerFeed.sameTitle(it, title) || it.startsWith("Score ")
            }
                .joinToString(", ").ifEmpty { null }
            status = when {
                labels.any { it.equals("Ongoing", ignoreCase = true) } -> SManga.ONGOING
                labels.any { it.equals("Completed", ignoreCase = true) } -> SManga.COMPLETED
                else -> SManga.UNKNOWN
            }
            description = feed?.entries
                ?.firstOrNull { baseUrl + manga.url == it.url }
                ?.contentHtml?.let { BloggerFeed.descriptionFromContent(it) }
                ?: synopsisFromDetail(document)
            initialized = true
        }
    }

    private fun synopsisFromDetail(document: Document): String? {
        val synopsis = document.selectFirst("#synopsis")?.text()?.trim()
        if (synopsis != null) {
            if (synopsis.isBlank() || synopsis.equals("Kosong.", ignoreCase = true)) return null
            return synopsis.take(2000)
        }
        val heading = document.select("h3").firstOrNull { it.text().trim().equals("Sinopsis", ignoreCase = true) }
        return heading?.nextElementSibling()?.text()?.trim()?.take(2000)?.ifEmpty { null }
    }

    /**
     * Chapters are the label-feed entries carrying the `Chapter` label.
     * Without a label feed (no autolist script on the page) the post
     * itself is the single chapter, pointing at its own URL.
     */
    internal fun parseChapters(
        document: Document,
        manga: SManga,
        feed: BloggerFeed.FeedPage?,
    ): List<SChapter> {
        if (feed != null) {
            val detailUrl = baseUrl + manga.url
            val chapters = feed.entries
                .filter { BloggerFeed.isChapter(it) && it.url != detailUrl }
                .map { BloggerFeed.chapterFromEntry(it, baseUrl) }
            if (chapters.isNotEmpty()) return chapters
            // A one-shot has no chapter posts; the post itself is the chapter.
        }
        val title = document.selectFirst("h1")?.text()?.trim().orEmpty().ifEmpty { manga.title }
        if (title.isBlank()) return emptyList()
        return listOf(
            SChapter.create().apply {
                url = manga.url
                name = title
                chapter_number = BloggerFeed.chapterNumber(title)
            },
        )
    }

    /** Reading pages render every page as `div.separator img`. */
    internal override fun parsePageList(document: Document): List<Page> {
        return document.select("div.separator img").mapIndexed { index, img ->
            val src = img.attr("src").ifEmpty { img.attr("data-src") }
            Page(index, imageUrl = src)
        }.filter { it.imageUrl?.isNotBlank() == true }
    }

    private companion object {
        const val PAGE_SIZE = 20
        val IGNORED_LABELS = setOf("Ongoing", "Completed", "Hiatus", "Cancelled", "Dropped", "Chapter")
    }
}
