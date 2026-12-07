package com.bacabareng.presentation.anime

import bacabareng.domain.media.WatchStatus
import bacabareng.i18n.MR
import dev.icerock.moko.resources.StringResource

/** Display label for a local watch status. Exhaustive: a new status must add its label here. */
fun watchStatusStringRes(status: WatchStatus): StringResource {
    return when (status) {
        WatchStatus.NONE -> MR.strings.anime_watch_status_none
        WatchStatus.WATCHING -> MR.strings.anime_watch_status_watching
        WatchStatus.COMPLETED -> MR.strings.anime_watch_status_completed
        WatchStatus.ON_HOLD -> MR.strings.anime_watch_status_on_hold
        WatchStatus.DROPPED -> MR.strings.anime_watch_status_dropped
        WatchStatus.PLAN_TO_WATCH -> MR.strings.anime_watch_status_plan_to_watch
    }
}

/**
 * Label for a status in a picker — the episode status chips and the
 * watchlist status menu. Choosing NONE removes the series from the
 * watchlist, so the choice says so instead of "Belum ada status".
 * Display of the current status still uses [watchStatusStringRes],
 * where NONE is an honest description of the state.
 */
fun watchStatusChoiceStringRes(status: WatchStatus): StringResource {
    return if (status == WatchStatus.NONE) {
        MR.strings.anime_watch_status_remove
    } else {
        watchStatusStringRes(status)
    }
}
