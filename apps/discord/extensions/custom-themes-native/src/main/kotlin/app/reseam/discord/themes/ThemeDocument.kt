// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.themes

import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject

private const val THEME_FORMAT = "reseam.discord-theme"
private const val THEME_VERSION = 1
private const val THEME_FILE_SUFFIX = ".reseam-theme.json"
private const val MAX_BACKGROUND_COLORS = 5
private val HEX_COLOR = Regex("#([0-9A-Fa-f]{6})([0-9A-Fa-f]{2})?")
private val COLOR_NAME = Regex("[A-Z][A-Z0-9_]*")

/** Discord's own theme a theme changes, with the colors Discord draws the theme preview's parts in. */
enum class ThemeBase(val key: String, val surface: Int, val card: Int, val text: Int, val muted: Int, val link: Int) {
    DARKER("darker", 0x202024, 0x242429, 0xFBFBFB, 0xABACB2, 0x4D96EE),
    MIDNIGHT("midnight", 0x000000, 0x0A0A0C, 0xDCDCDF, 0x81828A, 0x2781E7),
    LIGHT("light", 0xFBFBFB, 0xFFFFFF, 0x28282D, 0x6C6D76, 0x006DD4),
}

/** A theme file. A change keeps every field it doesn't name, also those only the RN client reads. */
class ThemeDocument private constructor(internal val json: JSONObject) {
    init {
        require(json.opt("format") == THEME_FORMAT) { "it names another format" }
        require(json.opt("version") == THEME_VERSION) { "version ${json.opt("version")} is not supported" }
        require((json.opt("name") as? String)?.isNotBlank() == true) { "it has no name" }
        require(json.opt("author") is String?) { "the author is not text" }
        require(ThemeBase.entries.any { it.key == json.opt("base") }) { "${json.opt("base")} is not a base theme" }
        if (!json.isNull("background")) requireBackground(json.getJSONObject("background"))
    }

    val name: String get() = json.getString("name").trim()

    val author: String? get() = json.opt("author") as String?

    val base: ThemeBase get() = ThemeBase.entries.first { it.key == json.getString("base") }

    val palettes: Map<PaletteFamily, Palette> = json.objectAt("palettes").entries().associate { (key, stops) ->
        val family = requireNotNull(PaletteFamily.entries.find { it.key == key }) { "$key is not a palette" }
        family to palette(key, stops)
    }

    val raw: Map<String, Int> = colors("raw")

    private val semantic: Map<String, Int> = colors("semantic")

    val hasMoreOnReactNative: Boolean get() = semantic.isNotEmpty() || !json.isNull("background")

    val fileName: String
        get() = name.replace(Regex("[\\\\/:*?\"<>|.]+"), "").trim().replace(Regex("\\s+"), "-").ifEmpty { "theme" } + THEME_FILE_SUFFIX

    /** The color this theme gives [color]: its own for the raw color, else its family's palette at the same tone. */
    fun recolored(color: RawColor): Int? =
        color.names.firstNotNullOfOrNull(raw::get) ?: palettes[color.family]?.at(color.tone)

    fun renamed(name: String) = changed { put("name", name) }

    fun duplicate(name: String) = changed { put("name", name).remove("author") }

    fun basedOn(base: ThemeBase) = changed { put("base", base.key) }

    /** Null leaves the family in Discord's colors. */
    fun withPalette(family: PaletteFamily, palette: Palette?) = changed {
        editObject("palettes") {
            put(family.key, palette?.stops?.fold(JSONObject()) { stops, stop -> stops.put(stop.tone.toInt().toString(), formatColor(stop.color)) })
        }
    }

    /** Null leaves the color to its palette. A color that had an opacity keeps it. */
    fun withRaw(color: RawColor, value: Int?) = changed {
        editObject("raw") {
            color.names.forEach { name -> put(name, value?.let { formatColor(it) + optString(name).drop(OPAQUE_LENGTH) }) }
        }
    }

    private fun changed(change: JSONObject.() -> Unit) = ThemeDocument(JSONObject(json.toString()).apply(change))

    private fun colors(field: String) = json.objectAt(field).entries().associate { (name, color) ->
        require(COLOR_NAME.matches(name)) { "$name is not a Discord color name" }
        name to parseColor(color)
    }

    companion object {
        /** Fails when [json] is not a theme both clients can read. */
        fun parse(json: String) = of(JSONObject(json))

        internal fun of(json: JSONObject) = ThemeDocument(json)

        fun new(name: String, base: ThemeBase) = ThemeDocument(
            JSONObject().put("format", THEME_FORMAT).put("version", THEME_VERSION).put("name", name).put("base", base.key)
                .put("palettes", JSONObject()).put("raw", JSONObject()).put("semantic", JSONObject()),
        )
    }
}

private const val OPAQUE_LENGTH = 7

internal fun opaque(rgb: Int): Int = rgb or RGB.inv()

internal fun formatColor(color: Int): String = String.format(Locale.ROOT, "#%06X", color and RGB)

internal fun parseColor(value: Any?): Int {
    val match = requireNotNull((value as? String)?.let(HEX_COLOR::matchEntire)) { "$value is not a #RRGGBB or #RRGGBBAA color" }
    return opaque(match.groupValues[1].toInt(16))
}

private fun palette(key: String, stops: Any): Palette {
    require(stops is JSONObject && stops.length() > 0) { "the $key palette has no colors" }
    return Palette(stops.entries().map { (tone, color) ->
        val number = requireNotNull(tone.toDoubleOrNull()?.takeIf { it in 0.0..100.0 }) { "$tone is not a tone from 0 to 100" }
        Palette.Stop(number, parseColor(color))
    }.sortedBy { it.tone })
}

private fun requireBackground(background: JSONObject) {
    val colors = background.opt("colors")
    require(colors is JSONArray && colors.length() in 1..MAX_BACKGROUND_COLORS) { "a background has 1 to $MAX_BACKGROUND_COLORS colors" }
    repeat(colors.length()) { parseColor(colors.get(it)) }
    listOf("angle" to 360.0, "mix" to 100.0).filterNot { (field, _) -> background.isNull(field) }.forEach { (field, most) ->
        require((background.get(field) as? Number)?.toDouble()?.let { it in 0.0..most } == true) { "the background's $field is not a number from 0 to $most" }
    }
}

private fun JSONObject.objectAt(field: String) = if (has(field)) getJSONObject(field) else JSONObject()

private fun JSONObject.entries(): List<Pair<String, Any>> = keys().asSequence().map { it to get(it) }.toList()

private fun JSONObject.editObject(field: String, edit: JSONObject.() -> Unit) {
    put(field, objectAt(field).apply(edit))
}
