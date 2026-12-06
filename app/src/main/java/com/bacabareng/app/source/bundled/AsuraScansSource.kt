package com.bacabareng.app.source.bundled

import com.bacabareng.app.source.model.FilterList
import com.bacabareng.app.source.model.MangasPage
import com.bacabareng.app.source.model.Page
import com.bacabareng.app.source.model.SChapter
import com.bacabareng.app.source.model.SManga
import com.bacabareng.app.source.model.SMangaUpdate
import org.jsoup.nodes.Document
import java.net.URLEncoder

/**
 * Asura Scans — custom site (Astro), Bahasa Inggris.
 *
 * Keyakinan: sebagian Terverifikasi-curl (2026-12-06), sebagian
 * Belum-terverifikasi. Yang terverifikasi dari HTML mentah yang di-curl:
 * katalog browse (`div.series-card` berisi `a[href^=/comics/]` + `img`
 * cover `cdn.asurascans.com/asura-images/covers/...` + `h3` judul + badge
 * status `span.capitalize`, 40 kartu per halaman, paginasi
 * `/browse/comics?page=N`); urutan populer berubah dengan
 * `?sort=popular` (kartu pertama Damn Reincarnation, Overgeared,
 * Murim Login — berbeda dari urutan default); cari
 * `?search=overgeared` mengembalikan kartu yang sama dua kali, maka
 * hasil di-dedupe berdasarkan URL; carousel Trending di homepage
 * (`div.embla-trending__slide a[href^=/comics/]` + `img` + `span`
 * judul); dan pola tautan chapter di baris Latest Updates homepage
 * (`a[href=/comics/<slug>/chapter/<n>]` berteks "Chapter N").
 *
 * Yang Belum-terverifikasi: halaman detail dan halaman baca
 * mengembalikan halaman Cloudflare "Just a moment..." (403) ke curl —
 * baik dengan UA mobile maupun desktop, dengan maupun tanpa cookie
 * homepage dan Referer — sehingga selector detail/chapter/halaman di
 * bawah ini tidak bisa dikonfirmasi dari HTML mentah. Parsernya memakai
 * pola URL yang terbukti di atas (`/comics/<slug>`,
 * `/comics/<slug>/chapter/<n>`, cover `asura-images/covers`) plus
 * selector generik (`h1`, `a[href^=/browse?genres=]`). Aplikasi membawa
 * [com.bacabareng.app.network.interceptor.CloudflareInterceptor] yang
 * menyelesaikan challenge Cloudflare lewat WebView, jadi halaman-halaman
 * ini berkemungkinan termuat saat runtime — tetapi itu belum terbukti
 * dan WAJIB diverifikasi di perangkat sebelum sumber ini diandalkan.
 */
class AsuraScansSource : BundledHttpSource() {

    override val name: String = "Asura Scans"

    override val baseUrl: String = "https://www.asurascans.com"

    override val lang: String = "en"

    override suspend fun getPopularManga(page: Int): MangasPage =
        parseBrowseGrid(fetchDocument(popularMangaUrl(page)), page)

    override suspend fun getLatestUpdates(page: Int): MangasPage =
        parseBrowseGrid(fetchDocument(latestUpdatesUrl(page)), page)

    override suspend fun getSearchManga(page: Int, query: String, filters: FilterList): MangasPage =
        parseBrowseGrid(fetchDocument(searchMangaUrl(page, query)), page)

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

    private fun popularMangaUrl(page: Int): String = "$baseUrl/browse/comics?sort=popular&page=$page"

    private fun latestUpdatesUrl(page: Int): String = "$baseUrl/browse/comics?page=$page"

    private fun searchMangaUrl(page: Int, query: String): String {
        val encodedQuery = URLEncoder.encode(query, "UTF-8")
        return "$baseUrl/browse/comics?search=$encodedQuery&page=$page"
    }

