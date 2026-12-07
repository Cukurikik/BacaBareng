package bacabareng.domain.media

import bacabareng.domain.media.model.CollectionRuleDefinition
import bacabareng.domain.media.model.CollectionRuleParser
import bacabareng.domain.media.model.CollectionRulePredicate
import bacabareng.domain.media.model.RuleField
import bacabareng.domain.media.model.RuleOperator
import bacabareng.domain.media.model.RuleValue
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class CollectionRuleDefinitionTest {

    @Test
    fun `parses the 05 section 4-8 all-group example`() {
        CollectionRuleParser.parse(
            """{"v":1,"all":[{"field":"status","op":"=","value":1},{"field":"unread","op":">","value":0}]}""",
        ) shouldBe CollectionRuleDefinition(
            version = 1,
            all = listOf(
                CollectionRulePredicate(RuleField.STATUS, RuleOperator.EQ, RuleValue.NumberValue(1)),
                CollectionRulePredicate(RuleField.UNREAD, RuleOperator.GT, RuleValue.NumberValue(0)),
            ),
            any = emptyList(),
        )
    }

    @Test
    fun `parses an any-group and both groups together`() {
        CollectionRuleParser.parse(
            """{"v":1,"any":[{"field":"genre","op":"=","value":"Action"}]}""",
        )?.any shouldBe listOf(
            CollectionRulePredicate(RuleField.GENRE, RuleOperator.EQ, RuleValue.TextValue("Action")),
        )
        CollectionRuleParser.parse(
            """{"v":1,"all":[{"field":"favorite","op":"=","value":true}],""" +
                """"any":[{"field":"updated_recently","op":"<=","value":7}]}""",
        ) shouldBe CollectionRuleDefinition(
            version = 1,
            all = listOf(
                CollectionRulePredicate(RuleField.FAVORITE, RuleOperator.EQ, RuleValue.BooleanValue(true)),
            ),
            any = listOf(
                CollectionRulePredicate(
                    RuleField.UPDATED_RECENTLY,
                    RuleOperator.LE,
                    RuleValue.NumberValue(7),
                ),
            ),
        )
    }

    @Test
    fun `a rule with neither group parses to empty groups`() {
        CollectionRuleParser.parse("""{"v":1}""") shouldBe CollectionRuleDefinition(
            version = 1,
            all = emptyList(),
            any = emptyList(),
        )
    }

    @Test
    fun `rejects malformed JSON, a non-object root and a non-array group`() {
        CollectionRuleParser.parse("""{"v":1,"all":[""") shouldBe null
        CollectionRuleParser.parse("""[1, 2]""") shouldBe null
        CollectionRuleParser.parse("""{"v":1,"all":{"field":"status"}}""") shouldBe null
    }

    @Test
    fun `rejects a missing or wrong version`() {
        CollectionRuleParser.parse("""{"all":[]}""") shouldBe null
        CollectionRuleParser.parse("""{"v":2,"all":[]}""") shouldBe null
    }

    @Test
    fun `rejects an unknown field or operator`() {
        CollectionRuleParser.parse(
            """{"v":1,"all":[{"field":"score","op":"=","value":8}]}""",
        ) shouldBe null
        CollectionRuleParser.parse(
            """{"v":1,"all":[{"field":"status","op":"!=","value":1}]}""",
        ) shouldBe null
    }

    @Test
    fun `rejects a value of the wrong type`() {
        CollectionRuleParser.parse(
            """{"v":1,"all":[{"field":"status","op":"=","value":"ongoing"}]}""",
        ) shouldBe null
        CollectionRuleParser.parse(
            """{"v":1,"all":[{"field":"favorite","op":"=","value":1}]}""",
        ) shouldBe null
    }

    @Test
    fun `rejects an operator the field does not support`() {
        CollectionRuleParser.parse(
            """{"v":1,"all":[{"field":"genre","op":">","value":"Action"}]}""",
        ) shouldBe null
        CollectionRuleParser.parse(
            """{"v":1,"all":[{"field":"updated_recently","op":"=","value":7}]}""",
        ) shouldBe null
    }

    @Test
    fun `rejects negative counts and a blank genre`() {
        CollectionRuleParser.parse(
            """{"v":1,"all":[{"field":"unread","op":">","value":-1}]}""",
        ) shouldBe null
        CollectionRuleParser.parse(
            """{"v":1,"all":[{"field":"updated_recently","op":"<=","value":-7}]}""",
        ) shouldBe null
        CollectionRuleParser.parse(
            """{"v":1,"all":[{"field":"genre","op":"=","value":"  "}]}""",
        ) shouldBe null
    }

    @Test
    fun `a genre value with surrounding spaces parses trimmed like the editor`() {
        CollectionRuleParser.parse(
            """{"v":1,"all":[{"field":"genre","op":"=","value":"  Action  "}]}""",
        )?.all shouldBe listOf(
            CollectionRulePredicate(RuleField.GENRE, RuleOperator.EQ, RuleValue.TextValue("Action")),
        )
    }

    @Test
    fun `toJson always writes the current version`() {
        val definition = CollectionRuleDefinition(version = 99, all = emptyList(), any = emptyList())
        CollectionRuleParser.parse(definition.toJson()) shouldBe CollectionRuleDefinition(
            version = CollectionRuleParser.CURRENT_VERSION,
            all = emptyList(),
            any = emptyList(),
        )
    }

    @Test
    fun `parser version is 1`() {
        CollectionRuleParser.CURRENT_VERSION shouldBe 1
    }
}
