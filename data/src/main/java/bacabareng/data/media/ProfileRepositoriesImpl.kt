package bacabareng.data.media

import app.cash.sqldelight.async.coroutines.awaitAsList
import app.cash.sqldelight.async.coroutines.awaitAsOne
import bacabareng.data.Database
import bacabareng.domain.media.model.CollectionRule
import bacabareng.domain.media.model.MediaProfileAssignment
import bacabareng.domain.media.model.ReadingProfile
import bacabareng.domain.media.repository.CollectionRuleRepository
import bacabareng.domain.media.repository.ReadingProfileRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlin.time.Clock
import kotlin.time.Instant

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class CollectionRuleRepositoryImpl(
    private val database: Database,
) : CollectionRuleRepository {

    override suspend fun getAll(): List<CollectionRule> {
        return database.collection_ruleQueries.getAll {
                id,
                name,
                mediaKind,
                ruleJson,
                ruleVersion,
                isDynamic,
                sortOrder,
                createdAt,
                updatedAt,
                rowVersion,
                updatedBy,
            ->
            CollectionRule(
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
        }.awaitAsList()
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
            updatedBy = null,
        ).executeAsOne()
    }

    override suspend fun delete(id: Long) {
        database.collection_ruleQueries.deleteById(id)
    }
}

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class ReadingProfileRepositoryImpl(
    private val database: Database,
) : ReadingProfileRepository {

    override suspend fun getAll(): List<ReadingProfile> {
        return database.reading_profileQueries.getAll {
                id,
                name,
                settingsJson,
                isDefault,
                createdAt,
                updatedAt,
                rowVersion,
                updatedBy,
            ->
            ReadingProfile(
                id = id,
                name = name,
                settingsJson = settingsJson,
                isDefault = isDefault,
                createdAt = createdAt,
                updatedAt = updatedAt,
                rowVersion = rowVersion,
                updatedBy = updatedBy,
            )
        }.awaitAsList()
    }

    override suspend fun getAssignments(profileId: Long): List<MediaProfileAssignment> {
        return database.media_profileQueries.getByProfileId(profileId) { mediaKind, localId ->
            MediaProfileAssignment(mediaKind, localId, profileId)
        }.awaitAsList()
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
            updatedBy = null,
        ).executeAsOne()
    }

    override suspend fun assign(mediaKind: String, localId: Long, profileId: Long) {
        database.media_profileQueries.upsert(mediaKind, localId, profileId)
    }

    override suspend fun delete(id: Long) {
        database.reading_profileQueries.deleteById(id)
    }
}
