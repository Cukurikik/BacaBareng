package com.bacabareng.presentation.updates

import bacabareng.core.common.preference.TriState
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

/**
 * Update filter chips (Stitch `update_linimasa_harian`): the "Semua Rilis"
 * chip is selected exactly when no filter is active. The chips only mirror
 * the same preferences the filter dialog writes.
 */
class UpdatesFilterStateTest {

    private fun state(
        unread: TriState = TriState.DISABLED,
        bookmarked: TriState = TriState.DISABLED,
        downloaded: TriState = TriState.DISABLED,
        started: TriState = TriState.DISABLED,
    ): UpdatesFilterState {
        return UpdatesFilterState(
            unread = unread,
            bookmarked = bookmarked,
            downloaded = downloaded,
            started = started,
        )
    }

    @Test
    fun `no active filter when every filter is disabled`() {
        state().hasActiveFilter shouldBe false
    }

    @Test
    fun `unread filter counts as active`() {
        state(unread = TriState.ENABLED_IS).hasActiveFilter shouldBe true
    }

    @Test
    fun `bookmarked filter counts as active`() {
        state(bookmarked = TriState.ENABLED_IS).hasActiveFilter shouldBe true
    }

    @Test
    fun `downloaded filter counts as active`() {
        state(downloaded = TriState.ENABLED_IS).hasActiveFilter shouldBe true
    }

    @Test
    fun `started filter counts as active`() {
        state(started = TriState.ENABLED_IS).hasActiveFilter shouldBe true
    }

    @Test
    fun `excluded filter counts as active too`() {
        state(unread = TriState.ENABLED_NOT).hasActiveFilter shouldBe true
    }
}
