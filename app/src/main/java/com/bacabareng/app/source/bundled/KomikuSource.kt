package com.bacabareng.app.source.bundled

import com.bacabareng.app.source.model.FilterList
import com.bacabareng.app.source.model.MangasPage
import com.bacabareng.app.source.model.Page
import com.bacabareng.app.source.model.SChapter
import com.bacabareng.app.source.model.SManga
import com.bacabareng.app.source.model.SMangaUpdate
import java.net.URLEncoder
import org.jsoup.nodes.Document

/**
 * Komiku — BUKAN tema WordPress klasik: frontend Next.js di atas konten
 * WordPress (gambar di `content.komiku.me` / `cdnkomiku.xyz`).
 *
 * Keyakinan: Terverifikasi-curl (HTML mentah diambil 2026-12-06).
 * Daftar dari payload RSC halaman `/browse` (`"items":[{comic...}]`,
 * `"total":6673`, 20 item per halaman); detail dari payload RSC halaman
 * `/manga/<slug>` (`"comic":{...},"chapters":[...]`); halaman baca dari
 * DOM `.rd-page img` (fallback payload RSC `"pages":[...]`).
 *
 * Endpoint terverifikasi: `/browse?sort=popular&page=` mengubah isi
 * (populer), `/browse?page=` (terbaru), `/browse?q=<query>` (cari,
 * total menyusut jadi 14 untuk `swordmaster`).
 */
class KomikuSource : WordPressMangaSource() {

    override val name: String = "Komiku"

    override val baseUrl: String = "https://01.komiku.asia"

    override val lang: String = "id"

    override fun popularMangaUrl(page: Int): String = "$baseUrl/browse?sort=popular&page=$page"

    override fun latestUpdatesUrl(page: Int): String = "$baseUrl/browse?page=$page"

    override fun searchMangaUrl(page: Int, query: String): String =
        "$baseUrl/browse?q=${URLEncoder.encode(query, "UTF-8")}&page=$page"

    override suspend fun getPopularManga(page: Int): MangasPage =
        parseKomikuList(fetchDocument(popularMangaUrl(page)), page)

    override suspend fun getLatestUpdates(page: Int): MangasPage =
        parseKomikuList(fetchDocument(latestUpdatesUrl(page)), page)

    override suspend fun getSearchManga(page: Int, query: String, filters: FilterList): MangasPage =
        parseKomikuList(fetchDocument(searchMangaUrl(page, query)), page)

    override suspend fun getMangaUpdate(
        manga: SManga,
        chapters: List<SChapter>,
        fetchDetails: Boolean,
        fetchChapters: Boolean,
    ): SMangaUpdate {
        val document = fetchDocument(baseUrl + manga.url)
        val updatedManga = if (fetchDetails) parseKomikuDetails(document, manga) else manga
        val updatedChapters = if (fetchChapters) parseKomikuChapters(document, manga) else chapters
        return SMangaUpdate(updatedManga, updatedChapters)
    }

    override suspend fun getPageList(chapter: SChapter): List<Page> =
        parseKomikuPages(fetchDocument(baseUrl + chapter.url))

    internal fun parseKomikuList(document: Document, page: Int = 1): MangasPage {
        val payload = rscPayload(document)
        val matches = ITEM_REGEX.findAll(payload).toList()
        val mangas = matches.map { match ->
            val after = match.range.last
            val nextSlug = payload.indexOf("\"slug\":\"", after).takeIf { it >= 0 } ?: payload.length
            val rest = payload.substring(after, minOf(nextSlug, after + 2000))
            val cover = Regex(""""coverUrl":"([^"]+)"""").find(rest)?.groupValues?.getOrNull(1)
            SManga.create().apply {
                url = "/manga/${match.groupValues[1]}"
                title = match.groupValues[2]
                thumbnail_url = cover
            }
        }
        val total = Regex(""""total":(\d+)""").find(payload)?.groupValues?.getOrNull(1)?.toIntOrNull()
        val hasNextPage = if (total != null) page * PAGE_SIZE < total else mangas.size == PAGE_SIZE
        return MangasPage(mangas, hasNextPage)
    }

    internal fun parseKomikuDetails(document: Document, manga: SManga): SManga {
        val payload = rscPayload(document)
        val comic = Regex("\"comic\":\\{(.*?)\\},\"chapters\":")
            .find(payload)?.groupValues?.getOrNull(1)
            ?: return manga.copy().apply { initialized = true }
        fun field(name: String): String? =
            Regex(""""$name":"([^"]*)"""").find(comic)?.groupValues?.getOrNull(1)
        val genres = Regex(""""genres":\[([^\]]*)\]""").find(comic)?.groupValues?.getOrNull(1)
            ?.let { genresJson ->
                Regex(""""([^"]+)"""").findAll(genresJson).map { it.groupValues[1] }.joinToString(", ")
            }
        return manga.copy().apply {
            title = field("title")?.ifEmpty { null } ?: title
            author = field("author")
            artist = field("artist")
            description = field("synopsis")
            genre = genres?.ifEmpty { null }
            status = when (field("status")) {
                "Ongoing" -> SManga.ONGOING
                "Completed" -> SManga.COMPLETED
                else -> SManga.UNKNOWN
            }
            thumbnail_url = field("coverUrl") ?: thumbnail_url
            initialized = true
        }
    }

    internal fun parseKomikuChapters(document: Document, manga: SManga): List<SChapter> {
        val payload = rscPayload(document)
        val slug = manga.url.substringAfterLast("/").substringBefore("?")
        val chaptersJson = Regex(""""chapters":\[(.*?)\]""")
            .find(payload)?.groupValues?.getOrNull(1) ?: return emptyList()
        return CHAPTER_REGEX.findAll(chaptersJson).map { match ->
            val number = match.groupValues[1]
            val title = match.groupValues[2]
            SChapter.create().apply {
                url = "/read/id/$slug/ch$number-${match.groupValues[4]}"
                name = title
                chapter_number = number.toFloatOrNull() ?: parseChapterNumber(title)
                date_upload = match.groupValues[3].toLongOrNull() ?: 0L
            }
        }.toList()
    }

    internal fun parseKomikuPages(document: Document): List<Page> {
        val domImages = document.select(".rd-page img")
            .map { it.attr("data-src").ifEmpty { it.attr("src") } }
            .filter { it.isNotBlank() }
        if (domImages.isNotEmpty()) {
            return domImages.mapIndexed { index, url -> Page(index, imageUrl = url) }
        }
        val payload = rscPayload(document)
        return Regex(""""url":"(https?://[^"]+)"""")
            .findAll(
                Regex(""""pages":\[(.*?)\]""").find(payload)?.groupValues?.getOrNull(1).orEmpty(),
            )
            .mapIndexed { index, match -> Page(index, imageUrl = match.groupValues[1]) }
            .toList()
    }

    /**
     * The RSC flight payload lives inside `<script>` tags with its quotes
     * escaped (`\"`, sometimes `\\"` after double encoding). Join all
     * script data and unescape so the field regexes can match.
     */
    private fun rscPayload(document: Document): String {
        val raw = document.select("script").joinToString("\n") { it.data() }
        return raw.replace("\\\\\"", "\"").replace("\\\"", "\"").replace("\\/", "/")
    }

    private companion object {
        const val PAGE_SIZE = 20

        val ITEM_REGEX = Regex(""""slug":"([^"]+)","title":"([^"]+)"""")

        val CHAPTER_REGEX =
            Regex("""\{"n":(\d+),"title":"([^"]+)","releasedLabel":"[^"]*","releasedAt":(\d+),"id":(\d+)\}""")
    }
}
