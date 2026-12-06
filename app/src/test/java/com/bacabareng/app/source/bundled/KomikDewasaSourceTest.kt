package com.bacabareng.app.source.bundled

import com.bacabareng.app.source.model.SManga
import io.kotest.matchers.shouldBe
import java.time.LocalDate
import java.time.ZoneId
import org.jsoup.Jsoup
import org.junit.jupiter.api.Test

/**
 * Fixture: cuplikan nyata dari https://komikdewasa.mom dan halaman
 * detail/chapter-nya, diambil 2026-12-06, dipangkas seminimal mungkin.
 * Tidak ada live fetch.
 */
class KomikDewasaSourceTest {

    private val source = KomikDewasaSource()

    private val listHtml = """
        <html><body>
        <div class="bs"><div class="bsx">
        <a href="https://komikdewasa.mom/komik/kelas-rahasia-tanpa-sensor/" title="Kelas Rahasia Tanpa Sensor">
        <div class="limit"><img src="https://i1.wp.com/cdn5.fajarsumatera.com/images/k/kelas-rahasia-tanpa-sensor/thumbnail.jpg?resize=285,425" class="ts-post-image wp-post-image attachment-full size-full" /></div>
        <div class="bigor"><div class="tt">Kelas Rahasia Tanpa Sensor</div>
        <div class="adds"><div class="epxs">Chapter 167</div><div class="numscore">8.0</div></div></div>
        </a></div></div>
        <div class="bs"><div class="bsx">
        <a href="https://komikdewasa.mom/komik/suami-bibi/" title="Suami Bibi">
        <div class="limit"><img src="https://i1.wp.com/cdn5.fajarsumatera.com/images/k/suami-bibi/thumbnail.jpg?resize=285,425" class="ts-post-image wp-post-image attachment-full size-full" /></div>
        <div class="bigor"><div class="tt">Suami Bibi</div>
        <div class="adds"><div class="epxs">Chapter 12</div><div class="numscore">7.5</div></div></div>
        </a></div></div>
        <div class="pagination"><a class="next page-numbers" href="https://komikdewasa.mom/page/2/">Next</a></div>
        </body></html>
    """.trimIndent()

    private val detailHtml = """
        <html><body>
        <div class="seriestucon"><div class="seriestuhead">
        <h1 class="entry-title">Kelas Rahasia Tanpa Sensor</h1>
        <div class="entry-content entry-content-single"><p>Secret Class Uncensor versi gak pake sensor putih Cek Terbaru dan Terupdate ya tanpa ketinggalan Chapter selanjutnya.</p></div>
        </div>
        <div class="seriestucont"><div class="seriestucontl"><div class="thumb">
        <img src="https://i1.wp.com/cdn5.fajarsumatera.com/images/k/kelas-rahasia-tanpa-sensor/thumbnail.jpg" class="attachment- size- wp-post-image" />
        </div></div></div>
        <table class="infotable"><tbody>
        <tr><td>Status</td><td>Ongoing</td></tr>
        <tr><td>Type</td><td>Manhwa</td></tr>
        <tr><td>Author</td><td>Wang Kang Cheol</td></tr>
        <tr><td>Artist</td><td>Wang Kang Cheol</td></tr>
        </tbody></table>
        <div class="seriestugenre"><a href="https://komikdewasa.mom/genres/adult/" rel="tag">Adult</a> <a href="https://komikdewasa.mom/genres/harem/" rel="tag">Harem</a></div>
        <div class="eplister" id="chapterlist"><ul>
        <li data-num="167"><div class="chbox"><div class="eph-num">
        <a href="https://komikdewasa.mom/kelas-rahasia-tanpa-sensor-chapter-167/"><span class="chapternum">Chapter 167</span><span class="chapterdate">20 Mei 2026</span></a>
        </div></div></li>
        <li data-num="166"><div class="chbox"><div class="eph-num">
        <a href="https://komikdewasa.mom/kelas-rahasia-tanpa-sensor-chapter-166/"><span class="chapternum">Chapter 166</span><span class="chapterdate">20 Mei 2026</span></a>
        </div></div></li>
        </ul></div>
        </div>
        </body></html>
    """.trimIndent()

