package com.bacabareng.app.source.bundled

import bacabareng.domain.extension.model.ContentWarning
import com.bacabareng.app.source.model.FilterList
import com.bacabareng.app.source.model.MangasPage
import com.bacabareng.app.source.model.Page
import com.bacabareng.app.source.model.SChapter
import com.bacabareng.app.source.model.SManga
import com.bacabareng.app.source.model.SMangaUpdate
import java.net.URLEncoder
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Locale
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element

/**
 * Mangatoon — WordPress, tema MangaReader.
 *
 * Keyakinan: Terverifikasi-curl (HTML mentah diambil 2026-12-06):
 * `wp-content/themes/mangareader`, kartu `.bs .bsx`, detail
 * `.tsinfo .imptdt` + `.mgen`, daftar chapter `#chapterlist .eph-num a`,
 * gambar chapter di `#readerarea noscript` (fallback JSON
 * `ts_reader.run`).
 *
 * `komik6.mangatoon.cc` me-redirect (301) ke `komik8.mangatoon.cc`, jadi
 * semua URL yang disimpan sudah relatif (tanpa host) supaya tetap jalan
 * bila domain berpindah lagi. Konten dewasa eksplisit.
 */
class MangatoonSource : WordPressMangaSource() {

    override val name: String = "Mangatoon"

    override val baseUrl: String = "https://komik6.mangatoon.cc"

    override val lang: String = "id"

    override val contentWarning: ContentWarning = ContentWarning.NSFW

    override fun popularMangaUrl(page: Int): String = "$baseUrl/manga/?page=$page"

    override fun latestUpdatesUrl(page: Int): String =
        if (page <= 1) baseUrl else "$baseUrl/page/$page/"

    override fun searchMangaUrl(page: Int, query: String): String =
        "$baseUrl/?s=${URLEncoder.encode(query, "UTF-8")}&paged=$page"

    override suspend fun getPopularManga(page: Int): MangasPage =
        parseReaderList(fetchDocument(popularMangaUrl(page)))

    override suspend fun getLatestUpdates(page: Int): MangasPage =
        parseReaderList(fetchDocument(latestUpdatesUrl(page)))

    override suspend fun getSearchManga(page: Int, query: String, filters: FilterList): MangasPage =
        parseReaderList(fetchDocument(searchMangaUrl(page, query)))

    override suspend fun getMangaUpdate(
        manga: SManga,
        chapters: List<SChapter>,
        fetchDetails: Boolean,
        fetchChapters: Boolean,
    ): SMangaUpdate {
        val document = fetchDocument(baseUrl + manga.url)
        val updatedManga = if (fetchDetails) parseReaderDetails(document, manga) else manga
        val updatedChapters = if (fetchChapters) parseReaderChapters(document) else chapters
        return SMangaUpdate(updatedManga, updatedChapters)
    }

    override suspend fun getPageList(chapter: SChapter): List<Page> =
        parseReaderPages(fetchDocument(baseUrl + chapter.url))

    internal fun parseReaderList(document: Document): MangasPage {
        val mangas = document.select(".bs .bsx")
            .mapNotNull { readerFromCard(it) }
            .distinctBy { it.url }
        val hasNextPage = nextPageSelector()?.let { document.selectFirst(it) } != null
        return MangasPage(mangas, hasNextPage)
    }

    internal fun readerFromCard(element: Element): SManga? {
        val link = element.selectFirst("a[title]") ?: element.selectFirst("a") ?: return null
        val title = link.attr("title").trim()
            .ifEmpty { element.selectFirst(".tt")?.text()?.trim().orEmpty() }
            .ifEmpty { return null }
        val image = element.selectFirst("img")
        return SManga.create().apply {
            url = stripHost(link.attr("href"))
            this.title = title
            thumbnail_url = image?.let {
                it.attr("data-src").ifEmpty { it.attr("src") }.ifEmpty { null }
            }
        }
    }

