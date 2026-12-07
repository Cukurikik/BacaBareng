package bacabareng.domain.collection

import bacabareng.domain.collection.interactor.CreateSmartCollection
import bacabareng.domain.collection.interactor.DeleteSmartCollection
import bacabareng.domain.collection.interactor.GetSmartCollectionContents
import bacabareng.domain.collection.interactor.GetSmartCollections
import bacabareng.domain.collection.interactor.UpdateSmartCollection
import bacabareng.domain.collection.model.SmartCollectionContents
import bacabareng.domain.library.model.LibraryManga
import bacabareng.domain.manga.model.Manga
import bacabareng.domain.manga.repository.MangaRepository
import bacabareng.domain.media.model.CollectionRule
import bacabareng.domain.media.model.CollectionRuleDefinition
import bacabareng.domain.media.model.CollectionRuleParser
import bacabareng.domain.media.model.CollectionRulePredicate
import bacabareng.domain.media.model.RuleField
import bacabareng.domain.media.model.RuleOperator
import bacabareng.domain.media.model.RuleValue
import bacabareng.domain.media.repository.CollectionRuleRepository
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import kotlin.time.Instant

/**
 * F03 domain slice (05 §4.8): the rule JSON built by the editor round-trips
 * through the parser; the contents use case reports the three states
 * (populated / valid-but-empty / invalid rule) explicitly; CRUD goes through
 * the repository; and the manga load asks the repository for exactly the
 * evaluated ids — the whole library is never loaded to be filtered in
 * memory (the strict mock throws on any unstubbed call such as
 * getLibraryManga()).
 */
@Execution(ExecutionMode.CONCURRENT)
class SmartCollectionTest {

    private val now = Instant.parse("2024-06-11T00:00:00Z")

    private fun libraryManga(id: Long): LibraryManga {
        return LibraryManga(
            manga = Manga.create().copy(id = id, title = "Manga $id"),
            categories = emptyList(),
            totalChapters = 2,
            readCount = 1,
            bookmarkCount = 0,
            latestUpload = null,
            chapterFetchedAt = null,
            lastRead = null,
        )
    }

    private fun rule(
        id: Long = 1,
        name: String = "Unread",
        ruleJson: String = """{"v":1,"all":[{"field":"unread","op":">","value":0}]}""",
        sortOrder: Int = 0,
    ): CollectionRule {
        return CollectionRule(
            id = id,
            name = name,
            mediaKind = "manga",
            ruleJson = ruleJson,
            ruleVersion = 1,
            isDynamic = true,
            sortOrder = sortOrder,
            createdAt = now,
            updatedAt = null,
            rowVersion = 1,
            updatedBy = null,
        )
    }

    private class FakeRuleRepository(
        initial: List<CollectionRule> = emptyList(),
    ) : CollectionRuleRepository {
        val rules = initial.associateBy { it.id }.toMutableMap()
        var evaluatedDefinition: CollectionRuleDefinition? = null
        var evaluatedIds: List<Long> = emptyList()
        private var nextId = (initial.maxOfOrNull { it.id } ?: 0) + 1

        override suspend fun getAll(): List<CollectionRule> {
            return rules.values.sortedWith(compareBy({ it.sortOrder }, { it.id }))
        }

        override suspend fun getById(id: Long): CollectionRule? = rules[id]

        override suspend fun insert(
            name: String,
            mediaKind: String,
            ruleJson: String,
            ruleVersion: Int,
            isDynamic: Boolean,
            sortOrder: Int,
            createdAt: Instant,
        ): Long {
            val id = nextId++
            rules[id] = CollectionRule(
                id = id,
                name = name,
                mediaKind = mediaKind,
                ruleJson = ruleJson,
                ruleVersion = ruleVersion,
                isDynamic = isDynamic,
                sortOrder = sortOrder,
                createdAt = createdAt,
                updatedAt = null,
                rowVersion = 1,
                updatedBy = null,
            )
            return id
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
            val existing = rules[id] ?: return
            rules[id] = existing.copy(
                name = name,
                mediaKind = mediaKind,
                ruleJson = ruleJson,
                ruleVersion = ruleVersion,
                isDynamic = isDynamic,
                sortOrder = sortOrder,
                updatedAt = updatedAt,
                rowVersion = existing.rowVersion + 1,
            )
        }

        override suspend fun delete(id: Long) {
            rules.remove(id)
        }

        override suspend fun evaluate(rule: CollectionRuleDefinition, now: Instant): List<Long> {
            evaluatedDefinition = rule
            return evaluatedIds
        }

        override suspend fun evaluateJson(ruleJson: String, now: Instant): List<Long> {
            val parsed = CollectionRuleParser.parse(ruleJson) ?: return emptyList()
            return evaluate(parsed, now)
        }
    }

