package com.bacabareng.app.source.bundled

import com.bacabareng.app.source.model.SManga
import io.kotest.matchers.shouldBe
import java.time.LocalDate
import java.time.ZoneId
import org.jsoup.Jsoup
import org.junit.jupiter.api.Test

/**
 * Fixture: cuplikan nyata dari https://komik6.mangatoon.cc (redirect ke
 * komik8.mangatoon.cc) dan halaman detail/chapter-nya, diambil
 * 2026-12-06, dipangkas seminimal mungkin. Tidak ada live fetch.
 */
class MangatoonSourceTest {

    private val source = MangatoonSource()

    private val listHtml = """
        <html><body>
        <div class="bs"><div class="bsx">
        <a href="https://komik8.mangatoon.cc/manga/ahjummas-secret-employment/" title="Ahjumma's Secret Employment">
        <div class="limit"><img src="https://i2.wp.com/manga.linksaya.com/uploads/manga-images/a/ahjummas-secret-employment/thumbnail.webp?resize=285,425" class="ts-post-image wp-post-image attachment-full size-full" /></div>
        <div class="bigor"><div class="tt">Ahjumma's Secret Employment</div>
        <div class="adds"><div class="epxs">Chapter 9</div><div class="numscore">7.00</div></div></div>
        </a></div></div>
        <div class="bs"><div class="bsx">
        <a href="https://komik8.mangatoon.cc/manga/kelas-rahasia/" title="Kelas Rahasia">
        <div class="limit"><img src="https://i1.wp.com/manga.linksaya.com/uploads/manga-images/k/kelas-rahasia/thumbnail.jpg" class="ts-post-image wp-post-image attachment-full size-full" /></div>
        <div class="bigor"><div class="tt">Kelas Rahasia</div>
        <div class="adds"><div class="epxs">Chapter 325</div><div class="numscore">7.00</div></div></div>
        </a></div></div>
        <div class="pagination"><a class="next page-numbers" href="https://komik8.mangatoon.cc/page/2/">Next</a></div>
        </body></html>
    """.trimIndent()

    private val detailHtml = """
        <html><body>
        <div class="seriestuhead"><h1 class="entry-title">Kelas Rahasia</h1>
        <div class="entry-content entry-content-single"><p>yang jelas anak di buang dan netnot ama bibinya</p></div>
        </div>
        <div class="seriestucont"><div class="seriestucontl"><div class="thumb">
        <img src="https://i1.wp.com/manga.linksaya.com/uploads/manga-images/k/kelas-rahasia/thumbnail.jpg" class="attachment- size- wp-post-image" />
        </div></div></div>
        <div class="tsinfo bixbox">
        <div class="imptdt">Status <i>Ongoing</i></div>
        <div class="imptdt">Type <a href="https://komik8.mangatoon.cc/manga/?order=title&amp;type=Manhwa">Manhwa</a></div>
        <div class="imptdt">Author <i>Wang Kang Cheol</i></div>
        <div class="imptdt">Artist <i>Mina-chan</i></div>
        </div>
        <div class="mgen"><a href="https://komik8.mangatoon.cc/genres/adult/" rel="tag">Adult</a> <a href="https://komik8.mangatoon.cc/genres/drama/" rel="tag">Drama</a></div>
        <div class="eplister" id="chapterlist"><ul>
        <li data-num="325"><div class="chbox"><div class="eph-num">
        <a href="https://komik8.mangatoon.cc/kelas-rahasia-chapter-325/"><span class="chapternum">Chapter 325</span><span class="chapterdate">28 November 2026</span></a>
        </div></div></li>
        <li data-num="324"><div class="chbox"><div class="eph-num">
        <a href="https://komik8.mangatoon.cc/kelas-rahasia-chapter-324/"><span class="chapternum">Chapter 324</span><span class="chapterdate">14 November 2026</span></a>
        </div></div></li>
        </ul></div>
        </body></html>
    """.trimIndent()

