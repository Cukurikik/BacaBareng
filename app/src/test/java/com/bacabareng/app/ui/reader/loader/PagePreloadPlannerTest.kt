package com.bacabareng.app.ui.reader.loader

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

/**
 * The preload plan around the page being read: the page itself first, then pages ahead in the
 * reading direction up to the limit, then the page just behind it.
 */
class PagePreloadPlannerTest {

    @Test
    fun `forward from the first page loads the limit ahead`() {
        PagePreloadPlanner.plan(
            pageCount = 20,
            selectedIndex = 0,
            forward = true,
            canLoadAhead = true,
            preloadPagesAhead = 5,
        ) shouldBe listOf(0, 1, 2, 3, 4, 5)
    }

    @Test
    fun `reading three pages ahead has the fourth page already planned`() {
        PagePreloadPlanner.plan(
            pageCount = 20,
            selectedIndex = 2,
            forward = true,
            canLoadAhead = true,
            preloadPagesAhead = 5,
        ) shouldBe listOf(2, 3, 4, 5, 6, 7, 1)
    }

    @Test
    fun `backward reading loads the pages behind first`() {
        PagePreloadPlanner.plan(
            pageCount = 20,
            selectedIndex = 10,
            forward = false,
            canLoadAhead = true,
            preloadPagesAhead = 5,
        ) shouldBe listOf(10, 9, 8, 7, 6, 5, 11)
    }

    @Test
    fun `plan stops at the last page`() {
        PagePreloadPlanner.plan(
            pageCount = 20,
            selectedIndex = 18,
            forward = true,
            canLoadAhead = true,
            preloadPagesAhead = 5,
        ) shouldBe listOf(18, 19, 17)
    }

    @Test
    fun `plan stops at the first page when reading backward`() {
        PagePreloadPlanner.plan(
            pageCount = 20,
            selectedIndex = 1,
            forward = false,
            canLoadAhead = true,
            preloadPagesAhead = 5,
        ) shouldBe listOf(1, 0, 2)
    }

    @Test
    fun `metered connection caps ahead pages at four even with a higher limit`() {
        PagePreloadPlanner.plan(
            pageCount = 20,
            selectedIndex = 0,
            forward = true,
            canLoadAhead = false,
            preloadPagesAhead = 10,
        ) shouldBe listOf(0, 1, 2, 3, 4)
    }

    @Test
    fun `metered connection reading backward caps the pages behind at four`() {
        PagePreloadPlanner.plan(
            pageCount = 20,
            selectedIndex = 10,
            forward = false,
            canLoadAhead = false,
            preloadPagesAhead = 10,
        ) shouldBe listOf(10, 9, 8, 7, 6, 11)
    }

    @Test
    fun `a limit below the metered cap is respected on a metered connection`() {
        PagePreloadPlanner.plan(
            pageCount = 20,
            selectedIndex = 0,
            forward = true,
            canLoadAhead = false,
            preloadPagesAhead = 2,
        ) shouldBe listOf(0, 1, 2)
    }

    @Test
    fun `zero limit still plans the page being read and the one behind`() {
        PagePreloadPlanner.plan(
            pageCount = 20,
            selectedIndex = 5,
            forward = true,
            canLoadAhead = true,
            preloadPagesAhead = 0,
        ) shouldBe listOf(5, 4)
    }

    @Test
    fun `empty chapter plans nothing`() {
        PagePreloadPlanner.plan(
            pageCount = 0,
            selectedIndex = 0,
            forward = true,
            canLoadAhead = true,
            preloadPagesAhead = 5,
        ) shouldBe emptyList()
    }

    @Test
    fun `single page chapter plans only itself`() {
        PagePreloadPlanner.plan(
            pageCount = 1,
            selectedIndex = 0,
            forward = true,
            canLoadAhead = true,
            preloadPagesAhead = 5,
        ) shouldBe listOf(0)
    }
}