    private fun mangaRepository(returning: Map<List<Long>, List<LibraryManga>>): MangaRepository {
        val repository = mockk<MangaRepository>()
        returning.forEach { (ids, items) ->
            coEvery { repository.getLibraryMangaByIds(ids) } returns items
        }
        return repository
    }

    @Test
    fun `a definition built by the editor serializes back to what the parser accepts`() = runTest {
        val definition = CollectionRuleDefinition(
            version = 1,
            all = listOf(
                CollectionRulePredicate(RuleField.STATUS, RuleOperator.EQ, RuleValue.NumberValue(1)),
                CollectionRulePredicate(RuleField.UNREAD, RuleOperator.GT, RuleValue.NumberValue(0)),
            ),
            any = listOf(
                CollectionRulePredicate(RuleField.GENRE, RuleOperator.EQ, RuleValue.TextValue("Action")),
            ),
        )
        CollectionRuleParser.parse(definition.toJson()) shouldBe definition
    }

    @Test
    fun `an empty definition serializes to a rule matching the whole library`() = runTest {
        val definition = CollectionRuleDefinition(version = 1, all = emptyList(), any = emptyList())
        CollectionRuleParser.parse(definition.toJson()) shouldBe definition
    }

    @Test
    fun `every allowed operator reaches evaluation as the parsed predicate`() = runTest {
        val cases = listOf(
            """{"field":"status","op":"=","value":2}""" to
                CollectionRulePredicate(RuleField.STATUS, RuleOperator.EQ, RuleValue.NumberValue(2)),
            """{"field":"source","op":"=","value":7}""" to
                CollectionRulePredicate(RuleField.SOURCE, RuleOperator.EQ, RuleValue.NumberValue(7)),
            """{"field":"genre","op":"=","value":"Drama"}""" to
                CollectionRulePredicate(RuleField.GENRE, RuleOperator.EQ, RuleValue.TextValue("Drama")),
            """{"field":"favorite","op":"=","value":true}""" to
                CollectionRulePredicate(RuleField.FAVORITE, RuleOperator.EQ, RuleValue.BooleanValue(true)),
            """{"field":"unread","op":">","value":0}""" to
                CollectionRulePredicate(RuleField.UNREAD, RuleOperator.GT, RuleValue.NumberValue(0)),
            """{"field":"unread","op":"=","value":0}""" to
                CollectionRulePredicate(RuleField.UNREAD, RuleOperator.EQ, RuleValue.NumberValue(0)),
            """{"field":"updated_recently","op":"<=","value":7}""" to
                CollectionRulePredicate(
                    RuleField.UPDATED_RECENTLY,
                    RuleOperator.LE,
                    RuleValue.NumberValue(7),
                ),
        )
        for ((predicateJson, expected) in cases) {
            val fakeRules = FakeRuleRepository()
            fakeRules.evaluatedIds = listOf(1)
            val contents = GetSmartCollectionContents(
                fakeRules,
                mangaRepository(mapOf(listOf(1L) to listOf(libraryManga(1)))),
            )
            contents.await(rule(ruleJson = """{"v":1,"all":[$predicateJson]}"""), now) shouldBe
                SmartCollectionContents.Populated(listOf(libraryManga(1)))
            fakeRules.evaluatedDefinition?.all shouldBe listOf(expected)
        }
    }

    @Test
    fun `a valid rule with matches loads exactly the evaluated ids`() = runTest {
        val fakeRules = FakeRuleRepository()
        fakeRules.evaluatedIds = listOf(2, 5)
        val manga = mangaRepository(mapOf(listOf(2L, 5L) to listOf(libraryManga(2), libraryManga(5))))
        val contents = GetSmartCollectionContents(fakeRules, manga)
        contents.await(rule(), now) shouldBe SmartCollectionContents.Populated(
            listOf(libraryManga(2), libraryManga(5)),
        )
        coVerify(exactly = 1) { manga.getLibraryMangaByIds(listOf(2, 5)) }
    }

    @Test
    fun `a valid rule with no matches is an explicit empty state`() = runTest {
        val fakeRules = FakeRuleRepository()
        fakeRules.evaluatedIds = emptyList()
        val manga = mockk<MangaRepository>()
        val contents = GetSmartCollectionContents(fakeRules, manga)
        contents.await(rule(), now) shouldBe SmartCollectionContents.Empty
        coVerify(exactly = 0) { manga.getLibraryMangaByIds(any()) }
    }

