package bacabareng.domain.media.repository

import bacabareng.domain.media.model.CollectionRule
import bacabareng.domain.media.model.MediaProfileAssignment
import bacabareng.domain.media.model.ReadingProfile
import kotlin.time.Instant

interface CollectionRuleRepository {

    suspend fun getAll(): List<CollectionRule>

    suspend fun insert(
        name: String,
        mediaKind: String,
        ruleJson: String,
        ruleVersion: Int,
        isDynamic: Boolean,
        sortOrder: Int,
        createdAt: Instant,
    ): Long

    suspend fun delete(id: Long)
}

interface ReadingProfileRepository {

    suspend fun getAll(): List<ReadingProfile>

    suspend fun getAssignments(profileId: Long): List<MediaProfileAssignment>

    suspend fun insert(
        name: String,
        settingsJson: String,
        isDefault: Boolean,
        createdAt: Instant,
    ): Long

    suspend fun assign(mediaKind: String, localId: Long, profileId: Long)

    suspend fun delete(id: Long)
}
