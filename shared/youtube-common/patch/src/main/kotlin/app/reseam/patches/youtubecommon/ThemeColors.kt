// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubecommon

import app.reseam.patch.PatchRuntime

private const val COLOR = "@color/"

/** The tint of player buttons. It is no tint until the app gives it a color, so icons keep their own. */
const val PLAYER_BUTTON_TINT = "reseam_theme_player_button"

private val PRIMARY_TEXT = listOf("yt_sys_color_baseline_text_primary", "ytTextPrimary", "ytIconActiveOther")
private val SECONDARY_TEXT = listOf("yt_sys_color_baseline_text_secondary", "ytTextSecondary")

/** Gives text and icons of [styles] colors of their own, which start as YouTube's and which the app can change. */
fun PatchRuntime.separateTextColors(theme: String, styles: List<String>, primary: List<String> = emptyList(), secondary: List<String> = emptyList()) {
    listColors("${theme}_text", separateColors("${theme}_text", styles, PRIMARY_TEXT) + primary)
    listColors("${theme}_secondary_text", separateColors("${theme}_secondary_text", styles, SECONDARY_TEXT) + secondary)
}

/** Lets the app color the icons of buttons with [style]. [ownTints] are the colors of buttons that have a tint already. */
fun PatchRuntime.tintPlayerButtons(style: String, ownTints: List<String>) {
    resources.addColor(PLAYER_BUTTON_TINT, "@null")
    resources.style(style) { this["android:tint"] = COLOR + PLAYER_BUTTON_TINT }
    listColors("player_buttons", ownTints + PLAYER_BUTTON_TINT)
}

fun PatchRuntime.listColors(list: String, colors: List<String>) = resources.setStringArray("reseam_theme_$list", colors)

/** Points [attributes] of [styles] at colors of their own, which start with YouTube's values, and returns their names. */
fun PatchRuntime.separateColors(prefix: String, styles: List<String>, attributes: List<String>): List<String> =
    styles.filter { resources.exists("style", it) }.flatMap { style ->
        val stock = resources.styleItems(style).orEmpty().filter { (attribute, value) -> attribute in attributes && value.startsWith(COLOR) }
        val own = stock.mapValues { (_, value) -> "reseam_theme_${prefix}_${value.removePrefix(COLOR)}" }
        own.forEach { (attribute, name) -> resources.addColor(name, colorOf(stock.getValue(attribute).removePrefix(COLOR))) }
        resources.style(style) { own.forEach { (attribute, name) -> this[attribute] = COLOR + name } }
        own.values
    }.distinct()

private fun PatchRuntime.colorOf(name: String): String {
    val value = checkNotNull(resources.getRaw("color", name)) { "color/$name has no value" }.toUInt()
    return resources.reference(value) ?: "#%08X".format(value.toInt())
}
