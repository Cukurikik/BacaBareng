package com.bacabareng.presentation.manga.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import bacabareng.presentation.core.components.material.padding
import com.bacabareng.app.ui.manga.ChapterList
import kotlin.math.floor

/**
 * A range of chapter numbers, e.g. 151–200, shown as one chip above the
 * chapter list (Stitch `detail_komik_kartu_terstruktur`).
 */
data class ChapterRange(
    val label: String,
    val low: Int,
    val high: Int,
) {
    fun contains(chapterNumber: Double): Boolean {
        val number = floor(chapterNumber).toInt()
        return number in low..high
    }
}

private const val CHAPTER_RANGE_SIZE = 50

/**
 * Chapter ranges of [CHAPTER_RANGE_SIZE], highest first. Empty when the list
 * fits in a single range, so no chips are shown for short series. A
 * one-chapter bottom range (e.g. "1–1" for a 51-chapter series) is folded
 * into the range above it instead of showing a useless chip.
 */
fun chapterRanges(chapters: List<ChapterList.Item>): List<ChapterRange> {
    val maxChapter = chapters.maxOfOrNull { floor(it.chapter.chapterNumber).toInt() } ?: return emptyList()
    if (maxChapter <= CHAPTER_RANGE_SIZE) return emptyList()

    val ranges = mutableListOf<ChapterRange>()
    var high = maxChapter
    while (high > 0) {
        val low = (high - CHAPTER_RANGE_SIZE + 1).coerceAtLeast(1)
        ranges.add(ChapterRange(label = "$low–$high", low = low, high = high))
        high = low - 1
    }
    if (ranges.size > 1) {
        val bottom = ranges.last()
        if (bottom.low == bottom.high) {
            val above = ranges[ranges.lastIndex - 1]
            ranges[ranges.lastIndex - 1] = above.copy(label = "${bottom.low}–${above.high}", low = bottom.low)
            ranges.removeLast()
        }
    }
    return ranges
}

@Composable
fun ChapterRangeChips(
    ranges: List<ChapterRange>,
    selectedIndex: Int,
    onRangeSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = MaterialTheme.padding.medium),
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall),
    ) {
        items(
            items = ranges,
            key = { it.label },
        ) { range ->
            val index = ranges.indexOf(range)
            FilterChip(
                selected = index == selectedIndex,
                onClick = { onRangeSelected(index) },
                label = { Text(text = range.label) },
            )
        }
    }
}
