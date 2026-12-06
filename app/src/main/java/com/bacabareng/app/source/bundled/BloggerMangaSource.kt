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
 * Base class for Blogger (blogspot) manga sites.
 *
 * A blog is not a manga catalogue: the "list" is the homepage post feed
 * and "chapters" are links inside a post's body. Selectors are the
 * standard Blogger template structure (`.post-outer`, `.post-title`,
 * `.post-body`); every subclass must confirm them against raw HTML
 * fetched with curl from its own site (see docs/SCRAPER-PLAN.md §1.5).
 */
abstract class BloggerMangaSource : BundledHttpSource() {

    protected open fun popularMangaUrl(page: Int): String =
        if (page <= 1) baseUrl else "$baseUrl/search?updated-max=&max-results=20&start=${(page - 1) * 20}"

    protected open fun latestUpdatesUrl(page: Int): String = popularMangaUrl(page)

    protected open fun searchMangaUrl(page: Int, query: String): String =
        "$baseUrl/search?q=$query&max-results=20&start=${(page - 1) * 20}"

    override suspend fun getPopularManga(page: Int): MangasPage =
        parsePostList(fetchDocument(popularMangaUrl(page)))

    override suspend fun getLatestUpdates(page: Int): MangasPage =
        parsePostList(fetchDocument(latestUpdatesUrl(page)))

    override suspend fun getSearchManga(page: Int, query: String, filters: FilterList): MangasPage =
        parsePostList(fetchDocument(searchMangaUrl(page, query)))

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

    internal fun parsePostList(document: Document): MangasPage {
        val posts = document.select(".post-outer, article.post")
        val mangas = posts.mapNotNull { postFromElement(it) }
        val hasNextPage = document.selectFirst("a.blog-pager-older-link") != null
        return MangasPage(mangas, hasNextPage)
    }

    internal fun postFromElement(element: Element): SManga? {
        val link = element.selectFirst(".post-title a, h2 a, h3 a, a") ?: return null
        val title = link.text().trim().ifEmpty { return null }
        val image = element.selectFirst(".post-body img, .post-thumb img, img")
        return SManga.create().apply {
            this.url = link.attr("href").removePrefix(baseUrl)
            this.title = title
            this.thumbnail_url = image?.attr("src")?.ifEmpty { null }
        }
    }

    internal fun parseDetails(document: Document, manga: SManga): SManga {
        return manga.copy().apply {
            title = document.selectFirst("h1.post-title, h1")?.text()?.trim().orEmpty().ifEmpty { title }
            description = document.selectFirst(".post-body")?.text()?.trim()?.take(2000)
            thumbnail_url = document.selectFirst(".post-body img")?.attr("src")?.ifEmpty { null }
                ?: thumbnail_url
            initialized = true
        }
    }

    /**
     * Chapters are links inside the post body whose text looks like a
     * chapter ("Chapter 12", "Ch. 12", "Episode 3"). A post with no such
     * link is a single-chapter entry: the post itself is the chapter.
     */
    internal fun parseChapters(document: Document): List<SChapter> {
        val body = document.selectFirst(".post-body") ?: return emptyList()
        val chapterLinks = body.select("a[href]").filter {
            Regex("""(?i)\b(chapter|ch\.?|episode|eps\.?)\s*\d+""").containsMatchIn(it.text())
        }
        if (chapterLinks.isEmpty()) {
            val title = document.selectFirst("h1.post-title, h1")?.text()?.trim().orEmpty()
            if (title.isBlank()) return emptyList()
            return listOf(
                SChapter.create().apply {
                    url = ""
                    name = title
                    chapter_number = parseChapterNumber(title)
                },
            )
        }
        return chapterLinks.map { link ->
            val name = link.text().trim()
            SChapter.create().apply {
                url = link.attr("href").removePrefix(baseUrl)
                this.name = name
                chapter_number = parseChapterNumber(name)
            }
        }
    }

    internal open fun parsePageList(document: Document): List<Page> {
        val images = document.select(".post-body img")
        return images.mapIndexed { index, img ->
            Page(index, imageUrl = img.attr("data-src").ifEmpty { img.attr("src") })
        }.filter { it.imageUrl?.isNotBlank() == true }
    }
}
