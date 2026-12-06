package com.bacabareng.app.source.bundled

import bacabareng.domain.extension.model.ContentWarning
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
 * Jucelebrity (https://jucelebrity.com) — drama/film, a WordPress LK21
 * clone. Some titles in its lists are adult, so [contentWarning] is
 * [ContentWarning.MIXED].
 *
 * Selectors verified against raw HTML fetched with curl on 2026-12-06:
 * homepage (trending rail `.gmr-item-modulepost`, latest list
 * `article.item-infinite`, next page `/page/2/`), `?s=champion`,
 * `/drama/champion-2018/` (film, no episode list) and
 * `/tv/agent-kim-reactivated-2026/` (10 episodes in `.gmr-listseries`).
 *
 * The site answers on jucelebrity.com but links point at its mirror host
 * (lk21layarkacafilm.vip); stored URLs are path-only, so a request goes
 * through [baseUrl] and follows the site's own redirect.
 *
 * Drama is video and BacaBareng has no video player, so this source only
 * provides catalogue + details + episode list (see docs/SCRAPER-PLAN.md
 * §1.3). Episode entries link to the episode page on the site; tapping
 * one plays nothing.
 */
class JucelebritySource : WordPressMangaSource() {

    override val name: String = "Jucelebrity"

    override val baseUrl: String = "https://jucelebrity.com"

    override val lang: String = "id"

    override val contentWarning: ContentWarning = ContentWarning.MIXED

    /** Popular = the trending rail on the homepage; it has no paging. */
    override suspend fun getPopularManga(page: Int): MangasPage {
        if (page > 1) return MangasPage(emptyList(), false)
        return parseCardList(fetchDocument(baseUrl), ".gmr-item-modulepost")
    }

    override suspend fun getLatestUpdates(page: Int): MangasPage {
        val url = if (page <= 1) baseUrl else "$baseUrl/page/$page/"
        return parseCardList(fetchDocument(url), "article.item-infinite")
    }

    override suspend fun getSearchManga(page: Int, query: String, filters: FilterList): MangasPage {
        if (page > 1) return MangasPage(emptyList(), false)
        val encoded = URLEncoder.encode(query, "UTF-8")
        return parseCardList(fetchDocument("$baseUrl/?s=$encoded"), "article.item-infinite")
    }

    override suspend fun getMangaUpdate(
        manga: SManga,
        chapters: List<SChapter>,
        fetchDetails: Boolean,
        fetchChapters: Boolean,
    ): SMangaUpdate {
        val document = fetchDocument(baseUrl + manga.url)
        val updatedManga = if (fetchDetails) parseDetails(document, manga) else manga
        val updatedChapters = if (fetchChapters) parseEpisodes(document, manga) else chapters
        return SMangaUpdate(updatedManga, updatedChapters)
    }

    /**
     * Drama is video and BacaBareng has no video player (see
     * docs/SCRAPER-PLAN.md §1.3): episode entries only list what exists on
     * the site, so the page list is always empty. No video URL is fabricated.
     */
    override suspend fun getPageList(chapter: SChapter): List<Page> = emptyList()

    internal fun parseCardList(document: Document, cardSelector: String): MangasPage {
        val mangas = document.select(cardSelector).mapNotNull { cardToManga(it) }
        val hasNextPage = document.selectFirst("a.next.page-numbers") != null
        return MangasPage(mangas, hasNextPage)
    }

    internal fun cardToManga(card: Element): SManga? {
        val link = card.selectFirst(".entry-title a") ?: return null
        val title = link.text().trim().ifEmpty { return null }
        val url = relativeUrl(link.attr("href"))
        if (url.contains("/eps/")) return null
        val image = card.selectFirst("img.wp-post-image")
        return SManga.create().apply {
            this.url = url
            this.title = title
            thumbnail_url = image?.attr("src")?.ifEmpty { null }
        }
    }

    internal override fun parseDetails(document: Document, manga: SManga): SManga {
        val title = document.selectFirst("article h1")?.text()?.trim()
            ?: document.selectFirst("h1")?.text()?.trim().orEmpty()
        val entryText = document.selectFirst(".entry-content")?.text().orEmpty()
        val synopsis = entryText.substringBefore("By:").trim()
            .removePrefix("Nonton Film ").removePrefix(title).trim()
        val genre = Regex("""Genre:\s*(.*?)\s*Quality:""")
            .find(entryText)?.groupValues?.getOrNull(1)?.trim()
            ?: Regex("""Genre:\s*(.*?)(?:Year:|Country:|$)""")
                .find(entryText)?.groupValues?.getOrNull(1)?.trim()
        return manga.copy().apply {
            this.title = title.ifEmpty { manga.title }
            description = synopsis.ifEmpty { null }
            this.genre = genre?.ifEmpty { null }
            thumbnail_url = document.selectFirst("img.wp-post-image")?.attr("src")
                ?.ifEmpty { null } ?: thumbnail_url
            initialized = true
        }
    }

    internal fun parseEpisodes(document: Document, manga: SManga): List<SChapter> {
        val links = document.select(".gmr-listseries a[href*=\"/eps/\"]")
        if (links.isEmpty()) {
            // A film has no episode list: a single entry pointing at the
            // film page itself, so the title still appears with one chapter.
            return listOf(
                SChapter.create().apply {
                    url = manga.url
                    name = "Episode 1"
                    chapter_number = 1f
                },
            )
        }
        return links.map { link ->
            val (season, episode) = seasonEpisode(link.text().trim())
            SChapter.create().apply {
                url = relativeUrl(link.attr("href"))
                name = if (season <= 1) "Episode $episode" else "Season $season Episode $episode"
                chapter_number = episode.toFloat()
            }
        }
    }

    private fun seasonEpisode(label: String): Pair<Int, Int> {
        val match = Regex("""S(\d+)\s*Eps(\d+)""", RegexOption.IGNORE_CASE).find(label)
        val season = match?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 1
        val episode = match?.groupValues?.getOrNull(2)?.toIntOrNull()
            ?: Regex("""(\d+)""").find(label)?.value?.toIntOrNull()
            ?: 1
        return season to episode
    }

    /** Drops scheme + host from absolute links; relative links pass through unchanged. */
    private fun relativeUrl(href: String): String {
        if (!href.contains("://")) return href
        return "/" + href.substringAfter("://").substringAfter("/", "")
    }
}
