package com.bacabareng.app.data.download

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class DownloadNetworkGateTest {

    @Test
    fun `offline blocks whatever the connection type`() {
        networkBlock(isOnline = false, isWifi = true, downloadOnlyOverWifi = false) shouldBe
            NetworkBlock.NO_NETWORK
        networkBlock(isOnline = false, isWifi = false, downloadOnlyOverWifi = true) shouldBe
            NetworkBlock.NO_NETWORK
    }

    @Test
    fun `wifi-only blocks a metered connection`() {
        networkBlock(isOnline = true, isWifi = false, downloadOnlyOverWifi = true) shouldBe
            NetworkBlock.WIFI_ONLY
    }

    @Test
    fun `wifi-only allows wifi`() {
        networkBlock(isOnline = true, isWifi = true, downloadOnlyOverWifi = true) shouldBe null
    }

    @Test
    fun `metered connection is allowed when wifi-only is off`() {
        networkBlock(isOnline = true, isWifi = false, downloadOnlyOverWifi = false) shouldBe null
    }
}
