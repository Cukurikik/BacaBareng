package bacabareng.domain.media.model

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

/**
 * Structured, versioned form of a `reading_profile.settings_json` (F05).
 *
 * Settings JSON schema v1:
 * ```json
 * {"v":1,"readingMode":2,"imageScaleType":1,"zoomStart":1,"cropBorders":false,
 *  "cropBordersWebtoon":false,"webtoonSidePadding":0,"navigationModePager":0,
 *  "navigationModeWebtoon":0}
 * ```
 * Every field is optional; a missing field means "follow the global reader
 * preference". Only settings with an honest per-title application path are
 * in v1: the reader resolves them per open manga in
 * `ReaderSettingsViewModel`. Settings that are activity- or window-wide
 * (reader theme, custom brightness, color filter, grayscale, inverted
 * colors, fullscreen, keep-screen-on, auto-scroll) and the WebGPU-only
 * settings have no per-title path and are deliberately out of v1.
 *
 * Parsing never throws and never invents settings: malformed JSON, a wrong
 * version, an unknown field, a value of the wrong type, or a value outside
 * its range all parse to null, and the caller falls back to the global
 * preferences instead of crashing.
 */
data class ReadingProfileSettings(
    val version: Int = ReadingProfileSettingsParser.CURRENT_VERSION,
    val readingMode: Int? = null,
    val imageScaleType: Int? = null,
    val zoomStart: Int? = null,
    val cropBorders: Boolean? = null,
    val cropBordersWebtoon: Boolean? = null,
    val webtoonSidePadding: Int? = null,
    val navigationModePager: Int? = null,
    val navigationModeWebtoon: Int? = null,
) {

    /**
     * True when no field is set, so the profile changes nothing and the
     * title reads exactly as the global preferences say.
     */
    val isEmpty: Boolean
        get() = readingMode == null &&
            imageScaleType == null &&
            zoomStart == null &&
            cropBorders == null &&
            cropBordersWebtoon == null &&
            webtoonSidePadding == null &&
            navigationModePager == null &&
            navigationModeWebtoon == null

    /**
     * Serializes back to the v1 settings JSON the parser accepts, so
     * settings built by the editor round-trip through
     * [ReadingProfileSettingsParser.parse] exactly. Only set fields are
     * written; an unset field stays unset instead of freezing the global
     * value it happened to have when the profile was saved.
     */
    fun toJson(): String {
        return buildJsonObject {
            put("v", version)
            readingMode?.let { put("readingMode", it) }
            imageScaleType?.let { put("imageScaleType", it) }
            zoomStart?.let { put("zoomStart", it) }
            cropBorders?.let { put("cropBorders", it) }
            cropBordersWebtoon?.let { put("cropBordersWebtoon", it) }
            webtoonSidePadding?.let { put("webtoonSidePadding", it) }
            navigationModePager?.let { put("navigationModePager", it) }
            navigationModeWebtoon?.let { put("navigationModeWebtoon", it) }
        }.toString()
    }
}

/**
 * A profile resolved against the global preferences: every v1 field has a
 * concrete value, so the reader can apply it without re-reading the
 * globals. Built by [ReadingProfileSettingsResolver].
 */
data class ResolvedReadingSettings(
    val readingMode: Int,
    val imageScaleType: Int,
    val zoomStart: Int,
    val cropBorders: Boolean,
    val cropBordersWebtoon: Boolean,
    val webtoonSidePadding: Int,
    val navigationModePager: Int,
    val navigationModeWebtoon: Int,
)

object ReadingProfileSettingsResolver {

