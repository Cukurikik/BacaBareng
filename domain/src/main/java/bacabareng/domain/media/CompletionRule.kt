package bacabareng.domain.media

/**
 * Completion rule (§4.5a, binding): a series is completed if and only if
 * the remote episode count is known and positive and every regular
 * episode has been watched. Specials are never counted. Completion is
 * derived, never synced as a value.
 */
object CompletionRule {

    fun isCompleted(remoteEpisodeCount: Int?, watchedRegular: Long): Boolean {
        return remoteEpisodeCount != null && remoteEpisodeCount > 0 && watchedRegular == remoteEpisodeCount.toLong()
    }

    /**
     * Re-evaluates [current] after a refresh: a series that was COMPLETED
     * but no longer passes the rule (the provider corrected the count
     * upward) returns to WATCHING. Any other status is untouched.
     */
    fun reevaluate(
        current: WatchStatus,
        remoteEpisodeCount: Int?,
        watchedRegular: Long,
    ): WatchStatus {
        return if (current == WatchStatus.COMPLETED && !isCompleted(remoteEpisodeCount, watchedRegular)) {
            WatchStatus.WATCHING
        } else {
            current
        }
    }
}
