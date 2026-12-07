package bacabareng.domain.provider

import bacabareng.domain.anime.model.AnimeTrack
import bacabareng.domain.drama.model.DramaTrack
import bacabareng.domain.media.CompletionRule
import bacabareng.domain.media.MediaKind
import bacabareng.domain.media.WatchStatus

/**
 * Port for a watch tracker (03 §6.3, Stage 6 Batch 1 M1). Additive: the manga
 * `Tracker` contract in `:app` is not changed. Implementations live in
 * `:app` under `data/track/` (one per provider); domain never names a concrete
 * provider (P5). No real adapter is defined here — that is Batch 4, gated on the
 * owner registering BacaBareng's own OAuth applications.
 *
 * # Model decision (M1): two method sets per media, no `WatchTrack` model
 *
 * The §6.3 draft sketches ONE `WatchTrack` type for every method, but the note
 * under it hands the decision to Agent 08, recommending two separate data classes
 * mirroring `Track`. This port follows that recommendation, because the single-type
 * sketch contradicts two binding rules:
 *
 * - 03 §4.3 (ADR-002/ADR-005): `MediaId` is a read-only projection identity and
 *   "never a parameter" of a domain write operation. A single `WatchTrack`
 *   carrying a `MediaId` into `updateProgress`/`bind`/`refresh` would be exactly
 *   that: a polymorphic write key.
 * - 03 §11, rejected list: "one polymorphic `MediaRepository` for writes" is
 *   rejected because polymorphic writes hide per-aggregate invariants (completion
 *   rule, specials, seasons). The same holds for a polymorphic watch-track write.
 *
 * The write models already exist as siblings (ADR-001): [AnimeTrack] and
 * [DramaTrack], each with its own table (`anime_track` / `drama_track`,
 * `UNIQUE(series_id, tracker_id)`), its own repository methods
 * (`getTracks`/`upsertTrack` per media), and no shared base class. A unified
 * `WatchTrack` would only add a boundary mapper that splits it back apart at the
 * adapter, with no second use case to justify the abstraction (P3). The write
 * path therefore stays non-polymorphic: callers pass the concrete track type, and
 * Kotlin overloads keep the draft's method names (`updateProgress`, `bind`,
 * `refresh`) while the compiler enforces the media at each call site.
 *
 * The read path MAY be polymorphic, as [bacabareng.domain.media.MediaItem] already
 * is: [search] returns [WatchTrackSearch], a read-only candidate that carries its
 * [MediaKind]. Reads aggregate; writes do not.
 *
 * # Status: local and remote stay separate
 *
 * [AnimeTrack.status] / [DramaTrack.status] is the tracker's NATIVE status as an
 * [Int] (05 §4.2.4); the canonical local status lives on the series/show as a
 * [WatchStatus] (05 §4.5). The two may differ and are shown side by side, never
 * merged silently. [mapToRemoteStatus] / [mapFromRemoteStatus] are the only place
 * the two vocabularies meet, and the mapping lives in the adapter, never in the
 * track model. [WatchStatus.NONE] has no remote counterpart: [mapToRemoteStatus]
 * throws [IllegalArgumentException] for it, so callers must guard NONE first.
 * [getWatchStatusList] likewise never contains NONE.
 *
 * # Progress rules (03 §6.3, 05 §4.5/§4.5a)
 *
 * - Idempotent: [updateProgress] with the same value twice is one remote effect.
 *   Implementations compare against the current track (or [refresh] first) and
 *   skip the network call when nothing changed; they return the track unchanged.
 * - Episodes only: progress is sent as an episode count ([AnimeTrack.episodesWatched]
 *   / [AnimeTrack.lastEpisodeText]). The port has no chapter concept at all, so
 *   episode progress can never be sent as `lastChapterRead`.
 * - Never auto-complete: [updateProgress] must not promote the track status to
 *   COMPLETED. The track carries no episode total — the total lives on the
 *   series/show (`remoteEpisodeCount`) — so completion is decided by the CALLER
 *   with [CompletionRule] against that total. A null/unknown total never
 *   completes (05 §4.5a), and the adapter must not infer it from the count alone.
 * - Progress is monotone for sync: marking episodes watched is never undone by a
 *   sync; unmarking is an explicit user action on that device only.
 *
 * # Naming note
 *
 * The §6.3 draft writes `MediaType`; the code already canonicalised that name as
 * [MediaKind] (`domain/media/Media.kt`, used by [MetadataProvider]). This port
 * uses [MediaKind] — a naming alignment with Stage 3/4 code, not a contract change.
 * The draft's `search` return type `TrackSearch` is also not reused: that class
 * lives in `:app` and implements the manga `Track` interface (`last_chapter_read`
 * and friends) — wrong layer and wrong unit for episodes. [WatchTrackSearch]
 * replaces it in `domain`.
 *
 * @property trackerId the same id as `TrackerManager` (1 = MAL, 2 = AniList,
 * 3 = Kitsu, …). Login/token are reused from the manga tracker of the same id;
 * one login serves manga (`Tracker`) and watch (`WatchTracker`) at once.
 * @property providerId opaque provider id, e.g. "mal". Matches
 * [bacabareng.domain.media.ExternalId.provider] for ids this tracker resolves.
 */
interface WatchTracker {

    val trackerId: Long

    val providerId: String

    /** Whether this tracker serves [type]. Manga is never a watch kind: always false for it. */
    fun supportsType(type: MediaKind): Boolean

    /** Canonical statuses this tracker can represent. Never contains [WatchStatus.NONE]. */
    fun getWatchStatusList(): List<WatchStatus>

    /**
     * Canonical status to the tracker's native status (mirrors `Track.status: Long`).
     * @throws IllegalArgumentException for [WatchStatus.NONE], which has no remote counterpart.
     */
    fun mapToRemoteStatus(status: WatchStatus): Long

    /** Native tracker status to the canonical status, or null when the tracker reports an unknown value. */
    fun mapFromRemoteStatus(remoteStatus: Long): WatchStatus?

    /**
     * Reports [episodesWatched] regular episodes watched for the anime [track].
     * Idempotent (same value twice = one remote effect) and never auto-completes:
     * the returned track keeps its native status unless the caller decided otherwise.
     */
    suspend fun updateProgress(track: AnimeTrack, episodesWatched: Int): AnimeTrack

    /** Reports [episodesWatched] regular episodes watched for the drama [track]. See the anime overload. */
    suspend fun updateProgress(track: DramaTrack, episodesWatched: Int): DramaTrack

    /** Links an unbound anime [track] to its remote entry. Returns the track with its remote id/url filled. */
    suspend fun bind(track: AnimeTrack): AnimeTrack

    /** Links an unbound drama [track] to its remote entry. See the anime overload. */
    suspend fun bind(track: DramaTrack): DramaTrack

    /**
     * Searches the tracker for [query] in [type]. Read-only: returns [WatchTrackSearch] candidates.
     * Not gated by [supportsType]: a tracker may return candidates for a kind it does not serve,
     * so the caller (or the Batch 4 adapter) must gate on [supportsType] first.
     */
    suspend fun search(query: String, type: MediaKind): List<WatchTrackSearch>

    /** Re-reads the remote state for the anime [track] (progress, native status, score). */
    suspend fun refresh(track: AnimeTrack): AnimeTrack

    /** Re-reads the remote state for the drama [track]. See the anime overload. */
    suspend fun refresh(track: DramaTrack): DramaTrack
}