    /**
     * Resolves the settings a title actually reads with.
     *
     * Precedence, per the F05 invariant: a per-manga reading mode
     * (`viewerFlags`, non-zero) wins over the profile, which wins over the
     * global preferences. Every other field: the profile wins over the
     * globals, and a field the profile leaves unset follows the globals.
     * A null or corrupt profile ([ReadingProfileSettingsParser.parse]
     * returns null for it) is the same as no profile: the title reads with
     * the globals.
     */
    fun resolve(
        global: ResolvedReadingSettings,
        profile: ReadingProfileSettings?,
        mangaReadingModeFlag: Int,
    ): ResolvedReadingSettings {
        return ResolvedReadingSettings(
            readingMode = if (mangaReadingModeFlag != 0) {
                mangaReadingModeFlag
            } else {
                profile?.readingMode ?: global.readingMode
            },
            imageScaleType = profile?.imageScaleType ?: global.imageScaleType,
            zoomStart = profile?.zoomStart ?: global.zoomStart,
            cropBorders = profile?.cropBorders ?: global.cropBorders,
            cropBordersWebtoon = profile?.cropBordersWebtoon ?: global.cropBordersWebtoon,
            webtoonSidePadding = profile?.webtoonSidePadding ?: global.webtoonSidePadding,
            navigationModePager = profile?.navigationModePager ?: global.navigationModePager,
            navigationModeWebtoon = profile?.navigationModeWebtoon ?: global.navigationModeWebtoon,
        )
    }
}

object ReadingProfileSettingsParser {

    const val CURRENT_VERSION = 1

    // ReadingMode flag values 1..5 (LEFT_TO_RIGHT..CONTINUOUS_VERTICAL);
    // 0 is DEFAULT, which means "no per-manga override" and is never stored.
    private val readingModeRange = 1..5

    // ReaderPreferences.ScaleType values 1..6 (FIT_SCREEN..SMART_FIT).
    private val imageScaleTypeRange = 1..6

    // ReaderPreferences.ZoomStartType values 1..4 (AUTOMATIC..CENTER).
    private val zoomStartRange = 1..4

    // ReaderPreferences.WEBTOON_PADDING_MIN..MAX (0..25); the range is
    // repeated here so the domain schema does not depend on the app module.
    private val webtoonSidePaddingRange = 0..25

    // ReaderPreferences.NavigationMode values 0..5 (DEFAULT..DISABLED).
    private val navigationModeRange = 0..5

    fun parse(settingsJson: String): ReadingProfileSettings? {
        // The whole body is inside the try: `.jsonPrimitive` on an object,
        // array, or null value throws IllegalArgumentException just like a
        // malformed document does, so only a try around the entire parse
        // keeps the "never throws" promise above.
        return try {
            val root = Json.parseToJsonElement(settingsJson).jsonObject
            val version = root["v"]?.jsonPrimitive?.intOrNull ?: return null
            if (version != CURRENT_VERSION) return null
            if (root.keys.any { it !in KNOWN_KEYS }) return null
            // A missing key leaves the field unset (null); a present key with
            // the wrong type or an out-of-range value fails the whole parse.
            // Each `?: return null` below is a non-local return from parse:
            // the `let` lambdas are inlined here, not in a helper.
            ReadingProfileSettings(
                version = version,
                readingMode = root["readingMode"]?.let {
                    it.jsonPrimitive.intOrNull?.takeIf { value -> value in readingModeRange }
                        ?: return null
                },
                imageScaleType = root["imageScaleType"]?.let {
                    it.jsonPrimitive.intOrNull?.takeIf { value -> value in imageScaleTypeRange }
                        ?: return null
                },
                zoomStart = root["zoomStart"]?.let {
                    it.jsonPrimitive.intOrNull?.takeIf { value -> value in zoomStartRange }
                        ?: return null
                },
                cropBorders = root["cropBorders"]?.let {
                    it.jsonPrimitive.booleanOrNull ?: return null
                },
                cropBordersWebtoon = root["cropBordersWebtoon"]?.let {
                    it.jsonPrimitive.booleanOrNull ?: return null
                },
                webtoonSidePadding = root["webtoonSidePadding"]?.let {
                    it.jsonPrimitive.intOrNull?.takeIf { value -> value in webtoonSidePaddingRange }
                        ?: return null
                },
                navigationModePager = root["navigationModePager"]?.let {
                    it.jsonPrimitive.intOrNull?.takeIf { value -> value in navigationModeRange }
                        ?: return null
                },
                navigationModeWebtoon = root["navigationModeWebtoon"]?.let {
                    it.jsonPrimitive.intOrNull?.takeIf { value -> value in navigationModeRange }
                        ?: return null
                },
            )
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    private val KNOWN_KEYS = setOf(
        "v",
        "readingMode",
        "imageScaleType",
        "zoomStart",
        "cropBorders",
        "cropBordersWebtoon",
        "webtoonSidePadding",
        "navigationModePager",
        "navigationModeWebtoon",
    )
}
