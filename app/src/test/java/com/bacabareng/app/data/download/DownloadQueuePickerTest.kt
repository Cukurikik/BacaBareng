package com.bacabareng.app.data.download

import bacabareng.domain.chapter.model.Chapter
import bacabareng.domain.manga.model.Manga
import com.bacabareng.app.data.download.model.Download
import com.bacabareng.app.source.model.UpdateStrategy
import com.bacabareng.app.source.online.HttpSource
import io.kotest.matchers.shouldBe
import io.mockk.mockk
import kotlinx.serialization.json.JsonObject
import org.junit.jupiter.api.Test
import kotlin.time.Instant

class DownloadQueuePickerTest {

    private val sourceA = mockk<HttpSource>()
    private val sourceB = mockk<HttpSource>()

    private fun download(source: HttpSource, chapterId: Long, status: Download.State): Download {
        val manga = Manga(
            id = 1,
            source = 1,
            lastUpdate = null,
            nextUpdate = null,
            fetchInterval = 0,
            favoriteAt = null,
            viewerFlags = 0,
            chapterFlags = 0,
            coverLastModified = null,
            url = "manga",
            title = "Manga",
            artist = null,
            author = null,
            description = null,
            genre = null,
            status = 0,
            thumbnailUrl = null,
            updateStrategy = UpdateStrategy.ALWAYS_UPDATE,
            initialized = false,
            notes = "",
            memo = JsonObject(emptyMap()),
        )
        val chapter = Chapter(
            id = chapterId,
            mangaId = 1,
            read = false,
            bookmark = false,
            lastPageRead = 0,
            dateFetch = Instant.fromEpochMilliseconds(0),
            sourceOrder = chapterId,
            url = "chapter-$chapterId",
            name = "Chapter $chapterId",
            dateUpload = null,
            chapterNumber = chapterId.toDouble(),
            scanlator = null,
            memo = JsonObject(emptyMap()),
        )
        return Download(source, manga, chapter).apply { this.status = status }
    }

    @Test
    fun `picks the first queued chapter of the source`() {
        val first = download(sourceA, 1, Download.State.QUEUE)
        val second = download(sourceA, 2, Download.State.QUEUE)
        selectNextDownload(
            queue = listOf(first, second),
            source = sourceA,
            activeDownloads = emptySet(),
            perSourceLimit = 2,
        ) shouldBe first
    }

    @Test
    fun `per-source limit stops a third chapter while two are running`() {
        val running1 = download(sourceA, 1, Download.State.DOWNLOADING)
        val running2 = download(sourceA, 2, Download.State.DOWNLOADING)
        val queued = download(sourceA, 3, Download.State.QUEUE)
        selectNextDownload(
            queue = listOf(queued),
            source = sourceA,
            activeDownloads = setOf(running1, running2),
            perSourceLimit = 2,
        ) shouldBe null
    }

    @Test
    fun `per-source limit does not block another source`() {
        val running1 = download(sourceA, 1, Download.State.DOWNLOADING)
        val running2 = download(sourceA, 2, Download.State.DOWNLOADING)
        val queuedB = download(sourceB, 3, Download.State.QUEUE)
        selectNextDownload(
            queue = listOf(queuedB),
            source = sourceB,
            activeDownloads = setOf(running1, running2),
            perSourceLimit = 2,
        ) shouldBe queuedB
    }

    @Test
    fun `paused chapter is never picked`() {
        val paused = download(sourceA, 1, Download.State.PAUSED)
        val queued = download(sourceA, 2, Download.State.QUEUE)
        selectNextDownload(
            queue = listOf(paused, queued),
            source = sourceA,
            activeDownloads = emptySet(),
            perSourceLimit = 2,
        ) shouldBe queued
    }

    @Test
    fun `errored and finished chapters are never picked`() {
        val errored = download(sourceA, 1, Download.State.ERROR)
        val done = download(sourceA, 2, Download.State.DOWNLOADED)
        selectNextDownload(
            queue = listOf(errored, done),
            source = sourceA,
            activeDownloads = emptySet(),
            perSourceLimit = 2,
        ) shouldBe null
    }

    @Test
    fun `already running chapter is not picked again`() {
        val running = download(sourceA, 1, Download.State.DOWNLOADING)
        selectNextDownload(
            queue = listOf(running),
            source = sourceA,
            activeDownloads = setOf(running),
            perSourceLimit = 2,
        ) shouldBe null
    }

    @Test
    fun `paused chapter is skipped while the next queued chapter starts`() {
        // A paused chapter never occupies a running slot; the queued one starts beside the running one.
        val paused = download(sourceA, 1, Download.State.PAUSED)
        val running = download(sourceA, 2, Download.State.DOWNLOADING)
        val queued = download(sourceA, 3, Download.State.QUEUE)
        selectNextDownload(
            queue = listOf(paused, queued),
            source = sourceA,
            activeDownloads = setOf(running),
            perSourceLimit = 2,
        ) shouldBe queued
    }
}
