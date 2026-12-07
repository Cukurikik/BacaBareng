package com.bacabareng.app.data.download

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import kotlin.time.Duration.Companion.seconds

class DownloadRetryPolicyTest {

    @Test
    fun `retries wait 2 then 4 then 8 seconds`() {
        DownloadRetryPolicy.delayBeforeAttempt(0) shouldBe 2.seconds
        DownloadRetryPolicy.delayBeforeAttempt(1) shouldBe 4.seconds
        DownloadRetryPolicy.delayBeforeAttempt(2) shouldBe 8.seconds
    }

    @Test
    fun `retries are bounded at three attempts`() {
        DownloadRetryPolicy.MAX_ATTEMPTS shouldBe 3
        DownloadRetryPolicy.delayBeforeAttempt(3) shouldBe null
        DownloadRetryPolicy.delayBeforeAttempt(10) shouldBe null
    }

    @Test
    fun `negative attempt has no delay`() {
        DownloadRetryPolicy.delayBeforeAttempt(-1) shouldBe null
    }
}
