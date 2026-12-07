package com.bacabareng.app.ui.reader.loader

import bacabareng.data.cache.ChapterCache
import bacabareng.domain.chapter.model.Chapter
import com.bacabareng.app.source.model.Page
import com.bacabareng.app.source.online.HttpSource
import com.bacabareng.app.ui.reader.model.ReaderChapter
import com.bacabareng.app.ui.reader.model.ReaderPage
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.test.runTest
import okhttp3.Response
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * The online page loader plans downloads around the page being read: the next page comes from the
 * disk cache when it's there, downloads stop when the chapter is left, and a metered connection
 * with Wi-Fi-only loading on never preloads past the pages near the one being read.
 */
class HttpPageLoaderTest {

    private val pageCount = 10
    private val pages = List(pageCount) { index ->
        Page(index, "https://example.com/page$index", "https://example.com/img$index.jpg")
    }
    private val cachedFile = File("cached-image")

    private lateinit var source: HttpSource
    private lateinit var cache: ChapterCache
    private lateinit var chapter: ReaderChapter
    private lateinit var loader: HttpPageLoader

    private var beingRead = true
    private var loadAheadAllowed = true
    private var pagesAheadLimit = 5

    private val appScopeJob = Job()
    private val appScope = CoroutineScope(Dispatchers.Unconfined + appScopeJob)

    @BeforeEach
    fun setUp() {
        source = mockk()
        cache = mockk()
        chapter = ReaderChapter(Chapter.create())
        loader = HttpPageLoader(
            chapter = chapter,
            source = source,
            chapterCache = cache,
            appScope = appScope,
            canLoadAhead = { loadAheadAllowed },
            preloadPagesAhead = { pagesAheadLimit },
            isBeingRead = { beingRead },
        )
        coEvery { cache.getPageList(any()) } returns null
        coEvery { cache.putPageList(any(), any()) } returns Unit
        coEvery { cache.isImageInCache(any()) } returns false
        coEvery { source.getPageList(any()) } returns pages
        coEvery { cache.getImageFile(any()) } returns null
        coEvery { cache.putImage(any(), any(), any()) } returns cachedFile
        coEvery { source.getImage(any()) } returns mockk<Response>()
    }

    @AfterEach
    fun tearDown() {
        loader.recycle()
        appScopeJob.cancel()
    }

    @Test
    fun `next page is served from cache without a network fetch`() = runTest {
        coEvery { cache.getImageFile("https://example.com/img1.jpg") } returns cachedFile

        val readerPages = loader.getPages()
        setChapterPages(readerPages)

        loader.onPageSelected(readerPages[0])
        waitUntil { (0..5).all { readerPages[it].status == Page.State.Ready } }

        readerPages[1].status shouldBe Page.State.Ready
        coVerify(exactly = 0) { source.getImage(readerPages[1]) }
        listOf(0, 2, 3, 4, 5).forEach { index ->
            coVerify(exactly = 1) { source.getImage(readerPages[index]) }
        }
    }

    @Test
    fun `preload stops when the chapter is no longer being read`() = runTest {
        val readerPages = loader.getPages()
        setChapterPages(readerPages)

        val firstPageStarted = CountDownLatch(1)
        val releaseFirstPage = CountDownLatch(1)
        coEvery { source.getImage(readerPages[0]) } coAnswers {
            firstPageStarted.countDown()
            releaseFirstPage.await(10, TimeUnit.SECONDS)
            mockk<Response>()
        }

        loader.onPageSelected(readerPages[0])
        firstPageStarted.await(10, TimeUnit.SECONDS) shouldBe true

        beingRead = false
        releaseFirstPage.countDown()

        waitUntil { readerPages[0].status == Page.State.Ready }
        Thread.sleep(300)

        coVerify(exactly = 1) { source.getImage(any()) }
        (1..5).forEach { index ->
            readerPages[index].status shouldBe Page.State.Queue
        }
    }

    @Test
    fun `metered connection with wifi-only loading never preloads past the nearby pages`() = runTest {
        loadAheadAllowed = false
        pagesAheadLimit = 10

        val readerPages = loader.getPages()
        setChapterPages(readerPages)

        loader.onPageSelected(readerPages[0])
        waitUntil { (0..4).all { readerPages[it].status == Page.State.Ready } }
        Thread.sleep(300)

        (5..9).forEach { index ->
            readerPages[index].status shouldBe Page.State.Queue
            coVerify(exactly = 0) { source.getImage(readerPages[index]) }
        }
    }

    private fun setChapterPages(readerPages: List<ReaderPage>) {
        readerPages.forEach { it.chapter = chapter }
        chapter.state = ReaderChapter.State.Loaded(readerPages)
    }

    private fun waitUntil(timeoutMs: Long = 10_000, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (!condition()) {
            check(System.currentTimeMillis() < deadline) { "Timed out waiting for the preload to finish" }
            Thread.sleep(25)
        }
    }
}
