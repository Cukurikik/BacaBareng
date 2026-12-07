package bacabareng.data.media

import app.cash.sqldelight.async.coroutines.awaitAsList
import app.cash.sqldelight.async.coroutines.awaitAsOne
import bacabareng.data.Database
import bacabareng.domain.media.ExternalId
import bacabareng.domain.media.MediaId
import bacabareng.domain.media.MediaKind
import bacabareng.domain.media.MediaMerger
import bacabareng.domain.media.TitleNormalizer
import bacabareng.domain.media.repository.MediaRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlin.time.Clock

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class MediaRepositoryImpl(
    private val database: Database,
) : MediaRepository {

    override suspend fun getExternalIds(id: MediaId): List<ExternalId> {
        return database.external_id_mappingQueries
            .getByEntity(id.kind.code, id.localId) {
                    _,
                    _,
                    _,
                    provider,
                    externalId,
                    confidence,
                    provenance,
                    verifiedAt,
                    _,
                ->
                ExternalId(provider, externalId, confidence, provenance, verifiedAt)
            }
            .awaitAsList()
    }

    override suspend fun addExternalId(id: MediaId, externalId: ExternalId) {
        database.external_id_mappingQueries.upsert(
            mediaKind = id.kind.code,
            localId = id.localId,
            provider = externalId.provider,
            externalId = externalId.externalId,
            confidence = externalId.confidence,
            provenance = externalId.provenance,
            verifiedAt = externalId.verifiedAt,
            createdAt = Clock.System.now().toEpochMilliseconds(),
        )
    }

    override suspend fun getTitles(id: MediaId): List<Triple<String, String?, String>> {
        return database.media_titleQueries
            .getByEntity(id.kind.code, id.localId) { _, _, _, title, normalizedTitle, titleKind ->
                Triple(title, normalizedTitle, titleKind)
            }
            .awaitAsList()
    }

    override suspend fun addTitle(id: MediaId, title: String, titleKind: String) {
        val normalizedTitle = TitleNormalizer.normalize(title)
        if (normalizedTitle == null) {
            // NULL never conflicts in the UNIQUE index, so the upsert
            // below would add a duplicate row on every call; keep one
            // stored row per (title, kind) for display instead.
            val alreadyStored = getTitles(id).any { it.first == title && it.third == titleKind }
            if (alreadyStored) return
        }
        database.media_titleQueries.upsert(
            mediaKind = id.kind.code,
            localId = id.localId,
            title = title,
            normalizedTitle = normalizedTitle,
            titleKind = titleKind,
        )
    }

    override suspend fun linkSameWork(first: MediaId, second: MediaId): Long {
        val now = Clock.System.now()
        var relationId = -1L
        database.transaction {
            database.media_relationQueries.upsert(
                fromKind = first.kind.code,
                fromLocalId = first.localId,
                toKind = second.kind.code,
                toLocalId = second.localId,
                relationType = "same_work",
                confidence = 1.0,
                provider = "user",
                verifiedAt = now,
                createdAt = now.toEpochMilliseconds(),
            )
            relationId = database.media_relationQueries
                .getFromEntity(first.kind.code, first.localId) {
                        id,
                        _,
                        _,
                        toKind,
                        toLocalId,
                        relationType,
                        _,
                        _,
                        _,
                        _,
                    ->
                    // The mapper cannot return a nullable id (T : Any), so
                    // it returns whether the row matches and the id is
                    // picked below instead of filtering inside the mapper.
                    id to (
                        toKind == second.kind.code && toLocalId == second.localId &&
                            relationType == "same_work"
                        )
                }
                .executeAsList().firstNotNullOf { (id, matches) -> if (matches) id else null }
            // Cross-copy mappings neither side has (§3.4 step 2).
            val firstMappings = database.external_id_mappingQueries.getByEntity(first.kind.code, first.localId)
                .executeAsList()
            val secondMappings = database.external_id_mappingQueries.getByEntity(second.kind.code, second.localId)
                .executeAsList()
            val secondKeys = secondMappings.map { it.provider to it.external_id }.toSet()
            val firstKeys = firstMappings.map { it.provider to it.external_id }.toSet()
            firstMappings
                .filter { (it.provider to it.external_id) !in secondKeys }
                .forEach { mapping ->
                    database.external_id_mappingQueries.upsert(
                        mediaKind = second.kind.code,
                        localId = second.localId,
                        provider = mapping.provider,
                        externalId = mapping.external_id,
                        confidence = mapping.confidence,
                        provenance = "merge:$relationId",
                        verifiedAt = mapping.verified_at,
                        createdAt = now.toEpochMilliseconds(),
                    )
                }
            secondMappings
                .filter { (it.provider to it.external_id) !in firstKeys }
                .forEach { mapping ->
                    database.external_id_mappingQueries.upsert(
                        mediaKind = first.kind.code,
                        localId = first.localId,
                        provider = mapping.provider,
                        externalId = mapping.external_id,
                        confidence = mapping.confidence,
                        provenance = "merge:$relationId",
                        verifiedAt = mapping.verified_at,
                        createdAt = now.toEpochMilliseconds(),
                    )
                }
        }
        return relationId
    }

    override suspend fun unlinkSameWork(relationId: Long) {
        database.transaction {
            // Delete merge-copied mappings first, then the relation itself.
            database.external_id_mappingQueries.deleteByProvenance(provenance = "merge:$relationId")
            database.media_relationQueries.delete(id = relationId)
        }
    }

    override suspend fun findCandidatesByNormalizedTitle(normalizedTitle: String): List<MediaId> {
        return database.media_titleQueries
            .searchByNormalizedTitle(normalizedTitle) { mediaKind, localId ->
                mediaKind to localId
            }
            .awaitAsList()
            .mapNotNull { (mediaKind, localId) ->
                MediaKind.fromCode(mediaKind)?.let { MediaId(it, localId) }
            }
    }

    override suspend fun getLinkedMedia(id: MediaId): List<MediaId> {
        // Same filter as isSameWork: the relation type must be
        // same_work and the link must be verified. Both directions are
        // read — LinkMangaToSeries stores manga -> series, but a link
        // written the other way round is the same link.
        val outgoing = database.media_relationQueries
            .getFromEntity(id.kind.code, id.localId)
            .awaitAsList()
            .filter { it.relation_type == "same_work" && it.verified_at != null }
            .mapNotNull { row ->
                MediaKind.fromCode(row.to_kind)?.let { MediaId(it, row.to_local_id) }
            }
        val incoming = database.media_relationQueries
            .getToEntity(id.kind.code, id.localId)
            .awaitAsList()
            .filter { it.relation_type == "same_work" && it.verified_at != null }
            .mapNotNull { row ->
                MediaKind.fromCode(row.from_kind)?.let { MediaId(it, row.from_local_id) }
            }
        return (outgoing + incoming).distinct()
    }

    override suspend fun isSameWork(first: MediaId, second: MediaId): Boolean {
        if (MediaMerger.isSameWorkByMapping(getExternalIds(first), getExternalIds(second))) {
            return true
        }
        val relations = database.media_relationQueries
            .getFromEntity(first.kind.code, first.localId) {
                    _,
                    _,
                    _,
                    toKind,
                    toLocalId,
                    relationType,
                    _,
                    _,
                    verifiedAt,
                    _,
                ->
                Triple(toKind, toLocalId, relationType to verifiedAt)
            }
            .awaitAsList()
        return relations.any { (toKind, toLocalId, relation) ->
            toKind == second.kind.code && toLocalId == second.localId &&
                relation.first == "same_work" && relation.second != null
        }
    }
}
