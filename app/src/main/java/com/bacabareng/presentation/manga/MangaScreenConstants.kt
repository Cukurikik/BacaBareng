package com.bacabareng.presentation.manga

enum class DownloadAction {
    NEXT_1_CHAPTER,
    NEXT_5_CHAPTERS,
    NEXT_10_CHAPTERS,
    NEXT_25_CHAPTERS,
    UNREAD_CHAPTERS,
    BOOKMARKED_CHAPTERS,
}

enum class EditCoverAction {
    EDIT,
    DELETE,
    ADD_TO_LIBRARY,
}

enum class MangaScreenItem {
    INFO_BOX,
    ACTION_ROW,
    READING_PROGRESS_CARD,
    DESCRIPTION_WITH_TAG,
    CHAPTER_HEADER,
    CHAPTER_RANGE_CHIPS,
    CHAPTER,
}