    private val chapterHtml = """
        <html><body>
        <div class="readercontent"><div class="wrapper"><div class="chapterbody"><div class="postarea">
        <h1 class="entry-title">Kelas Rahasia Tanpa Sensor Chapter 167</h1>
        <div id="readerarea"><noscript><p><img src='http://img2.linksaya.com/uploads/manga-images/k/kelas-rahasia-tanpa-sensor/chapter-167/1.jpg' /><br /> <img src='http://img2.linksaya.com/uploads/manga-images/k/kelas-rahasia-tanpa-sensor/chapter-167/2.jpg' /><br /> <img src='http://img2.linksaya.com/uploads/manga-images/k/kelas-rahasia-tanpa-sensor/chapter-167/3.jpg' /></p></noscript></div>
        <div id="readerarea-loading"><img src="https://komikdewasa.mom/wp-content/themes/mangareader/assets/img/readerarea.svg" /></div>
        </div></div></div></div>
        </body></html>
    """.trimIndent()

    @Test
    fun `parseReaderList finds cards with clean titles`() {
        val page = source.parseReaderList(Jsoup.parse(listHtml))

        page.mangas.size shouldBe 2
        page.mangas[0].title shouldBe "Kelas Rahasia Tanpa Sensor"
        page.mangas[0].url shouldBe "/komik/kelas-rahasia-tanpa-sensor/"
        page.mangas[0].thumbnail_url shouldBe
            "https://i1.wp.com/cdn5.fajarsumatera.com/images/k/kelas-rahasia-tanpa-sensor/thumbnail.jpg?resize=285,425"
        page.mangas[1].title shouldBe "Suami Bibi"
        page.hasNextPage shouldBe true
    }

    @Test
    fun `parseReaderDetails and parseReaderChapters read infotable and chapterlist`() {
        val manga = SManga.create().apply {
            url = "/komik/kelas-rahasia-tanpa-sensor/"
            title = "Kelas Rahasia Tanpa Sensor"
        }
        val document = Jsoup.parse(detailHtml)

        val details = source.parseReaderDetails(document, manga)
        details.title shouldBe "Kelas Rahasia Tanpa Sensor"
        details.author shouldBe "Wang Kang Cheol"
        details.artist shouldBe "Wang Kang Cheol"
        details.description shouldBe
            "Secret Class Uncensor versi gak pake sensor putih Cek Terbaru dan Terupdate ya tanpa ketinggalan Chapter selanjutnya."
        details.genre shouldBe "Adult, Harem"
        details.status shouldBe SManga.ONGOING
        details.thumbnail_url shouldBe
            "https://i1.wp.com/cdn5.fajarsumatera.com/images/k/kelas-rahasia-tanpa-sensor/thumbnail.jpg"

        val chapters = source.parseReaderChapters(document)
        chapters.size shouldBe 2
        chapters[0].name shouldBe "Chapter 167"
        chapters[0].url shouldBe "/kelas-rahasia-tanpa-sensor-chapter-167/"
        chapters[0].chapter_number shouldBe 167f
        chapters[0].date_upload shouldBe
            LocalDate.of(2026, 5, 20).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        chapters[1].name shouldBe "Chapter 166"
        chapters[1].chapter_number shouldBe 166f
    }

    @Test
    fun `parseReaderPages reads images from readerarea noscript`() {
        val pages = source.parseReaderPages(Jsoup.parse(chapterHtml))

        pages.size shouldBe 3
        pages[0].imageUrl shouldBe
            "http://img2.linksaya.com/uploads/manga-images/k/kelas-rahasia-tanpa-sensor/chapter-167/1.jpg"
        pages[2].imageUrl shouldBe
            "http://img2.linksaya.com/uploads/manga-images/k/kelas-rahasia-tanpa-sensor/chapter-167/3.jpg"
    }
}
