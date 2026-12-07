package bacabareng.domain.media.repository

import bacabareng.domain.media.ExternalId
import bacabareng.domain.media.MediaId
import bacabareng.domain.media.MediaKind

interface MediaRepository {

    suspend fun getExternalIds(id: MediaId): List<ExternalId>

    suspend fun addExternalId(id: MediaId, externalId: ExternalId)

    suspend fun getTitles(id: MediaId): List<Triple<String, String?, String>>

    suspend fun addTitle(id: MediaId, title: String, titleKind: String)

    /**
     * Links two entities as the same work (§3.4): creates a verified
     * `same_work` relation and cross-copies mappings neither side has.
     * Nothing is deleted. Returns the relation id.
     */
    suspend fun linkSameWork(first: MediaId, second: MediaId): Long

    /** Reverses a link: deletes the relation and its merge-copied mappings. */
    suspend fun unlinkSameWork(relationId: Long)

    /**
     * Title-only candidates for manual linking (§3.4 rule 3). A shared
     * normalized title is a candidate, never proof of sameness.
     */
    suspend fun findCandidatesByNormalizedTitle(normalizedTitle: String): List<MediaId>

    /**
     * Every entity linked to [id] as the same work (§3.4): verified
     * `same_work` relations in either direction. The link itself is the
     * only proof — a shared normalized title is a candidate for manual
     * linking, never a link, so [findCandidatesByNormalizedTitle] is
     * never consulted here. Unverified relations and other relation
     * types are not returned. No new query is needed: the existing
     * `getFromEntity`/`getToEntity` reads already cover both sides.
     */
    suspend fun getLinkedMedia(id: MediaId): List<MediaId>

    /** True when the two entities are the same work by §3.4 rules 1–2. */
    suspend fun isSameWork(first: MediaId, second: MediaId): Boolean
}
