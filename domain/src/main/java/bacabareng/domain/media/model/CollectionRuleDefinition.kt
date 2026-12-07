package bacabareng.domain.media.model

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

/**
 * Structured, versioned form of a `collection_rule.rule_json` (F03, 05 §4.8).
 *
 * Rule JSON schema v1:
 * ```json
 * {"v":1,"all":[{"field":"status","op":"=","value":1}],"any":[{"field":"genre","op":"=","value":"Action"}]}
 * ```
 * `all` is an AND group, `any` is an OR group; when both are present a manga
 * must satisfy both groups. A rule with neither group matches the whole
 * library. The allowed (field, op, value) combinations are fixed below;
 * anything else is not a rule.
 *
 * Parsing never throws and never invents a rule: malformed JSON, a wrong
 * version, an unknown field or operator, or a value of the wrong type all
 * parse to null, and the repository evaluates a null rule to an empty
 * collection instead of crashing or returning the whole library.
 */
enum class RuleField {
    STATUS,
    SOURCE,
    GENRE,
    FAVORITE,
    UNREAD,
    UPDATED_RECENTLY,
}

enum class RuleOperator {
    EQ,
    GT,
    LE,
}

sealed interface RuleValue {
    data class NumberValue(val value: Long) : RuleValue
    data class TextValue(val value: String) : RuleValue
    data class BooleanValue(val value: Boolean) : RuleValue
}

data class CollectionRulePredicate(
    val field: RuleField,
    val op: RuleOperator,
    val value: RuleValue,
)

data class CollectionRuleDefinition(
    val version: Int,
    val all: List<CollectionRulePredicate>,
    val any: List<CollectionRulePredicate>,
) {

    /**
     * Serializes back to the v1 rule JSON the parser accepts, so a rule built
     * by the editor round-trips through [CollectionRuleParser.parse] exactly.
     * The version is always written as the current one, so a definition
     * carrying any other version still serializes to a rule the parser
     * accepts instead of one it rejects.
     */
    fun toJson(): String {
        return buildJsonObject {
            put("v", CollectionRuleParser.CURRENT_VERSION)
            putJsonArray("all") {
                all.forEach { add(it.toJsonObject()) }
            }
            putJsonArray("any") {
                any.forEach { add(it.toJsonObject()) }
            }
        }.toString()
    }
}

private fun CollectionRulePredicate.toJsonObject(): JsonObject {
    return buildJsonObject {
        put("field", field.jsonName)
        put("op", op.jsonName)
        put("value", value.toJsonElement())
    }
}

private val RuleField.jsonName: String
    get() = when (this) {
        RuleField.STATUS -> "status"
        RuleField.SOURCE -> "source"
        RuleField.GENRE -> "genre"
        RuleField.FAVORITE -> "favorite"
        RuleField.UNREAD -> "unread"
        RuleField.UPDATED_RECENTLY -> "updated_recently"
    }

private val RuleOperator.jsonName: String
    get() = when (this) {
        RuleOperator.EQ -> "="
        RuleOperator.GT -> ">"
        RuleOperator.LE -> "<="
    }

private fun RuleValue.toJsonElement(): JsonPrimitive {
    return when (this) {
        is RuleValue.NumberValue -> JsonPrimitive(value)
        is RuleValue.TextValue -> JsonPrimitive(value)
        is RuleValue.BooleanValue -> JsonPrimitive(value)
    }
}

object CollectionRuleParser {

    const val CURRENT_VERSION = 1

    fun parse(ruleJson: String): CollectionRuleDefinition? {
        val root = try {
            Json.parseToJsonElement(ruleJson).jsonObject
        } catch (_: IllegalArgumentException) {
            return null
        }
        val version = root["v"]?.jsonPrimitive?.longOrNull?.toInt() ?: return null
        if (version != CURRENT_VERSION) return null
        val all = root["all"]?.let { parsePredicates(it) ?: return null } ?: emptyList()
        val any = root["any"]?.let { parsePredicates(it) ?: return null } ?: emptyList()
        return CollectionRuleDefinition(version = version, all = all, any = any)
    }

    private fun parsePredicates(element: kotlinx.serialization.json.JsonElement): List<CollectionRulePredicate>? {
        return try {
            element.jsonArray.map { item -> parsePredicate(item.jsonObject) ?: return null }
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    private fun parsePredicate(predicate: JsonObject): CollectionRulePredicate? {
        val field = when (predicate["field"]?.jsonPrimitive?.takeIf { it.isString }?.content) {
            "status" -> RuleField.STATUS
            "source" -> RuleField.SOURCE
            "genre" -> RuleField.GENRE
            "favorite" -> RuleField.FAVORITE
            "unread" -> RuleField.UNREAD
            "updated_recently" -> RuleField.UPDATED_RECENTLY
            else -> return null
        }
        val op = when (predicate["op"]?.jsonPrimitive?.takeIf { it.isString }?.content) {
            "=" -> RuleOperator.EQ
            ">" -> RuleOperator.GT
            "<=" -> RuleOperator.LE
            else -> return null
        }
        val value = parseValue(field, op, predicate) ?: return null
        return CollectionRulePredicate(field = field, op = op, value = value)
    }

    private fun parseValue(field: RuleField, op: RuleOperator, predicate: JsonObject): RuleValue? {
        val primitive = predicate["value"]?.jsonPrimitive ?: return null
        return when (field) {
            RuleField.STATUS, RuleField.SOURCE -> {
                if (op != RuleOperator.EQ) return null
                primitive.longOrNull?.let { RuleValue.NumberValue(it) }
            }
            RuleField.GENRE -> {
                if (op != RuleOperator.EQ) return null
                // Trimmed like the editor trims, so a rule with spaces
                // around the genre evaluates the same from any source.
                val text = primitive.takeIf { it.isString }?.content?.trim()
                    ?.takeIf { it.isNotBlank() }
                    ?: return null
                RuleValue.TextValue(text)
            }
            RuleField.FAVORITE -> {
                if (op != RuleOperator.EQ) return null
                primitive.booleanOrNull?.let { RuleValue.BooleanValue(it) }
            }
            RuleField.UNREAD -> {
                if (op != RuleOperator.EQ && op != RuleOperator.GT) return null
                primitive.longOrNull?.takeIf { it >= 0 }?.let { RuleValue.NumberValue(it) }
            }
            RuleField.UPDATED_RECENTLY -> {
                if (op != RuleOperator.LE) return null
                primitive.longOrNull?.takeIf { it >= 0 }?.let { RuleValue.NumberValue(it) }
            }
        }
    }
}
