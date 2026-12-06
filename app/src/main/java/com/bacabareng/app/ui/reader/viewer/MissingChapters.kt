package com.bacabareng.app.ui.reader.viewer

import bacabareng.domain.chapter.service.calculateChapterGap as domainCalculateChapterGap
import com.bacabareng.app.ui.reader.model.ReaderChapter

fun calculateChapterGap(higherReaderChapter: ReaderChapter?, lowerReaderChapter: ReaderChapter?): Int {
    return domainCalculateChapterGap(
        higherReaderChapter?.chapter,
        lowerReaderChapter?.chapter,
    )
}
