package com.bacabareng.app

import androidx.work.Configuration
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class AppWorkManagerTest {

    @Test
    fun `App implements Configuration Provider so WorkManager can initialize in any process`() {
        Configuration.Provider::class.java.isAssignableFrom(App::class.java) shouldBe true
    }
}
