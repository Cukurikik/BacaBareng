package bacabareng.domain.recommendation

import bacabareng.domain.manga.model.Manga
import bacabareng.domain.recommendation.model.DiscoverReason
import com.bacabareng.app.source.model.SManga
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import kotlin.time.Instant

class DiscoverScorerTest {

    private fun manga(
        id: Long,
        title: String,
        genres: List<String>? = null,
        status: Long = SManga.ONGOING.toLong(),
        source: Long = 1L,
        lastUpdate: Instant? = null,
    ): Manga = Manga.create().copy(
        id = id,
        title = title,
        genre = genres,
        status = status,
        source = source,
        lastUpdate = lastUpdate,
    )

    private fun seed(manga: Manga, readDuration: Long) = DiscoverSeed(manga, readDuration)

    @Test
    fun `read duration weights the seed`() {
        val actionSeed = manga(1, "Action Seed", listOf("Action"))
        val fantasySeed = manga(2, "Fantasy Seed", listOf("Fantasy"))
        val actionCandidate = manga(3, "Action Pick", listOf("Action"))
        val fantasyCandidate = manga(4, "Fantasy Pick", listOf("Fantasy"))

        val scored = DiscoverScorer.score(
            candidates = listOf(fantasyCandidate, actionCandidate),
            seeds = listOf(seed(actionSeed, 900), seed(fantasySeed, 100)),
        )

        scored.map { it.manga.title } shouldBe listOf("Action Pick", "Fantasy Pick")
        (scored[0].score > scored[1].score) shouldBe true
    }

    @Test
    fun `completed seed counts more than ongoing seed with equal read time`() {
        val completedSeed = manga(1, "Done", listOf("Action"), status = SManga.COMPLETED.toLong())
        val ongoingSeed = manga(2, "Going", listOf("Fantasy"))
        val actionCandidate = manga(3, "Action Pick", listOf("Action"))
        val fantasyCandidate = manga(4, "Fantasy Pick", listOf("Fantasy"))

        val scored = DiscoverScorer.score(
            candidates = listOf(fantasyCandidate, actionCandidate),
            seeds = listOf(seed(completedSeed, 100), seed(ongoingSeed, 100)),
        )

        scored.map { it.manga.title } shouldBe listOf("Action Pick", "Fantasy Pick")
    }

    @Test
    fun `genre match ignores case and surrounding spaces`() {
        val seedManga = manga(1, "Seed", listOf("  Action "))
        val candidate = manga(2, "Pick", listOf("action"))

        val scored = DiscoverScorer.score(
            candidates = listOf(candidate),
            seeds = listOf(seed(seedManga, 100)),
        )

        scored.size shouldBe 1
        val reason = scored[0].reasons.single() as DiscoverReason.GenreMatch
        reason.seedTitle shouldBe "Seed"
        reason.sharedGenres shouldBe listOf("action")
    }

    @Test
    fun `seed itself is never recommended and genreless candidates are dropped`() {
        val seedManga = manga(1, "Seed", listOf("Action"))
        val genreless = manga(2, "No Genre")
        val unrelated = manga(3, "Unrelated", listOf("Romance"))

        val scored = DiscoverScorer.score(
            candidates = listOf(seedManga, genreless, unrelated),
            seeds = listOf(seed(seedManga, 100)),
        )

        scored shouldBe emptyList()
    }

    @Test
    fun `zero total read duration scores nothing`() {
        val seedManga = manga(1, "Seed", listOf("Action"))
        val candidate = manga(2, "Pick", listOf("Action"))

        DiscoverScorer.score(
            candidates = listOf(candidate),
            seeds = listOf(seed(seedManga, 0)),
        ) shouldBe emptyList()
    }

    @Test
    fun `every recommendation carries at least one reason naming the seed`() {
        val seedManga = manga(1, "Seed Title", listOf("Action", "Fantasy"))
        val candidate = manga(2, "Pick", listOf("Fantasy", "Action"))

        val scored = DiscoverScorer.score(
            candidates = listOf(candidate),
            seeds = listOf(seed(seedManga, 100)),
        )

        scored.size shouldBe 1
        scored[0].reasons.isNotEmpty() shouldBe true
        scored[0].reasons.filterIsInstance<DiscoverReason.GenreMatch>()
            .all { it.seedTitle == "Seed Title" } shouldBe true
    }

    @Test
    fun `equal scores break ties by title`() {
        val seedManga = manga(1, "Seed", listOf("Action"))
        val bravo = manga(2, "Bravo", listOf("Action"))
        val alpha = manga(3, "Alpha", listOf("Action"))

        val scored = DiscoverScorer.score(
            candidates = listOf(bravo, alpha),
            seeds = listOf(seed(seedManga, 100)),
        )

        scored.map { it.manga.title } shouldBe listOf("Alpha", "Bravo")
    }

    @Test
    fun `fallback takes at most three per source ordered by last update`() {
        val old = Instant.fromEpochMilliseconds(1_000)
        val mid = Instant.fromEpochMilliseconds(2_000)
        val new = Instant.fromEpochMilliseconds(3_000)
        val candidates = listOf(
            manga(1, "S1 Old", source = 1, lastUpdate = old),
            manga(2, "S1 Mid", source = 1, lastUpdate = mid),
            manga(3, "S1 New", source = 1, lastUpdate = new),
            manga(4, "S1 Older", source = 1, lastUpdate = Instant.fromEpochMilliseconds(500)),
            manga(5, "S2 Only", source = 2, lastUpdate = mid),
        )

        val fallback = DiscoverScorer.fallback(
            candidates = candidates,
            sourceNames = mapOf(1L to "Source One", 2L to "Source Two"),
        )

        fallback.map { it.manga.title } shouldBe listOf("S1 New", "S1 Mid", "S2 Only", "S1 Old")
        fallback.map { (it.reasons.single() as DiscoverReason.PopularFallback).sourceName } shouldBe
            listOf("Source One", "Source One", "Source Two", "Source One")
    }

    @Test
    fun `fallback names an unknown source by its id`() {
        val candidate = manga(1, "Pick", source = 99)

        val fallback = DiscoverScorer.fallback(candidates = listOf(candidate), sourceNames = emptyMap())

        (fallback.single().reasons.single() as DiscoverReason.PopularFallback).sourceName shouldBe "99"
    }

    @Test
    fun `blank genre entries never match between seed and candidate`() {
        val seedManga = manga(1, "Seed", listOf("Action", "", "  "))
        val blankCandidate = manga(2, "Blank Pick", listOf("", "   "))
        val actionCandidate = manga(3, "Action Pick", listOf("Action"))

        val scored = DiscoverScorer.score(
            candidates = listOf(blankCandidate, actionCandidate),
            seeds = listOf(seed(seedManga, 100)),
        )

        scored.map { it.manga.title } shouldBe listOf("Action Pick")
        val reason = scored[0].reasons.single() as DiscoverReason.GenreMatch
        reason.sharedGenres shouldBe listOf("Action")
    }

    @Test
    fun `a seed with only blank genres scores nothing`() {
        val seedManga = manga(1, "Seed", listOf("", "  "))
        val candidate = manga(2, "Pick", listOf(""))

        DiscoverScorer.score(
            candidates = listOf(candidate),
            seeds = listOf(seed(seedManga, 100)),
        ) shouldBe emptyList()
    }
}