    private val chapterHtml = """
        <html><body>
        <div class="readercontent"><div class="wrapper"><div class="chapterbody"><div class="postarea">
        <h1 class="entry-title">Kelas Rahasia Chapter 325</h1>
        <div id="readerarea"><noscript><p><img src='https://manga.linksaya.com/uploads/manga-images/k/kelas-rahasia/chapter-325/1.jpeg' /><br /> <img src='https://manga.linksaya.com/uploads/manga-images/k/kelas-rahasia/chapter-325/2.jpeg' /><br /> <img src='https://manga.linksaya.com/uploads/manga-images/k/kelas-rahasia/chapter-325/3.jpeg' /></p></noscript></div>
        <div id="readerarea-loading"><img src="https://komik8.mangatoon.cc/wp-content/themes/mangareader/assets/img/readerarea.svg" /></div>
        </div></div></div></div>
        </body></html>
    """.trimIndent()

    private val tsReaderHtml = """
        <html><body><script>
        ts_reader.run({"post_id":30928,"noimagehtml":"<center><h4>NO IMAGE YET<\/h4><\/center>","prevUrl":"https:\/\/komik8.mangatoon.cc\/kelas-rahasia-chapter-324\/","nextUrl":"","mode":"full","sources":[{"source":"Server 1","images":["https:\/\/manga.linksaya.com\/uploads\/manga-images\/k\/kelas-rahasia\/chapter-325\/1.jpeg","https:\/\/manga.linksaya.com\/uploads\/manga-images\/k\/kelas-rahasia\/chapter-325\/2.jpeg"]}],"lazyload":false});
        </script></body></html>
    """.trimIndent()

    @Test
    fun `parseReaderList finds cards with clean titles and hostless urls`() {
        val page = source.parseReaderList(Jsoup.parse(listHtml))

        page.mangas.size shouldBe 2
        page.mangas[0].title shouldBe "Ahjumma's Secret Employment"
        page.mangas[0].url shouldBe "/manga/ahjummas-secret-employment/"
        page.mangas[0].thumbnail_url shouldBe
            "https://i2.wp.com/manga.linksaya.com/uploads/manga-images/a/ahjummas-secret-employment/thumbnail.webp?resize=285,425"
        page.mangas[1].title shouldBe "Kelas Rahasia"
        page.mangas[1].url shouldBe "/manga/kelas-rahasia/"
        page.hasNextPage shouldBe true
    }

    @Test
    fun `parseReaderDetails and parseReaderChapters read tsinfo and chapterlist`() {
        val manga = SManga.create().apply {
            url = "/manga/kelas-rahasia/"
            title = "Kelas Rahasia"
        }
        val document = Jsoup.parse(detailHtml)

        val details = source.parseReaderDetails(document, manga)
        details.title shouldBe "Kelas Rahasia"
        details.author shouldBe "Wang Kang Cheol"
        details.artist shouldBe "Mina-chan"
        details.description shouldBe "yang jelas anak di buang dan netnot ama bibinya"
        details.genre shouldBe "Adult, Drama"
        details.status shouldBe SManga.ONGOING
        details.thumbnail_url shouldBe
            "https://i1.wp.com/manga.linksaya.com/uploads/manga-images/k/kelas-rahasia/thumbnail.jpg"

        val chapters = source.parseReaderChapters(document)
        chapters.size shouldBe 2
        chapters[0].name shouldBe "Chapter 325"
        chapters[0].url shouldBe "/kelas-rahasia-chapter-325/"
        chapters[0].chapter_number shouldBe 325f
        chapters[0].date_upload shouldBe
            LocalDate.of(2026, 11, 28).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        chapters[1].name shouldBe "Chapter 324"
        chapters[1].chapter_number shouldBe 324f
    }

    @Test
    fun `parseReaderPages reads images from readerarea noscript`() {
        val pages = source.parseReaderPages(Jsoup.parse(chapterHtml))

        pages.size shouldBe 3
        pages[0].imageUrl shouldBe
            "https://manga.linksaya.com/uploads/manga-images/k/kelas-rahasia/chapter-325/1.jpeg"
        pages[2].imageUrl shouldBe
            "https://manga.linksaya.com/uploads/manga-images/k/kelas-rahasia/chapter-325/3.jpeg"
    }

    @Test
    fun `parseReaderPages falls back to ts_reader json`() {
        val pages = source.parseReaderPages(Jsoup.parse(tsReaderHtml))

        pages.size shouldBe 2
        pages[1].imageUrl shouldBe
            "https://manga.linksaya.com/uploads/manga-images/k/kelas-rahasia/chapter-325/2.jpeg"
    }
}
