package bacabareng.domain.media

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class TitleNormalizerTest {

    @Test
    fun `lowercases and collapses spaces`() {
        TitleNormalizer.normalize("  One   Piece  ") shouldBe "one piece"
    }

    @Test
    fun `drops trailing format filler words`() {
        TitleNormalizer.normalize("One Piece Manga") shouldBe "one piece"
        TitleNormalizer.normalize("Attack on Titan Anime") shouldBe "attack on titan"
        TitleNormalizer.normalize("Solo Leveling Manhwa") shouldBe "solo leveling"
    }

    @Test
    fun `keeps filler words that are not trailing`() {
        TitleNormalizer.normalize("Manga Time") shouldBe "manga time"
    }

    @Test
    fun `removes punctuation`() {
        TitleNormalizer.normalize("Re:Zero - Starting Life in Another World") shouldBe
            "re zero starting life in another world"
    }

    @Test
    fun `empty after normalization is null`() {
        TitleNormalizer.normalize("Manga") shouldBe null
        TitleNormalizer.normalize("!!!") shouldBe null
        TitleNormalizer.normalize("   ") shouldBe null
    }

    @Test
    fun `keeps non-latin letters as-is`() {
        TitleNormalizer.normalize("進撃の巨人") shouldBe "進撃の巨人"
    }

    @Test
    fun `normalizer version is 1`() {
        TitleNormalizer.NORMALIZER_VERSION shouldBe 1
    }
}

class CompletionRuleTest {

    @Test
    fun `completed only when count is known positive and all regular watched`() {
        CompletionRule.isCompleted(remoteEpisodeCount = 12, watchedRegular = 12) shouldBe true
        CompletionRule.isCompleted(remoteEpisodeCount = 12, watchedRegular = 11) shouldBe false
        CompletionRule.isCompleted(remoteEpisodeCount = null, watchedRegular = 50) shouldBe false
        CompletionRule.isCompleted(remoteEpisodeCount = 0, watchedRegular = 0) shouldBe false
        CompletionRule.isCompleted(remoteEpisodeCount = 12, watchedRegular = 13) shouldBe false
    }

    @Test
    fun `completed reverts to watching when the count grows`() {
        CompletionRule.reevaluate(WatchStatus.COMPLETED, remoteEpisodeCount = 24, watchedRegular = 12) shouldBe
            WatchStatus.WATCHING
        CompletionRule.reevaluate(WatchStatus.COMPLETED, remoteEpisodeCount = 12, watchedRegular = 12) shouldBe
            WatchStatus.COMPLETED
        CompletionRule.reevaluate(WatchStatus.WATCHING, remoteEpisodeCount = 12, watchedRegular = 12) shouldBe
            WatchStatus.WATCHING
    }
}

class SyncOpIdTest {

    @Test
    fun `op_id format is device kind id version`() {
        SyncOpId.build("device-1", "manga", 42, 3) shouldBe "device-1:manga:42:3"
    }

    @Test
    fun `blank device id is refused`() {
        runCatching { SyncOpId.build("", "manga", 42, 3) }.isFailure shouldBe true
        runCatching { SyncOpId.build("   ", "manga", 42, 3) }.isFailure shouldBe true
    }
}

class MediaMergerTest {

    @Test
    fun `shared provider id with confidence is same work`() {
        val anime = listOf(ExternalId("mal", "21", confidence = 0.9))
        val manga = listOf(ExternalId("mal", "21", confidence = 0.9))
        MediaMerger.isSameWorkByMapping(anime, manga) shouldBe true
    }

    @Test
    fun `shared provider id below confidence without verification is not proof`() {
        val anime = listOf(ExternalId("mal", "21", confidence = 0.5))
        val manga = listOf(ExternalId("mal", "21", confidence = 0.5))
        MediaMerger.isSameWorkByMapping(anime, manga) shouldBe false
    }

    @Test
    fun `verification on one side is proof even at low confidence`() {
        val anime = listOf(
            ExternalId("mal", "21", confidence = 0.5, verifiedAt = kotlin.time.Instant.parse("2024-06-01T00:00:00Z")),
        )
        val manga = listOf(ExternalId("mal", "21", confidence = 0.5))
        MediaMerger.isSameWorkByMapping(anime, manga) shouldBe true
    }

    @Test
    fun `different provider ids are not same work`() {
        val anime = listOf(ExternalId("mal", "21", confidence = 1.0))
        val manga = listOf(ExternalId("mal", "22", confidence = 1.0))
        MediaMerger.isSameWorkByMapping(anime, manga) shouldBe false
    }
}
