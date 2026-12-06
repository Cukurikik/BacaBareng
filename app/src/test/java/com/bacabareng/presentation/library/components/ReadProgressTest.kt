package com.bacabareng.presentation.library.components

import bacabareng.domain.library.model.LibraryManga
import bacabareng.domain.manga.model.Manga
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

/**
 * Library read progress (hero card, grid and list bars): the share of
 * chapters read over total chapters, from the library model. Null when
 * there is nothing to show, so no bar is drawn. No UI, no mocks.
 */
class ReadProgressTest {

    private fun library(readCount: Long, totalChapters: Long): LibraryManga {
        return LibraryManga(
            manga = Manga.create(),
            categories = emptyList(),
            totalChapters = totalChapters,
            readCount = readCount,
            bookmarkCount = 0,
            latestUpload = null,
            chapterFetchedAt = null,
            lastRead = null,
        )
    }

    @Test
    fun `unstarted title has no progress`() {
        readProgress(library(readCount = 0, totalChapters = 200)) shouldBe null
    }

    @Test
    fun `title without chapters has no progress`() {
        readProgress(library(readCount = 5, totalChapters = 0)) shouldBe null
    }

    @Test
    fun `half read is half progress`() {
        readProgress(library(readCount = 100, totalChapters = 200)) shouldBe 0.5f
    }

    @Test
    fun `fully read is full progress`() {
        readProgress(library(readCount = 200, totalChapters = 200)) shouldBe 1f
    }

    @Test
    fun `read count above the total is clamped to full progress`() {
        readProgress(library(readCount = 250, totalChapters = 200)) shouldBe 1f
    }

    @Test
    fun `one of three chapters is a third`() {
        readProgress(library(readCount = 1, totalChapters = 3)) shouldBe (1f / 3f)
    }
}
