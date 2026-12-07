package bacabareng.domain.provider

import androidx.compose.runtime.Immutable
import bacabareng.domain.media.MediaKind
import kotlinx.serialization.Serializable
import java.io.Serializable as JavaSerializable

/**
 * One candidate returned by [WatchTracker.search].
 *
 * Read-only by design: search is a read, so — like [bacabareng.domain.media.MediaItem] —
 * the result may carry its [MediaKind]. It is never an input to a write operation;
 * binding a candidate to a local series/show goes through the per-media
 * [WatchTracker.bind] overloads with an [bacabareng.domain.anime.model.AnimeTrack]
 * or a [bacabareng.domain.drama.model.DramaTrack].
 *
 * @param type the media kind this candidate belongs to.
 * @param remoteId the tracker's id for the entry (the `remote_id` stored on the track after bind).
 * @param title the title as reported by the tracker.
 * @param remoteUrl the tracker's page for the entry, when the tracker gives one.
 * @param totalEpisodes the total episode count as reported by the tracker, or null when
 * the tracker does not state one. Null means "unknown", never 0 and never finished:
 * a null total must never be rendered as 100% or completed (05 §4.5a).
 */
@Serializable
@Immutable
data class WatchTrackSearch(
    val type: MediaKind,
    val remoteId: Long,
    val title: String,
    val remoteUrl: String?,
    val totalEpisodes: Long?,
) : JavaSerializable