    /**
     * Browse grid cards. Falls back to the homepage Trending slides
     * (same `a[href^=/comics/]` + cover `img` shape) when no grid cards
     * are present. Search results render a card twice, so URLs are
     * de-duplicated.
     */
    internal fun parseBrowseGrid(document: Document, page: Int): MangasPage {
        val seen = mutableSetOf<String>()
        val fromGrid = document.select("div.series-card").mapNotNull { card ->
            mangaFromCard(card.selectFirst("a[href^=/comics/]"), card, seen)
        }
        val mangas = if (fromGrid.isNotEmpty()) {
            fromGrid
        } else {
            document.select("div.embla-trending__slide a[href^=/comics/]").mapNotNull { link ->
                val href = link.attr("href")
                if (!seen.add(href)) return@mapNotNull null
                val title = link.selectFirst("span")?.text()?.trim()
                    ?: link.selectFirst("img")?.attr("alt")?.trim().orEmpty()
                if (title.isBlank()) return@mapNotNull null
                SManga.create().apply {
                    url = href
                    this.title = title
                    thumbnail_url = link.selectFirst("img")?.attr("src")?.ifEmpty { null }
                }
            }
        }
        val hasNextPage = document.select("a[href]").any {
            Regex("""[?&]page=${page + 1}([&#]|$)""").containsMatchIn(it.attr("href"))
        }
        return MangasPage(mangas, hasNextPage)
    }

    private fun mangaFromCard(
        link: org.jsoup.nodes.Element?,
        card: org.jsoup.nodes.Element,
        seen: MutableSet<String>,
    ): SManga? {
        if (link == null) return null
        val href = link.attr("href")
        if (href.isBlank() || !seen.add(href)) return null
        val title = card.selectFirst("h3")?.text()?.trim()
            ?: link.selectFirst("img")?.attr("alt")?.trim().orEmpty()
        if (title.isBlank()) return null
        return SManga.create().apply {
            url = href
            this.title = title
            thumbnail_url = card.selectFirst("img")?.attr("src")?.ifEmpty { null }
            status = when (card.selectFirst("span.capitalize")?.text()?.trim()?.lowercase()) {
                "ongoing" -> SManga.ONGOING
                "completed" -> SManga.COMPLETED
                else -> SManga.UNKNOWN
            }
        }
    }

    /**
     * Detail — Belum-terverifikasi (halaman detail dihalangi Cloudflare
     * saat di-curl; lihat KDoc kelas). Judul dari `h1`, cover dari
     * `img` yang memakai CDN cover yang sama dengan kartu katalog,
     * genre dari tautan `a[href^=/browse?genres=]`.
     */
    internal fun parseDetails(document: Document, manga: SManga): SManga {
        return manga.copy().apply {
            title = document.selectFirst("h1")?.text()?.trim().orEmpty().ifEmpty { title }
            thumbnail_url = document.selectFirst("img[src*=asura-images/covers]")
                ?.attr("src")?.ifEmpty { null } ?: thumbnail_url
            genre = document.select("a[href^=\"/browse?genres=\"]")
                .map { it.text().trim() }.filter { it.isNotEmpty() }.distinct()
                .joinToString(", ").ifEmpty { null }
            initialized = true
        }
    }

    /**
     * Chapter list — Belum-terverifikasi (lihat KDoc kelas). Pola
     * tautannya terbukti dari baris Latest Updates di homepage:
     * `a[href=/comics/<slug>/chapter/<n>]` berteks "Chapter N".
     */
    internal fun parseChapters(document: Document): List<SChapter> {
        val seen = mutableSetOf<String>()
        return document.select("a[href*=/chapter/]").mapNotNull { link ->
            val href = link.attr("href")
            if (href.isBlank() || !seen.add(href)) return@mapNotNull null
            val text = link.text().trim()
            val numberText = Regex("""(\d+(?:\.\d+)?)""").find(text)?.value
                ?: href.substringAfterLast("/").takeIf { it.toFloatOrNull() != null }
                ?: return@mapNotNull null
            SChapter.create().apply {
                url = href.removePrefix(baseUrl)
                name = text.ifEmpty { "Chapter $numberText" }
                chapter_number = numberText.toFloatOrNull() ?: parseChapterNumber(name)
            }
        }
    }

    /**
     * Reading pages — Belum-terverifikasi (lihat KDoc kelas). Heuristik
     * generik: semua `img` HTTP kecuali aset UI yang terbukti dari
     * homepage (logo, avatar default, cover seri).
     */
    internal fun parsePageList(document: Document): List<Page> {
        return document.select("img[src^=http]")
            .filter { img ->
                val src = img.attr("src")
                "logo" !in src && "default-pp" !in src && "/covers/" !in src
            }
            .mapIndexed { index, img ->
                Page(index, imageUrl = img.attr("data-src").ifEmpty { img.attr("src") })
            }
            .filter { it.imageUrl?.isNotBlank() == true }
    }
}
