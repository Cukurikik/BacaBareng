package com.bacabareng.app.data.download

/**
 * What is known about one chapter's size before it is downloaded.
 *
 * @param pageCount the number of pages, or null when the page list was never fetched.
 * @param downloadedBytes bytes of this chapter already on disk (a partial download).
 * @param averagePageBytes mean size of one page of this manga, sampled from chapters already
 * downloaded, or null when no chapter of the manga is on disk yet.
 */
data class ChapterDownloadSize(
    val pageCount: Int?,
    val downloadedBytes: Long,
    val averagePageBytes: Long?,
)

/**
 * Estimate of a bulk download, honest about what it does not know.
 *
 * @param chapterCount chapters in the estimate.
 * @param knownPageCount pages whose count is known.
 * @param unknownChapterCount chapters whose size cannot be estimated at all.
 * @param estimatedBytes estimated total size of the chapters that can be estimated, or null when
 * none of them can. A lower bound when [unknownChapterCount] is not zero.
 * @param remainingBytes estimated bytes still to download, or null when [estimatedBytes] is null.
 * @param freeBytes free space on the download volume, or null when it cannot be read.
 * @param fits whether the remaining bytes fit in the free space, or null when either is unknown.
 */
data class DownloadEstimate(
    val chapterCount: Int,
    val knownPageCount: Int,
    val unknownChapterCount: Int,
    val estimatedBytes: Long?,
    val remainingBytes: Long?,
    val freeBytes: Long?,
    val fits: Boolean?,
)

object DownloadEstimator {

    /**
     * Estimates the size of [chapters] against [freeBytes] (null when free space cannot be read).
     * A chapter counts as estimable only when its page count is known and a per-page average is
     * available; anything else is reported in [DownloadEstimate.unknownChapterCount] rather than
     * guessed at.
     */
    fun estimate(chapters: List<ChapterDownloadSize>, freeBytes: Long?): DownloadEstimate {
        val knownPageCount = chapters.sumOf { it.pageCount?.takeIf { count -> count > 0 } ?: 0 }
        val estimable = chapters.filter { (it.pageCount ?: 0) > 0 && (it.averagePageBytes ?: 0L) > 0 }
        val estimatedBytes = estimable
            .sumOf { it.pageCount!! * it.averagePageBytes!! }
            .takeIf { estimable.isNotEmpty() }
        val unknownChapterCount = chapters.size - estimable.size
        // Remaining is summed per chapter, so bytes of a chapter whose size is unknown never
        // shrink the estimate, and a chapter with more on disk than estimated never eats into
        // another chapter's remaining bytes
        val remainingBytes = estimable
            .sumOf {
                (it.pageCount!! * it.averagePageBytes!! - it.downloadedBytes.coerceAtLeast(0))
                    .coerceAtLeast(0)
            }
            .takeIf { estimable.isNotEmpty() }
        val fits = if (estimatedBytes != null && freeBytes != null && freeBytes >= 0) {
            remainingBytes!! <= freeBytes
        } else {
            null
        }
        return DownloadEstimate(
            chapterCount = chapters.size,
            knownPageCount = knownPageCount,
            unknownChapterCount = unknownChapterCount,
            estimatedBytes = estimatedBytes,
            remainingBytes = remainingBytes,
            freeBytes = freeBytes?.takeIf { it >= 0 },
            fits = fits,
        )
    }
}