    internal fun parseReaderDetails(document: Document, manga: SManga): SManga {
        val info = document.select(".tsinfo .imptdt").associate { row ->
            row.ownText().trim() to (
                row.selectFirst("i")?.text()?.trim()
                    ?: row.selectFirst("a")?.text()?.trim()
                )
        }
        return manga.copy().apply {
            title = document.selectFirst(".seriestuhead h1, h1")?.text()?.trim().orEmpty().ifEmpty { title }
            author = info["Author"]
            artist = info["Artist"]
            description = document.selectFirst(".entry-content-single")?.text()?.trim()
            genre = document.select(".mgen a").joinToString(", ") { it.text().trim() }.ifEmpty { null }
            status = when (info["Status"]) {
                "Ongoing" -> SManga.ONGOING
                "Completed" -> SManga.COMPLETED
                else -> SManga.UNKNOWN
            }
            thumbnail_url = document.selectFirst(".seriestucontl .thumb img")
                ?.attr("src")?.ifEmpty { null } ?: thumbnail_url
            initialized = true
        }
    }

    internal fun parseReaderChapters(document: Document): List<SChapter> {
        return document.select("#chapterlist .eph-num a").map { link ->
            val name = link.selectFirst(".chapternum")?.text()?.trim().orEmpty()
                .ifEmpty { link.text().trim() }
            SChapter.create().apply {
                url = stripHost(link.attr("href"))
                this.name = name
                chapter_number = parseChapterNumber(name)
                date_upload = link.selectFirst(".chapterdate")?.text()?.trim()
                    ?.let { parseChapterDate(it) } ?: 0L
            }
        }
    }

    internal fun parseReaderPages(document: Document): List<Page> {
        val urls = readerAreaImages(document).ifEmpty { tsReaderImages(document) }
        return urls.mapIndexed { index, url -> Page(index, imageUrl = url) }
    }

    /**
     * Chapter images sit inside `#readerarea noscript`, which jsoup does
     * not parse into elements. Read the noscript content as text (or,
     * failing that, the serialised HTML around it, unescaped) and pull
     * the image sources out of it.
     */
    private fun readerAreaImages(document: Document): List<String> {
        val noscript = document.selectFirst("#readerarea noscript")
        val candidates = listOfNotNull(
            noscript?.data()?.takeIf { it.isNotBlank() },
            noscript?.wholeText()?.takeIf { it.isNotBlank() },
            readerAreaHtml(document),
        )
        val found = candidates.flatMap { IMG_SRC_REGEX.findAll(it).map { match -> match.groupValues[1] } }
        if (found.isNotEmpty()) return found
        return document.select("#readerarea img")
            .map { it.attr("src") }
            .filter { it.isNotBlank() }
    }

    private fun readerAreaHtml(document: Document): String? {
        val html = document.html()
        val start = html.indexOf("id=\"readerarea\"")
        val end = html.indexOf("readerarea-loading", start.coerceAtLeast(0))
        if (start < 0 || end <= start) return null
        return html.substring(start, end).replace("&lt;", "<").replace("&gt;", ">")
    }

    /** Fallback: image list embedded in the `ts_reader.run({...})` JSON. */
    private fun tsReaderImages(document: Document): List<String> {
        val html = document.html().replace("\\\"", "\"").replace("\\/", "/")
        val imagesJson = Regex(""""images":\[(.*?)\]""").find(html)?.groupValues?.getOrNull(1)
            ?: return emptyList()
        return Regex(""""(https?://[^"]+)"""").findAll(imagesJson)
            .map { it.groupValues[1] }
            .toList()
    }

    private fun stripHost(url: String): String =
        url.replace(Regex("^https?://[^/]+"), "")

    private fun parseChapterDate(text: String): Long {
        return try {
            SimpleDateFormat("d MMMM yyyy", Locale("id", "ID")).parse(text)?.time ?: 0L
        } catch (_: ParseException) {
            0L
        }
    }

    private companion object {
        val IMG_SRC_REGEX = Regex("""src=['"]([^'"]+)['"]""")
    }
}
