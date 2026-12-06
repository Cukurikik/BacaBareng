package com.bacabareng.presentation.manga.components

import bacabareng.domain.chapter.model.Chapter
import com.bacabareng.app.data.download.model.Download
import com.bacabareng.app.ui.manga.ChapterList
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

/**
 * Ranges above the chapter list (Stitch `detail_komik_kartu_terstruktur`):
 * 50-chapter blocks, highest first, built from the chapter numbers the
 * screen already holds. No UI, no mocks.
 */
class ChapterRangesTest {

    private fun item(number: Double): ChapterList.Item {
        return ChapterList.Item(
            Chapter.create().copy(chapterNumber = number),
            Download.State.NOT_DOWNLOADED,
        )
    }

    private fun items(vararg numbers: Double): List<ChapterList.Item> {
        return numbers.map(::item)
    }

    private fun itemsUpTo(max: Int): List<ChapterList.Item> {
        return (1..max).map { item(it.toDouble()) }
    }

    @Test
    fun `empty chapter list has no ranges`() {
        chapterRanges(emptyList()).shouldBeEmpty()
    }

    @Test
    fun `fifty chapters or fewer have no ranges`() {
        chapterRanges(itemsUpTo(50)).shouldBeEmpty()
        chapterRanges(items(1.0, 25.0, 50.0)).shouldBeEmpty()
    }

    @Test
    fun `two hundred chapters split into four fifty-chapter ranges, highest first`() {
        chapterRanges(itemsUpTo(200)) shouldBe listOf(
            ChapterRange("151–200", 151, 200),
            ChapterRange("101–150", 101, 150),
            ChapterRange("51–100", 51, 100),
            ChapterRange("1–50", 1, 50),
        )
    }

    @Test
    fun `seventy-five chapters leave a short bottom range`() {
        chapterRanges(itemsUpTo(75)) shouldBe listOf(
            ChapterRange("26–75", 26, 75),
            ChapterRange("1–25", 1, 25),
        )
    }

    @Test
    fun `fifty-one chapters fold the one-chapter bottom range away`() {
        chapterRanges(itemsUpTo(51)) shouldBe listOf(
            ChapterRange("1–51", 1, 51),
        )
    }

    @Test
    fun `one hundred one chapters fold the one-chapter bottom range into the range above`() {
        chapterRanges(itemsUpTo(101)) shouldBe listOf(
            ChapterRange("52–101", 52, 101),
            ChapterRange("1–51", 1, 51),
        )
    }

    @Test
    fun `fractional chapter numbers are floored when finding the top range`() {
        chapterRanges(items(200.9, 150.5, 1.0)) shouldBe listOf(
            ChapterRange("151–200", 151, 200),
            ChapterRange("101–150", 101, 150),
            ChapterRange("51–100", 51, 100),
            ChapterRange("1–50", 1, 50),
        )
    }

    @Test
    fun `range contains its endpoints and floors fractional numbers`() {
        val range = ChapterRange("101–150", 101, 150)
        range.contains(101.0) shouldBe true
        range.contains(150.9) shouldBe true
        range.contains(100.9) shouldBe false
        range.contains(151.0) shouldBe false
    }
}
