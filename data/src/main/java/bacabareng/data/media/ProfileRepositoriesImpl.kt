package bacabareng.data.media

import app.cash.sqldelight.async.coroutines.awaitAsList
import app.cash.sqldelight.async.coroutines.awaitAsOne
import app.cash.sqldelight.async.coroutines.awaitAsOneOrNull
import bacabareng.data.Database
import bacabareng.data.sync.SyncOutboxPayload
import bacabareng.data.sync.SyncOutboxWriter
import bacabareng.domain.media.model.CollectionRule
import bacabareng.domain.media.model.CollectionRuleDefinition
import bacabareng.domain.media.model.CollectionRuleParser
import bacabareng.domain.media.model.CollectionRulePredicate
import bacabareng.domain.media.model.MediaProfileAssignment
import bacabareng.domain.media.model.ReadingProfile
import bacabareng.domain.media.model.RuleField
import bacabareng.domain.media.model.RuleOperator
import bacabareng.domain.media.model.RuleValue
import bacabareng.domain.media.repository.CollectionRuleRepository
import bacabareng.domain.media.repository.ReadingProfileRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class CollectionRuleRepositoryImpl(
    private val database: Database,
    private val writer: SyncOutboxWriter,
) : CollectionRuleRepository {

    override suspend fun getAll(): List<CollectionRule> {
        return database.collection_ruleQueries.getAll(::mapRule).awaitAsList()
    }

    override suspend fun getById(id: Long): CollectionRule? {
        return database.collection_ruleQueries.getById(id, ::mapRule).awaitAsOneOrNull()
    }

    override suspend fun insert(
        name: String,
        mediaKind: String,
        ruleJson: String,
        ruleVersion: Int,
        isDynamic: Boolean,
        sortOrder: Int,
        createdAt: Instant,
    ): Long {
        return database.collection_ruleQueries.insertReturningId(
            name = name,
            mediaKind = mediaKind,
            ruleJson = ruleJson,
            ruleVersion = ruleVersion.toLong(),
            isDynamic = isDynamic,
            sortOrder = sortOrder.toLong(),
            createdAt = createdAt,
            updatedAt = null,
            updatedBy = writer.deviceId,
        ).executeAsOne()
    }

    override suspend fun update(
        id: Long,
        name: String,
        mediaKind: String,
        ruleJson: String,
        ruleVersion: Int,
        isDynamic: Boolean,
        sortOrder: Int,
        updatedAt: Instant,
    ) {
        database.transaction {
            val current = getById(id)
            // The query bumps the version unconditionally, so an identical
            // re-update is skipped here instead (m5).
            if (current != null &&
                current.name == name &&
                current.ruleJson == ruleJson &&
                current.ruleVersion == ruleVersion &&
                current.isDynamic == isDynamic &&
                current.sortOrder == sortOrder
            ) {
                return@transaction
            }
            database.collection_ruleQueries.updateRule(
                name = name,
                ruleJson = ruleJson,
                ruleVersion = ruleVersion.toLong(),
                isDynamic = isDynamic,
                sortOrder = sortOrder.toLong(),
                updatedAt = updatedAt,
                updatedBy = writer.deviceId,
                id = id,
            )
            if (current != null) {
                writer.record(
                    entityKind = "collection_rule",
                    entityId = id,
                    opType = "upsert",
                    payloadJson = SyncOutboxPayload.collectionRule(
                        name = name,
                        ruleJson = ruleJson,
                        ruleVersion = ruleVersion.toLong(),
                        isDynamic = isDynamic,
                        sortOrder = sortOrder.toLong(),
                    ),
                    newRowVersion = current.rowVersion + 1,
                    now = updatedAt,
                )
            }
        }
    }

    override suspend fun delete(id: Long) {
        database.collection_ruleQueries.deleteById(id)
    }

    override suspend fun evaluateJson(ruleJson: String, now: Instant): List<Long> {
        val rule = CollectionRuleParser.parse(ruleJson) ?: return emptyList()
        return evaluate(rule, now)
    }

    override suspend fun evaluate(rule: CollectionRuleDefinition, now: Instant): List<Long> {
        val libraryIds = database.collection_rule_evaluationQueries.getLibraryMangaIds().awaitAsList().toSet()
        if (libraryIds.isEmpty()) return emptyList()
        val allMatches = rule.all.fold(libraryIds) { matches, predicate ->
            matches intersect evaluatePredicate(predicate, libraryIds, now)
        }
        if (rule.any.isEmpty()) return allMatches.sorted()
        val anyMatches = rule.any.fold(emptySet<Long>()) { matches, predicate ->
            matches union evaluatePredicate(predicate, libraryIds, now)
        }
        return (allMatches intersect anyMatches).sorted()
    }

    private suspend fun evaluatePredicate(
        predicate: CollectionRulePredicate,
        libraryIds: Set<Long>,
        now: Instant,
    ): Set<Long> {
        val queries = database.collection_rule_evaluationQueries
        return when (predicate.field) {
            RuleField.STATUS -> {
                val value = (predicate.value as RuleValue.NumberValue).value
                queries.getMangaIdsByStatus(status = value).awaitAsList().toSet()
            }
            RuleField.SOURCE -> {
                val value = (predicate.value as RuleValue.NumberValue).value
                queries.getMangaIdsBySource(sourceId = value).awaitAsList().toSet()
            }
            RuleField.GENRE -> {
                val value = (predicate.value as RuleValue.TextValue).value
                database.manga_genreQueries.getMangaIdsByGenre(genre = value).awaitAsList().toSet()
            }
            // A smart collection only contains library manga, so
            // favorite = false matches nothing and favorite = true
            // matches the whole library scope.
            RuleField.FAVORITE -> {
                if ((predicate.value as RuleValue.BooleanValue).value) libraryIds else emptySet()
            }
            RuleField.UNREAD -> {
                val value = (predicate.value as RuleValue.NumberValue).value
                when (predicate.op) {
                    RuleOperator.GT -> queries.getMangaIdsWithUnreadMoreThan(minUnread = value)
                        .awaitAsList().toSet()
                    RuleOperator.EQ -> queries.getMangaIdsWithUnreadExactly(exactUnread = value)
                        .awaitAsList().toSet()
                    RuleOperator.LE -> error("unread does not support <=")
                }
            }
            RuleField.UPDATED_RECENTLY -> {
                val days = (predicate.value as RuleValue.NumberValue).value
                queries.getMangaIdsUpdatedSince(since = now.minus(days.days)).awaitAsList().toSet()
            }
        }
    }

    private fun mapRule(
        id: Long,
        name: String,
        mediaKind: String,
        ruleJson: String,
        ruleVersion: Long,
        isDynamic: Boolean,
        sortOrder: Long,
        createdAt: Instant,
        updatedAt: Instant?,
        rowVersion: Long,
        updatedBy: String?,
    ): CollectionRule {
        return CollectionRule(
            id = id,
            name = name,
            mediaKind = mediaKind,
            ruleJson = ruleJson,
            ruleVersion = ruleVersion.toInt(),
            isDynamic = isDynamic,
            sortOrder = sortOrder.toInt(),
            createdAt = createdAt,
            updatedAt = updatedAt,
            rowVersion = rowVersion,
            updatedBy = updatedBy,
        )
    }
}

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class ReadingProfileRepositoryImpl(
    private val database: Database,
    private val writer: SyncOutboxWriter,
) : ReadingProfileRepository {

    override suspend fun getAll(): List<ReadingProfile> {
        return database.reading_profileQueries.getAll(::mapProfile).awaitAsList()
    }

    override suspend fun getById(id: Long): ReadingProfile? {
        return database.reading_profileQueries.getById(id, ::mapProfile).awaitAsOneOrNull()
    }

    override suspend fun getAssignments(profileId: Long): List<MediaProfileAssignment> {
        return database.media_profileQueries.getByProfileId(profileId) { mediaKind, localId ->
            MediaProfileAssignment(mediaKind, localId, profileId)
        }.awaitAsList()
    }

    override suspend fun getAssignmentFor(mediaKind: String, localId: Long): MediaProfileAssignment? {
        val profileId = database.media_profileQueries.getByEntity(mediaKind, localId).awaitAsOneOrNull()
            ?: return null
        return MediaProfileAssignment(mediaKind, localId, profileId)
    }

    override suspend fun insert(
        name: String,
        settingsJson: String,
        isDefault: Boolean,
        createdAt: Instant,
    ): Long {
        return database.reading_profileQueries.insertReturningId(
            name = name,
            settingsJson = settingsJson,
            isDefault = isDefault,
            createdAt = createdAt,
            updatedAt = null,
            updatedBy = writer.deviceId,
        ).executeAsOne()
    }

    override suspend fun update(
        id: Long,
        name: String,
        settingsJson: String,
        updatedAt: Instant,
    ) {
        database.transaction {
            val current = getById(id)
            // The query bumps the version unconditionally, so an identical
            // re-update is skipped here instead (m5).
            if (current != null && current.name == name && current.settingsJson == settingsJson) {
                return@transaction
            }
            database.reading_profileQueries.updateProfile(
                name = name,
                settingsJson = settingsJson,
                updatedAt = updatedAt,
                updatedBy = writer.deviceId,
                id = id,
            )
            if (current != null) {
                writer.record(
                    entityKind = "reading_profile",
                    entityId = id,
                    opType = "upsert",
                    payloadJson = SyncOutboxPayload.readingProfile(
                        name = name,
                        settingsJson = settingsJson,
                    ),
                    newRowVersion = current.rowVersion + 1,
                    now = updatedAt,
                )
            }
        }
    }

    override suspend fun assign(mediaKind: String, localId: Long, profileId: Long) {
        database.media_profileQueries.upsert(mediaKind, localId, profileId)
    }

    override suspend fun unassign(mediaKind: String, localId: Long) {
        database.media_profileQueries.deleteByEntity(mediaKind, localId)
    }

    override suspend fun delete(id: Long) {
        database.reading_profileQueries.deleteById(id)
    }

    private fun mapProfile(
        id: Long,
        name: String,
        settingsJson: String,
        isDefault: Boolean,
        createdAt: Instant,
        updatedAt: Instant?,
        rowVersion: Long,
        updatedBy: String?,
    ): ReadingProfile {
        return ReadingProfile(
            id = id,
            name = name,
            settingsJson = settingsJson,
            isDefault = isDefault,
            createdAt = createdAt,
            updatedAt = updatedAt,
            rowVersion = rowVersion,
            updatedBy = updatedBy,
        )
    }
}