    @Test
    fun `a valid rule whose matches left the library is an explicit empty state`() = runTest {
        val fakeRules = FakeRuleRepository()
        fakeRules.evaluatedIds = listOf(1)
        val manga = mangaRepository(mapOf(listOf(1L) to emptyList()))
        val contents = GetSmartCollectionContents(fakeRules, manga)
        contents.await(rule(), now) shouldBe SmartCollectionContents.Empty
        coVerify(exactly = 1) { manga.getLibraryMangaByIds(listOf(1)) }
    }

    @Test
    fun `a rule whose JSON does not parse is an honest invalid state naming the rule`() = runTest {
        val fakeRules = FakeRuleRepository()
        fakeRules.evaluatedIds = listOf(1)
        val manga = mockk<MangaRepository>()
        val contents = GetSmartCollectionContents(fakeRules, manga)
        contents.await(rule(name = "Broken Rule", ruleJson = """{"v":1,"all":["""), now) shouldBe
            SmartCollectionContents.InvalidRule("Broken Rule")
        contents.await(
            rule(name = "Score Rule", ruleJson = """{"v":1,"all":[{"field":"score","op":"=","value":8}]}"""),
            now,
        ) shouldBe SmartCollectionContents.InvalidRule("Score Rule")
        coVerify(exactly = 0) { manga.getLibraryMangaByIds(any()) }
    }

    @Test
    fun `an unknown rule id resolves to null`() = runTest {
        val contents = GetSmartCollectionContents(FakeRuleRepository(), mockk())
        contents.await(99, now) shouldBe null
    }

    @Test
    fun `collections list in sort order`() = runTest {
        val fakeRules = FakeRuleRepository(
            listOf(rule(id = 2, sortOrder = 1), rule(id = 1, sortOrder = 0)),
        )
        GetSmartCollections(fakeRules).await().map { it.id } shouldContainExactly listOf(1L, 2L)
    }

    @Test
    fun `creating a collection stores it after the existing sort order`() = runTest {
        val fakeRules = FakeRuleRepository(listOf(rule(id = 1, sortOrder = 3)))
        val create = CreateSmartCollection(fakeRules)
        create.await("New", """{"v":1,"all":[]}""") shouldBe CreateSmartCollection.Result.Success(2)
        fakeRules.getById(2)?.sortOrder shouldBe 4
        fakeRules.getById(2)?.name shouldBe "New"
    }

    @Test
    fun `creating rejects a blank name and an unparsable rule`() = runTest {
        val fakeRules = FakeRuleRepository()
        val create = CreateSmartCollection(fakeRules)
        create.await("", """{"v":1,"all":[]}""") shouldBe CreateSmartCollection.Result.InvalidName
        create.await("Bad", """{"v":1,"all":[""") shouldBe CreateSmartCollection.Result.InvalidRule
        fakeRules.getAll() shouldBe emptyList()
    }

    @Test
    fun `updating a collection changes its name and rule`() = runTest {
        val fakeRules = FakeRuleRepository(listOf(rule()))
        val update = UpdateSmartCollection(fakeRules)
        update.await(
            rule(),
            "Renamed",
            """{"v":1,"all":[{"field":"status","op":"=","value":2}]}""",
        ) shouldBe UpdateSmartCollection.Result.Success
        fakeRules.getById(1)?.let {
            it.name shouldBe "Renamed"
            it.ruleJson shouldBe """{"v":1,"all":[{"field":"status","op":"=","value":2}]}"""
            it.rowVersion shouldBe 2L
        } ?: error("updated rule not found")
    }

    @Test
    fun `updating rejects a blank name and an unparsable rule without touching the stored rule`() = runTest {
        val fakeRules = FakeRuleRepository(listOf(rule()))
        val update = UpdateSmartCollection(fakeRules)
        update.await(rule(), "", """{"v":1,"all":[]}""") shouldBe UpdateSmartCollection.Result.InvalidName
        update.await(rule(), "Bad", """not json""") shouldBe UpdateSmartCollection.Result.InvalidRule
        fakeRules.getById(1) shouldBe rule()
    }

    @Test
    fun `deleting a collection removes it`() = runTest {
        val fakeRules = FakeRuleRepository(listOf(rule(id = 1), rule(id = 2)))
        DeleteSmartCollection(fakeRules).await(1) shouldBe DeleteSmartCollection.Result.Success
        fakeRules.getAll().map { it.id } shouldContainExactly listOf(2L)
    }
}
