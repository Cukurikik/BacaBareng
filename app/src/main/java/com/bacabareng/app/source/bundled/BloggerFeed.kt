package com.bacabareng.app.source.bundled

import com.bacabareng.app.source.model.SChapter
import com.bacabareng.app.source.model.SManga
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import java.net.URLDecoder
import java.time.OffsetDateTime

/**
 * Pure parsing for the Blogger JSON feed (`/feeds/posts/default?...&alt=json`).
 *
 * Both Blogger sites in this package use the same custom template, which
 * does not render the standard `.post-outer` / `.post-body` structure in
 * static HTML (verified with curl 2026-12-06: 0 occurrences on either
 * site, desktop and mobile user-agents alike). What the template does
 * render server-side is the Popular Posts widget (`section.post`) and the
 * "Postingan Terbaru" cards; everything else — search results, synopsis,
 * chapter lists — is filled in by JavaScript from this JSON feed, whose
 * `<script src='/feeds/...'>` tags are present in the fetched HTML. The
 * feed is Blogger's own public data endpoint, so parsing it is parsing
 * what the site itself loads.
 */
internal object BloggerFeed {

    private val jsonParser = Json { ignoreUnknownKeys = true }

    internal data class Entry(
        val title: String,
        val url: String,
        val thumbnailUrl: String?,
        val publishedMillis: Long,
        val categories: List<String>,
        val contentHtml: String?,
    )

    internal data class FeedPage(val entries: List<Entry>, val totalResults: Int)

    internal fun parse(json: String): FeedPage {
        val feed = try {
            jsonParser.parseToJsonElement(json).jsonObject["feed"]?.jsonObject
        } catch (_: Exception) {
            null
        } ?: return FeedPage(emptyList(), 0)
        val totalResults = feed["openSearch\$totalResults"]
            ?.jsonObject?.get("\$t")?.jsonPrimitive?.contentOrNull?.toIntOrNull() ?: 0
        val entries = feed["entry"]?.jsonArray?.mapNotNull { element ->
            runCatching { parseEntry(element.jsonObject) }.getOrNull()
        }.orEmpty()
        return FeedPage(entries, totalResults)
    }

    private fun parseEntry(obj: kotlinx.serialization.json.JsonObject): Entry? {
        val title = obj["title"]?.jsonObject?.get("\$t")?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        if (title.isEmpty()) return null
        val url = obj["link"]?.jsonArray
            ?.mapNotNull { runCatching { it.jsonObject }.getOrNull() }
            ?.firstOrNull { it["rel"]?.jsonPrimitive?.contentOrNull == "alternate" }
            ?.get("href")?.jsonPrimitive?.contentOrNull.orEmpty()
        if (url.isEmpty()) return null
        val thumbnail = obj["media\$thumbnail"]?.jsonObject?.get("url")
            ?.jsonPrimitive?.contentOrNull
            // The feed only carries a 72px thumbnail; the same image is served
            // by the site itself at larger sizes (s200/s450 in its own HTML),
            // so ask for the 400px variant of the same URL.
            ?.replace("/s72-c/", "/s400/")
        val published = parsePublishedMillis(
            obj["published"]?.jsonObject?.get("\$t")?.jsonPrimitive?.contentOrNull,
        )
        val categories = obj["category"]?.jsonArray
            ?.mapNotNull { runCatching { it.jsonObject["term"]?.jsonPrimitive?.contentOrNull }.getOrNull() }
            .orEmpty()
        val content = obj["content"]?.jsonObject?.get("\$t")?.jsonPrimitive?.contentOrNull
        return Entry(title, url, thumbnail, published, categories, content)
    }

    /** Chapter posts carry the `Chapter` label; series posts do not. */
    internal fun isChapter(entry: Entry): Boolean =
        entry.categories.any { it.equals("Chapter", ignoreCase = true) }

    internal fun mangaFromEntry(entry: Entry, baseUrl: String): SManga {
        return SManga.create().apply {
            url = entry.url.removePrefix(baseUrl)
            title = entry.title
            thumbnail_url = entry.thumbnailUrl
        }
    }

    internal fun chapterFromEntry(entry: Entry, baseUrl: String): SChapter {
        return SChapter.create().apply {
            url = entry.url.removePrefix(baseUrl)
            name = entry.title
            chapter_number = chapterNumber(entry.title)
            date_upload = entry.publishedMillis
        }
    }

    internal fun chapterNumber(name: String): Float {
        return Regex("""(\d+(?:\.\d+)?)""").findAll(name).lastOrNull()?.value?.toFloatOrNull() ?: 0f
    }

    internal fun parsePublishedMillis(text: String?): Long {
        if (text.isNullOrBlank()) return 0L
        return runCatching { OffsetDateTime.parse(text).toInstant().toEpochMilli() }.getOrDefault(0L)
    }

    /**
     * The label whose feed lists a series' chapters, taken from the
     * `<script src='/feeds/posts/default/-/<label>?...&callback=chapterlist|autolist'>`
     * tag the detail page itself loads. Returns null when the page has no
     * such script (e.g. a standalone chapter post).
     */
    internal fun chapterFeedLabel(document: Document): String? {
        val src = document.select("script[src*=/feeds/posts/default/-/]")
            .map { it.attr("src") }
            .firstOrNull { it.contains("callback=chapterlist") || it.contains("callback=autolist") }
            ?: return null
        val encoded = src.substringAfter("/feeds/posts/default/-/", "").substringBefore("?").substringBefore("&")
        if (encoded.isBlank()) return null
        return runCatching { URLDecoder.decode(encoded, "UTF-8") }.getOrNull()
    }

    /**
     * Whether two spellings are the same series title. Blogger spells one
     * title three ways on the same page: the `<h1>` ("Cry, or Better Yet,
     * Beg"), the label link text ("Cry or Better Yet, Beg") and the
     * label-feed URL segment ("Cry or Better Yet Beg"). Comparing
     * letters-and-digits only, lowercased, treats them as one title, so
     * the series' own label is kept out of the genre list.
     */
    internal fun sameTitle(a: String, b: String): Boolean {
        fun normalized(text: String) = text.filter { it.isLetterOrDigit() }.lowercase()
        return normalized(a) == normalized(b)
    }

    /**
     * Synopsis text from a series post's feed content. Prefers the
     * `#synopsis` paragraph when present; when the site itself marks it
     * empty ("Kosong.") there is no synopsis to return, and the remaining
     * body text is only the info table, so null is returned instead of
     * that junk. Without a `#synopsis` element the whole body text is
     * used (script/style content is excluded by Jsoup's `text()`).
     */
    internal fun descriptionFromContent(contentHtml: String?): String? {
        if (contentHtml.isNullOrBlank()) return null
        val body = Jsoup.parse(contentHtml).body() ?: return null
        val synopsis = body.selectFirst("#synopsis")?.text()?.trim()
        if (synopsis != null) {
            if (synopsis.isBlank() || synopsis.equals("Kosong.", ignoreCase = true)) return null
            return synopsis.take(2000)
        }
        return body.text().trim().take(2000).ifEmpty { null }
    }
}
