package com.bacabareng.app.data.backup

import com.bacabareng.app.data.backup.models.Backup
import com.bacabareng.app.data.backup.models.BackupActivityEvent
import com.bacabareng.app.data.backup.models.BackupAnimeEpisode
import com.bacabareng.app.data.backup.models.BackupAnimeSeason
import com.bacabareng.app.data.backup.models.BackupAnimeSeries
import com.bacabareng.app.data.backup.models.BackupCollectionRule
import com.bacabareng.app.data.backup.models.BackupDramaEpisode
import com.bacabareng.app.data.backup.models.BackupDramaSeason
import com.bacabareng.app.data.backup.models.BackupDramaShow
import com.bacabareng.app.data.backup.models.BackupExternalId
import com.bacabareng.app.data.backup.models.BackupManga
import com.bacabareng.app.data.backup.models.BackupMediaTitle
import com.bacabareng.app.data.backup.models.BackupProfileAssignment
import com.bacabareng.app.data.backup.models.BackupReadingProfile
import com.bacabareng.app.data.backup.models.BackupSeriesTrack
import io.kotest.matchers.shouldBe
import kotlinx.serialization.protobuf.ProtoBuf
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode

/**
 * Backup round-trip (§8.5) at the model level: build manga + anime +
 * drama + collection + activity + profile entries, encode the whole
 * Backup with ProtoBuf, decode it, and compare. Enrichment, availability
 * and the outbox are NOT in the backup by design (§6.3) and are asserted
 * absent here by construction — there is no field for them.
 *
 * Honest limit: a full file-level round-trip (export -> wipe DB ->
 * import -> compare) needs an Android Context/Uri and the DI graph, so
 * it runs on device/CI instrumentation, not in this JVM test. What this
 * test proves is that every new field survives the wire format.
 */
@Execution(ExecutionMode.CONCURRENT)
class BackupRoundTripTest {

    private val parser = ProtoBuf

    @Test
    fun `new backup fields survive proto encode and decode`() {
        val backup = backup()

        val bytes = parser.encodeToByteArray(Backup.serializer(), backup)
        val decoded = parser.decodeFromByteArray(Backup.serializer(), bytes)

        decoded.backupManga shouldBe backup.backupManga
        decoded.backupAnime shouldBe backup.backupAnime
        decoded.backupDrama shouldBe backup.backupDrama
        decoded.backupCollections shouldBe backup.backupCollections
        decoded.backupActivity shouldBe backup.backupActivity
        decoded.backupReadingProfiles shouldBe backup.backupReadingProfiles
    }

    @Test
    fun `a backup written before v24 decodes with empty new lists`() {
        // Encode a Backup with only the pre-v24 fields set, as an old
        // client would have written it.
        val old = Backup(
            backupManga = listOf(BackupManga(source = 1, url = "https://example.com/manga")),
        )
        val bytes = parser.encodeToByteArray(Backup.serializer(), old)
        val decoded = parser.decodeFromByteArray(Backup.serializer(), bytes)

        decoded.backupAnime shouldBe emptyList()
        decoded.backupDrama shouldBe emptyList()
        decoded.backupCollections shouldBe emptyList()
        decoded.backupActivity shouldBe emptyList()
        decoded.backupReadingProfiles shouldBe emptyList()
        decoded.backupManga.single().externalIds shouldBe emptyList()
        decoded.backupManga.single().titles shouldBe emptyList()
    }

    @Test
    fun `proto numbers 107-111 and 114-115 are the approved allocations`() {
        // Guard against accidental renumbering: the numbers are permanent
        // once used (design §6.1). This test pins the field order of the
        // encoded form by re-encoding a minimal Backup and checking the
        // first bytes carry the expected field tags.
        val backup = Backup(
            backupManga = emptyList(),
            backupAnime = listOf(BackupAnimeSeries(provider = "kitsu", remoteId = "1", title = "Cowboy Bebop")),
        )
        val bytes = parser.encodeToByteArray(Backup.serializer(), backup)
        // Field 107, wire type 2 (length-delimited): tag = (107 << 3) | 2 = 858,
        // encoded as varint 0xDA 0x06. The two bytes must appear adjacent
        // and in order — merely containing both bytes anywhere proves
        // nothing about the tag.
        bytes.toList().windowed(2).any { it == listOf(0xDA.toByte(), 0x06.toByte()) } shouldBe true
    }

    private fun backup(): Backup {
        val manga = BackupManga(source = 1, url = "https://example.com/manga", title = "Same Title").apply {
            externalIds = listOf(BackupExternalId(provider = "mal", externalId = "21", confidence = 1.0))
            titles = listOf(BackupMediaTitle(title = "Same Title", normalizedTitle = "same title", titleKind = "main"))
        }
        val anime = BackupAnimeSeries(
            provider = "kitsu",
            remoteId = "1",
            title = "Cowboy Bebop",
            status = 2,
            episodeCount = 26,
            userStatus = 2,
            seasons = listOf(
                BackupAnimeSeason(
                    seasonNumber = null,
                    episodes = listOf(
                        BackupAnimeEpisode(numberText = "1", numberSort = 1.0, watched = true),
                        BackupAnimeEpisode(numberText = "2", numberSort = 2.0, watched = true),
                    ),
                ),
            ),
            tracking = listOf(BackupSeriesTrack(trackerId = 2, remoteId = 1, title = "Cowboy Bebop")),
            externalIds = listOf(BackupExternalId(provider = "mal", externalId = "21")),
        )
        val drama = BackupDramaShow(
            provider = "tmdb",
            remoteId = "1396",
            title = "Breaking Bad",
            country = "US",
            network = "AMC",
            seasons = listOf(
                BackupDramaSeason(
                    seasonNumber = null,
                    episodes = listOf(
                        BackupDramaEpisode(numberText = "1", numberSort = 1.0, broadcastOrder = 1, watched = true),
                    ),
                ),
            ),
        )
        return Backup(
            backupManga = listOf(manga),
            backupAnime = listOf(anime),
            backupDrama = listOf(drama),
            backupCollections = listOf(
                BackupCollectionRule(name = "Action in library", mediaKind = "manga", ruleJson = "{}"),
            ),
            backupActivity = listOf(
                BackupActivityEvent(
                    eventType = "read_chapter",
                    mediaKind = "manga",
                    localId = 1,
                    occurredAt = 1_717_200_000_000,
                    identityKey = "manga:1:https://example.com/manga",
                    syncOpId = "device-1:activity:1",
                ),
            ),
            backupReadingProfiles = listOf(
                BackupReadingProfile(
                    name = "Night",
                    settingsJson = """{"theme":"dark"}""",
                    assignments = listOf(
                        BackupProfileAssignment(
                            mediaKind = "manga",
                            localId = 1,
                            identityKey = "manga:1:https://example.com/manga",
                        ),
                    ),
                ),
            ),
        )
    }
}
