package bacabareng.domain.media.model

import kotlinx.serialization.Serializable
import kotlin.time.Instant

@Serializable
data class CollectionRule(
    val id: Long,
    val name: String,
    val mediaKind: String,
    val ruleJson: String,
    val ruleVersion: Int,
    val isDynamic: Boolean,
    val sortOrder: Int,
    val createdAt: Instant,
    val updatedAt: Instant?,
    val rowVersion: Long,
    val updatedBy: String?,
)

@Serializable
data class ReadingProfile(
    val id: Long,
    val name: String,
    val settingsJson: String,
    val isDefault: Boolean,
    val createdAt: Instant,
    val updatedAt: Instant?,
    val rowVersion: Long,
    val updatedBy: String?,
)

@Serializable
data class MediaProfileAssignment(
    val mediaKind: String,
    val localId: Long,
    val profileId: Long,
)
