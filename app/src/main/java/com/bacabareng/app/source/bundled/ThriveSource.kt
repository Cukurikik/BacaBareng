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
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Thrive — Next.js, data MangaDex (cover `uploads.mangadex.org`, cache
 * `cdn.thrive.moe`), Bahasa Indonesia.
 *
 * Keyakinan: Terverifikasi-curl (2026-12-06). Homepage, halaman detail,
 * halaman baca, dan halaman cari di-curl mentah. Yang terverifikasi:
 * bagian "Update Terbaru" (108 kartu) dan "Populer" (50 kartu) di
 * homepage — kartu `div.hover:scale-105` berisi `a[href=/title/<uuid>]`
 * (cover `cdn.thrive.moe/covers/...256.jpg` + `div.line-clamp-2`
 * judul) dan, untuk terbaru, `a.text-gray-400[href=/read/<uuid>]`
 * berteks "Chapter N"; cari `/search?q=Kuroneko` menampilkan
 * "Menampilkan hasil search ..." dengan kartu yang sama (6 hasil);
 * detail (`h1` judul, `p.max-h-36` deskripsi Indonesia,
 * `h3` Status + `div.bg-green-500` "Ongoing", `h3` Tags + `div.bg-light`
 * per tag, daftar chapter `a[href=/read/<uuid>]` berisi span nama +
 * scanlator + tanggal "Dec 5, 2026"); halaman baca berisi 26
 * `img[src*=cdn.thrive.moe/data/<prefix>/<n>-<hash>.png]`.
 * Homepage tidak punya paginasi — halaman 2+ mengembalikan daftar
 * kosong.
 */
class ThriveSource : BundledHttpSource() {

    override val name: String = "Thrive"

    override val baseUrl: String = "https://thrive.moe"

    override val lang: String = "id"

    override suspend fun getPopularManga(page: Int): MangasPage {
        if (page > 1) return MangasPage(emptyList(), false)
        return parseSection(fetchDocument(baseUrl), "Populer")
    }

    override suspend fun getLatestUpdates(page: Int): MangasPage {
        if (page > 1) return MangasPage(emptyList(), false)
        return parseSection(fetchDocument(baseUrl), "Update Terbaru")
    }

    override suspend fun getSearchManga(page: Int, query: String, filters: FilterList): MangasPage {
        if (page > 1) return MangasPage(emptyList(), false)
        val encodedQuery = URLEncoder.encode(query, "UTF-8")
        return parseSearchResults(fetchDocument("$baseUrl/search?q=$encodedQuery"))
    }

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

    /**
     * A homepage section: the `h2` with the given heading, whose next
     * sibling is the horizontal scroller holding the cards.
     */
    internal fun parseSection(document: Document, heading: String): MangasPage {
        val header = document.select("h2").firstOrNull { it.text().trim() == heading }
            ?: return MangasPage(emptyList(), false)
        val scroller = header.nextElementSibling() ?: return MangasPage(emptyList(), false)
        val mangas = scroller.select("a[href^=/title/]").mapNotNull { mangaFromTitleLink(it) }
        return MangasPage(mangas, false)
    }

    internal fun parseSearchResults(document: Document): MangasPage {
        val mangas = document.select("a[href^=/title/]").mapNotNull { mangaFromTitleLink(it) }
        return MangasPage(mangas, false)
    }

    private fun mangaFromTitleLink(link: Element): SManga? {
        val href = link.attr("href")
        if (href.isBlank()) return null
        val title = link.selectFirst("div.line-clamp-2")?.text()?.trim()
            ?: link.attr("title").trim()
                .ifEmpty { link.selectFirst("img")?.attr("alt")?.trim().orEmpty() }
        if (title.isBlank()) return null
        return SManga.create().apply {
            url = href.removePrefix(baseUrl)
            this.title = title
            thumbnail_url = link.selectFirst("img")?.attr("src")?.ifEmpty { null }
        }
    }

    internal fun parseDetails(document: Document, manga: SManga): SManga {
        return manga.copy().apply {
            title = document.selectFirst("h1")?.text()?.trim().orEmpty().ifEmpty { title }
            description = document.selectFirst("p.max-h-36")?.text()?.trim()?.take(2000)?.ifEmpty { null }
            thumbnail_url = document.selectFirst("img[src*=covers/]")?.attr("src")?.ifEmpty { null }
                ?: thumbnail_url
            genre = document.selectFirst("h3:contains(Tags)")?.nextElementSibling()
                ?.select("div.bg-light")?.map { it.text().trim() }?.filter { it.isNotEmpty() }
                ?.joinToString(", ")?.ifEmpty { null }
            status = document.selectFirst("h3:contains(Status)")?.nextElementSibling()?.text()?.trim()?.let {
                when {
                    it.contains("Ongoing", ignoreCase = true) -> SManga.ONGOING
                    it.contains("Completed", ignoreCase = true) -> SManga.COMPLETED
                    else -> SManga.UNKNOWN
                }
            } ?: SManga.UNKNOWN
            initialized = true
        }
    }

    /**
     * Chapter list: `a[href=/read/<uuid>]` with spans for name,
     * scanlator and date. The "Baca dari awal" link points at
     * `/read/false` and is skipped, as is any link without "Chapter"
     * in its name.
     */
    internal fun parseChapters(document: Document): List<SChapter> {
        return document.select("a[href^=/read/]").mapNotNull { link ->
            val href = link.attr("href")
            if (href == "/read/false" || href == "/read/") return@mapNotNull null
            val spans = link.select("span")
            val name = spans.firstOrNull()?.text()?.trim().orEmpty()
            if (!name.contains("Chapter", ignoreCase = true)) return@mapNotNull null
            SChapter.create().apply {
                url = href.removePrefix(baseUrl)
                this.name = name.replace(Regex("\\s+"), " ")
                chapter_number = parseChapterNumber(name)
                scanlator = spans.getOrNull(1)?.text()?.trim()?.ifEmpty { null }
                date_upload = parseChapterDate(spans.getOrNull(2)?.text()?.trim())
            }
        }
    }

    /** Reader images live under `cdn.thrive.moe/data/<prefix>/`. */
    internal fun parsePageList(document: Document): List<Page> {
        return document.select("img[src*=cdn.thrive.moe/data/]").mapIndexed { index, img ->
            Page(index, imageUrl = img.attr("src"))
        }.filter { it.imageUrl?.isNotBlank() == true }
    }

    private fun parseChapterDate(text: String?): Long {
        if (text.isNullOrBlank()) return 0L
        return runCatching {
            LocalDate.parse(text, DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH))
                .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }.getOrDefault(0L)
    }
}
