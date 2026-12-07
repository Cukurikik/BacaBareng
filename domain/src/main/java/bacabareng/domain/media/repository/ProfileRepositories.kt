package bacabareng.domain.media.repository

import bacabareng.domain.media.model.CollectionRule
import bacabareng.domain.media.model.CollectionRuleDefinition
import bacabareng.domain.media.model.MediaProfileAssignment
import bacabareng.domain.media.model.ReadingProfile
import kotlin.time.Instant

interface CollectionRuleRepository {

    suspend fun getAll(): List<CollectionRule>

    suspend fun getById(id: Long): CollectionRule?

    suspend fun insert(
        name: String,
        mediaKind: String,
        ruleJson: String,
        ruleVersion: Int,
        isDynamic: Boolean,
        sortOrder: Int,
        createdAt: Instant,
    ): Long

    suspend fun update(
        id: Long,
        name: String,
        mediaKind: String,
        ruleJson: String,
        ruleVersion: Int,
        isDynamic: Boolean,
        sortOrder: Int,
        updatedAt: Instant,
    )

    suspend fun delete(id: Long)

    /**
     * Evaluates a parsed rule in SQL and returns the matching library manga ids,
     * sorted. Each predicate runs as one indexed SQL query; the groups are
     * combined as sets, so no library row is ever filtered in memory. A rule
     * with no predicates matches the whole library.
     */
    suspend fun evaluate(rule: CollectionRuleDefinition, now: Instant): List<Long>

    /**
     * Parses [ruleJson] and evaluates it. A rule that does not parse (malformed
     * JSON, wrong version, unknown field or operator) evaluates to an empty
     * collection, never to a crash and never to the whole library.
     */
    suspend fun evaluateJson(ruleJson: String, now: Instant): List<Long>
}

interface ReadingProfileRepository {

    suspend fun getAll(): List<ReadingProfile>

    suspend fun getById(id: Long): ReadingProfile?

    suspend fun getAssignments(profileId: Long): List<MediaProfileAssignment>

    /**
     * The profile assigned to one title, if any. A title has at most one
     * profile (UNIQUE(media_kind, local_id)).
     */
    suspend fun getAssignmentFor(mediaKind: String, localId: Long): MediaProfileAssignment?

    suspend fun insert(
        name: String,
        settingsJson: String,
        isDefault: Boolean,
        createdAt: Instant,
    ): Long

    suspend fun update(
        id: Long,
        name: String,
        settingsJson: String,
        updatedAt: Instant,
    )

    suspend fun assign(mediaKind: String, localId: Long, profileId: Long)

    /**
     * Removes the title's profile assignment. The title then reads with
     * the global preferences again; nothing about the title itself changes.
     */
    suspend fun unassign(mediaKind: String, localId: Long)

    suspend fun delete(id: Long)
}
