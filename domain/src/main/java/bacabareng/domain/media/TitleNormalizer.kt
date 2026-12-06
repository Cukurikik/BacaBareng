package bacabareng.domain.media

/**
 * Pure title normalizer (05-data-model-and-migrations.md §3.3).
 * One function, used everywhere a normalized title is needed — never
 * duplicated per screen and never done in SQL.
 *
 * v1 rules: Unicode-aware lowercase; punctuation and separators become
 * spaces (letters of any script are kept as-is — no CJK transliteration
 * in v1); repeated spaces collapse; trailing format filler words
 * ("manga", "manhwa", "manhua", "anime", "drama") are dropped; an
 * empty result is NULL, never an empty string.
 */
object TitleNormalizer {

    const val NORMALIZER_VERSION = 1

    private val fillerWords = setOf("manga", "manhwa", "manhua", "anime", "drama")

    fun normalize(title: String): String? {
        val cleaned = title.lowercase()
            .map { char -> if (char.isLetterOrDigit() || char == ' ') char else ' ' }
            .joinToString("")
            .split(' ')
            .filter { it.isNotEmpty() }
            .dropLastWhile { it in fillerWords }
        return cleaned.joinToString(" ").takeIf { it.isNotEmpty() }
    }
}
