package com.bacabareng.app.data.download

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * The bounded retry of a single page image download: at most [MAX_ATTEMPTS] retries, waiting 2, 4
 * and 8 seconds between them. The retry itself lives in [Downloader.downloadImage]; this object
 * only names the policy so the queue and the tests see the same numbers.
 */
object DownloadRetryPolicy {

    const val MAX_ATTEMPTS = 3

    /**
     * How long to wait before retry number [attempt] (0-based), or null once the retries are spent.
     */
    fun delayBeforeAttempt(attempt: Long): Duration? {
        if (attempt < 0 || attempt >= MAX_ATTEMPTS) return null
        return (2L shl attempt.toInt()).seconds
    }
}
