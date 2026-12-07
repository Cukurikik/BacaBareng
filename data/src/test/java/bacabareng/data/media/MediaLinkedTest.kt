package bacabareng.data.media

import bacabareng.data.Database
import bacabareng.data.migration.MigrationTestFixture
import bacabareng.domain.media.MediaId
import bacabareng.domain.media.MediaKind
import io.kotest.matchers.collections.shouldContainExactly
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode

/**
 * Proves `getLinkedMedia` against real SQLDelight: only verified
 * `same_work` relations count, in either direction — the D-06 link
 * (manga -> series) and a link written the other way round both
 * resolve — while an unverified link, a different relation type, and
 * links to other entities are all excluded.
 */
@Execution(ExecutionMode.CONCURRENT)
class MediaLinkedTest {

    private val fixture = MigrationTestFixture()

    private suspend fun v24Database(): Database {
        val built = fixture.buildV20()
        fixture.migrate(built.driver, 21, 25)
        return fixture.createDatabase(built.driver)
    }

    private fun Database.link(
        fromKind: String,
        fromLocalId: Long,
        toKind: String,
        toLocalId: Long,
        relationType: String = "same_work",
        verified: Boolean = true,
    ) {
        media_relationQueries.upsert(
            fromKind = fromKind,
            fromLocalId = fromLocalId,
            toKind = toKind,
            toLocalId = toLocalId,
            relationType = relationType,
            confidence = 1.0,
            provider = "user",
            verifiedAt = if (verified) fixture.base else null,
            createdAt = fixture.base.toEpochMilliseconds(),
        )
    }

    @Test
    fun `getLinkedMedia returns verified same_work links in both directions`() = runTest {
        val database = v24Database()
        val media = MediaRepositoryImpl(database)
        // The D-06 direction: manga -> series.
        database.link("manga", 101, "anime", 201)
        // The same link written the other way round.
        database.link("anime", 202, "manga", 102)
        // Noise: unverified, other type, and a link to another series.
        database.link("manga", 103, "anime", 201, verified = false)
        database.link("manga", 104, "anime", 201, relationType = "related")
        database.link("manga", 105, "anime", 203)

        media.getLinkedMedia(MediaId(MediaKind.ANIME, 201)) shouldContainExactly
            listOf(MediaId(MediaKind.MANGA, 101))
        media.getLinkedMedia(MediaId(MediaKind.MANGA, 101)) shouldContainExactly
            listOf(MediaId(MediaKind.ANIME, 201))
        media.getLinkedMedia(MediaId(MediaKind.ANIME, 202)) shouldContainExactly
            listOf(MediaId(MediaKind.MANGA, 102))
        media.getLinkedMedia(MediaId(MediaKind.ANIME, 203)) shouldContainExactly
            listOf(MediaId(MediaKind.MANGA, 105))
    }

    @Test
    fun `getLinkedMedia is empty when nothing is linked`() = runTest {
        val database = v24Database()
        val media = MediaRepositoryImpl(database)
        database.link("manga", 101, "anime", 201)

        media.getLinkedMedia(MediaId(MediaKind.ANIME, 999)) shouldContainExactly emptyList()
    }
}
