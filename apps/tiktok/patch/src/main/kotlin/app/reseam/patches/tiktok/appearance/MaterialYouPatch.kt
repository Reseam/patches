// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.appearance

import app.reseam.patch.MethodTarget
import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.appEntry
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.literal
import app.reseam.patch.dex.stringValue
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patches.tiktok.TikTokPatchStrings
import app.reseam.patches.tiktok.core.TIKTOK
import app.reseam.patches.tiktok.core.resourceId
import app.reseam.tiktok.appearance.bindings.ComposeColors

private const val PAGE = "UIPageFlat1"
private const val LEGACY_PAGE = "TUXColorBGPrimary"
private const val ACCENT_TINT = "UIShapePrimary4"
private const val ATTRIBUTE = "?attr/"

private val RECOLORED_TOKENS =
    listOf(
        "UIPage",
        "UISheet",
        "UIBackground",
        "UIShapePrimary",
        "UIShapeText2OnPrimary",
        "UITextPrimary",
    )

val materialYou =
    patch(TikTokPatchStrings.materialYou) {
        description(TikTokPatchStrings.materialYouDescription)
        compatibleWith(TIKTOK)

        execute {
            val styles =
                resources.names("style").associateWith { resources.styleItems(it).orEmpty() }
            recolorLegacyThemes(styles)
            recolorTokens(styles)
        }
    }

// Older screens use colors from before the tokens, which the light and dark themes set directly. A
// color that is the same in both, such as white text over a video, stays.
private fun PatchRuntime.recolorLegacyThemes(styles: Map<String, Map<String, String>>) {
    val page = attributesByName(legacyAttributes).getValue(LEGACY_PAGE)
    val themes = styles.filterValues { it[page]?.startsWith("#") == true }
    val recolored =
        themes.values.flatMap { it.keys }.distinct().filter { attribute ->
            val colors = themes.values.mapNotNull { it[attribute] }.distinct()
            colors.size > 1 && colors.all(::hasWallpaperColor)
        }
    for (attribute in recolored) {
        for ((theme, items) in themes) {
            val shipped = items[attribute] ?: continue
            val color = addWallpaperColor(shipped)
            resources.style(theme) { this[attribute] = "@color/$color" }
        }
    }
}

// One style, the light theme, holds the light and the dark value of every token in attributes of
// their own. It and the dark themes point each token at one of the two.
private fun PatchRuntime.recolorTokens(styles: Map<String, Map<String, String>>) {
    val tokens =
        attributesByName(tokenAttributes).filterKeys { token ->
            RECOLORED_TOKENS.any(token::startsWith)
        }
    val page = tokens.getValue(PAGE)
    val themes = styles.filterValues { it[page]?.startsWith(ATTRIBUTE) == true }
    val (lightStyle, light) =
        themes.entries.single { (_, items) ->
            items.getValue(page).removePrefix(ATTRIBUTE) in items
        }
    val dark = themes.values.first { it[page] != light[page] }

    appEntry { ComposeColors.init(application) }
    for (theme in listOf(light, dark)) {
        val values =
            tokens.mapValues { (_, token) -> theme.getValue(token).removePrefix(ATTRIBUTE) }
        val shipped = values.mapValues { (_, value) -> light.getValue(value) }
        val recolored =
            shipped.filterValues(::hasWallpaperColor).mapValues { (_, color) ->
                addWallpaperColor(color)
            }
        resources.style(lightStyle) {
            for ((token, color) in recolored) this[values.getValue(token)] = "@color/$color"
        }
        composeColors(tint = shipped.getValue(ACCENT_TINT)).after {
            for ((token, color) in recolored) {
                val id = int(resourceId("color", color))
                result.set(composeColor(token), ComposeColors.fromResource(id))
            }
        }
    }
}

/** The theme attribute behind each color name that [lookup] compares its argument with. */
private fun PatchRuntime.attributesByName(lookup: MethodTarget): Map<String, String> {
    val attributes = HashMap<String, String>()
    var name: String? = null
    for (instruction in lookup.method.instructions) {
        instruction.stringValue?.let { name = it }
        val id = instruction.literal ?: continue
        val attribute = resources.reference(id.toUInt()) ?: continue
        name?.let { attributes.putIfAbsent(it, attribute.removePrefix("@attr/")) }
    }
    return attributes
}

private val legacyAttributes =
    method("legacyAttributes") {
        params(Type.String)
        returns(Type.Int)
        strings(LEGACY_PAGE)
    }

private val tokenAttributes =
    method("tokenAttributes") {
        params(Type.String)
        returns("java.lang.Integer")
        strings(PAGE, ACCENT_TINT)
    }

// Compose screens don't read the theme. Their colors are a data class with one color per token.
private val composeColorsToString =
    method("composeColorsToString") {
        name("toString")
        strings(", $PAGE=")
    }

private fun composeColor(token: String) =
    composeColorsToString
        .point("color $token") { string(", $token=") }
        .next { opcode(Opcode.IGET_WIDE) }
        .field("color $token")

// The light and dark colors also have a high contrast version each, which stays as it is and has
// another [tint].
private fun composeColors(tint: String) =
    method("composeColors $tint") {
        flags(AccessFlags.STATIC)
        params()
        returns(composeColorsToString.owner)
        literals(tint.removePrefix("#").toLong(16))
    }
