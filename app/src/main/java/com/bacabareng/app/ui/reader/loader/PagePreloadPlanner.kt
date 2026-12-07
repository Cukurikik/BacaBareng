package com.bacabareng.app.ui.reader.loader

/**
 * Plans which pages of a chapter to load, and in which order, around the page being read.
 *
 * The page being read always loads first. Pages after it in the reading direction load next, up
 * to [preloadPagesAhead] of them when loading ahead is allowed; the page just behind it loads
 * last, so going back one page is cheap. When loading ahead isn't allowed — a metered connection
 * with Wi-Fi-only loading on — only the pages right around the one being read load, so the reader
 * never spends mobile data far ahead of where the user is.
 */
object PagePreloadPlanner {

    /**
     * Returns the page indexes to load, in load order, for a chapter of [pageCount] pages with
     * [selectedIndex] being read. [forward] is whether the user is moving forward through the
     * chapter; [canLoadAhead] is whether loading ahead is allowed on this network.
     */
    fun plan(
        pageCount: Int,
        selectedIndex: Int,
        forward: Boolean,
        canLoadAhead: Boolean,
        preloadPagesAhead: Int,
    ): List<Int> {
        if (pageCount <= 0) return emptyList()
        val selected = selectedIndex.coerceIn(0, pageCount - 1)
        val aheadLimit = if (canLoadAhead) {
            preloadPagesAhead.coerceAtLeast(0)
        } else {
            minOf(preloadPagesAhead.coerceAtLeast(0), LIMITED_PAGES_AHEAD)
        }.coerceAtMost(pageCount)
        val ahead = if (forward) {
            (selected + 1)..minOf(selected + aheadLimit, pageCount - 1)
        } else {
            (selected - 1) downTo maxOf(selected - aheadLimit, 0)
        }
        val behind = if (forward) selected - 1 else selected + 1
        return buildList {
            add(selected)
            addAll(ahead)
            if (behind in 0 until pageCount) add(behind)
        }
    }
}

/** How many pages ahead load when loading ahead isn't allowed, keeping metered use near the page being read. */
private const val LIMITED_PAGES_AHEAD = 4
