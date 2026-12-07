package com.bacabareng.app.data.download

import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class DownloadEstimatorTest {

    @Test
    fun `known page counts and average estimate the total`() {
        DownloadEstimator.estimate(
            chapters = listOf(
                ChapterDownloadSize(pageCount = 20, downloadedBytes = 0, averagePageBytes = 100_000),
                ChapterDownloadSize(pageCount = 10, downloadedBytes = 0, averagePageBytes = 100_000),
            ),
            freeBytes = 10_000_000,
        ) shouldBe DownloadEstimate(
            chapterCount = 2,
            knownPageCount = 30,
            unknownChapterCount = 0,
            estimatedBytes = 3_000_000,
            remainingBytes = 3_000_000,
            freeBytes = 10_000_000,
            fits = true,
        )
    }

    @Test
    fun `chapters without a page count are reported unknown instead of guessed`() {
        val estimate = DownloadEstimator.estimate(
            chapters = listOf(
                ChapterDownloadSize(pageCount = 20, downloadedBytes = 0, averagePageBytes = 100_000),
                ChapterDownloadSize(pageCount = null, downloadedBytes = 0, averagePageBytes = 100_000),
            ),
            freeBytes = 10_000_000,
        )

        estimate.unknownChapterCount shouldBe 1
        // Only the chapter with a known page count contributes; the estimate is a lower bound.
        estimate.estimatedBytes shouldBe 2_000_000
        estimate.knownPageCount shouldBe 20
    }

    @Test
    fun `no average anywhere means no byte estimate at all`() {
        val estimate = DownloadEstimator.estimate(
            chapters = listOf(
                ChapterDownloadSize(pageCount = 20, downloadedBytes = 0, averagePageBytes = null),
                ChapterDownloadSize(pageCount = null, downloadedBytes = 0, averagePageBytes = null),
            ),
            freeBytes = 10_000_000,
        )

        estimate.estimatedBytes shouldBe null
        estimate.remainingBytes shouldBe null
        estimate.fits shouldBe null
        estimate.unknownChapterCount shouldBe 2
    }

    @Test
    fun `bytes already on disk are subtracted from what is left to download`() {
        val estimate = DownloadEstimator.estimate(
            chapters = listOf(
                ChapterDownloadSize(pageCount = 20, downloadedBytes = 500_000, averagePageBytes = 100_000),
            ),
            freeBytes = 10_000_000,
        )

        estimate.estimatedBytes shouldBe 2_000_000
        estimate.remainingBytes shouldBe 1_500_000
    }

    @Test
    fun `bytes of a chapter whose size is unknown do not shrink what is left`() = runTest {
        val estimate = DownloadEstimator.estimate(
            chapters = listOf(
                ChapterDownloadSize(pageCount = 20, downloadedBytes = 0, averagePageBytes = 100_000),
                ChapterDownloadSize(pageCount = null, downloadedBytes = 900_000, averagePageBytes = 100_000),
            ),
            freeBytes = 10_000_000,
        )

        estimate.unknownChapterCount shouldBe 1
        estimate.estimatedBytes shouldBe 2_000_000
        estimate.remainingBytes shouldBe 2_000_000
    }

    @Test
    fun `a chapter with more on disk than estimated does not eat into another chapter`() = runTest {
        val estimate = DownloadEstimator.estimate(
            chapters = listOf(
                ChapterDownloadSize(pageCount = 20, downloadedBytes = 2_500_000, averagePageBytes = 100_000),
                ChapterDownloadSize(pageCount = 10, downloadedBytes = 0, averagePageBytes = 100_000),
            ),
            freeBytes = 10_000_000,
        )

        estimate.estimatedBytes shouldBe 3_000_000
        estimate.remainingBytes shouldBe 1_000_000
    }

    @Test
    fun `estimate larger than free space does not fit`() {
        val estimate = DownloadEstimator.estimate(
            chapters = listOf(
                ChapterDownloadSize(pageCount = 20, downloadedBytes = 0, averagePageBytes = 100_000),
            ),
            freeBytes = 1_000_000,
        )

        estimate.fits shouldBe false
    }

    @Test
    fun `unreadable free space leaves fit unknown instead of assuming it fits`() {
        val estimate = DownloadEstimator.estimate(
            chapters = listOf(
                ChapterDownloadSize(pageCount = 20, downloadedBytes = 0, averagePageBytes = 100_000),
            ),
            freeBytes = null,
        )

        estimate.freeBytes shouldBe null
        estimate.fits shouldBe null
    }

    @Test
    fun `empty queue estimates nothing`() {
        DownloadEstimator.estimate(emptyList(), freeBytes = 10_000_000) shouldBe DownloadEstimate(
            chapterCount = 0,
            knownPageCount = 0,
            unknownChapterCount = 0,
            estimatedBytes = null,
            remainingBytes = null,
            freeBytes = 10_000_000,
            fits = null,
        )
    }
}
