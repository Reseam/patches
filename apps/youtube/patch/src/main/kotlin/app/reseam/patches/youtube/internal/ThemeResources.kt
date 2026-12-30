// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-FileCopyrightText: 2026 ReVanced contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package app.reseam.patches.youtube.internal

import app.reseam.patch.PatchRuntime
import app.reseam.patch.settings.ChoiceSetting
import app.reseam.patches.youtubecommon.PLAYER_BUTTON_TINT
import app.reseam.patches.youtubecommon.listColors
import app.reseam.patches.youtubecommon.separateColors
import app.reseam.patches.youtubecommon.separateTextColors
import app.reseam.patches.youtubecommon.tintPlayerButtons
import app.reseam.youtube.settings.ThemeSettings
import app.reseam.youtubecommon.settings.CUSTOM_BACKGROUND

internal class ThemeBackground(
    val theme: String,
    val color: String,
    val systemColor: String,
    val paletteStyles: List<String>,
    val legacyColors: List<String>,
    baseStyles: List<String>,
) {
    val styles = paletteStyles + baseStyles
}

// Releases without the palette use the legacy colors, whose values the extension also replaces.
internal val DARK = ThemeBackground(
    theme = "dark",
    color = "reseam_theme_dark_background",
    systemColor = "system_neutral1_900",
    paletteStyles = listOf("yt.sys.color.baseline.dark", "yt.sys.color.baseline.dark.cooler", "yt.sys.color.baseline.dark.colors.mainstage"),
    legacyColors = listOf("yt_black0", "yt_black1", "yt_black2", "yt_black3", "yt_black1_opacity98"),
    baseStyles = listOf("Themed.YouTube.Dark.AppCompat", "Base.Theme.YouTube.Dark"),
)

internal val LIGHT = ThemeBackground(
    theme = "light",
    color = "reseam_theme_light_background",
    systemColor = "system_neutral1_50",
    paletteStyles = listOf("yt.sys.color.baseline", "yt.sys.color.baseline.cooler", "yt.sys.color.baseline.colors.mainstage"),
    legacyColors = listOf("yt_white1", "yt_white2", "yt_white1_opacity98"),
    baseStyles = listOf("Themed.YouTube.Light.AppCompat", "Themed.YouTube.Light.AppCompat.Light", "Base.Theme.YouTube.Light"),
)

// The palette styles feed the theme's surface attributes.
internal val PALETTE_BACKGROUNDS = listOf(
    "yt_sys_color_baseline_base_background",
    "yt_sys_color_baseline_raised_background",
    "yt_sys_color_baseline_menu_background",
)

// Some releases with the palette still give these their own colors, such as the bottom bar's.
private val BRAND_BACKGROUNDS = listOf("ytBrandBackgroundSolid", "ytBrandBackgroundPrimary", "ytBrandBackgroundSecondary")

private val BUTTON_TINTS = listOf("ytOverlayButtonPrimary", "yt_sys_color_baseline_overlay_button_primary")

private val LAUNCHER_THEMES = listOf("Theme.YouTube.Launcher", "Theme.YouTube.Launcher.Cairo")
private const val LAUNCH_BACKGROUND = "android:windowSplashScreenBackground"
private const val COLOR = "@color/"

internal fun PatchRuntime.separateTextColors() = listOf(DARK, LIGHT).forEach { separateTextColors(it.theme, it.styles) }

internal fun PatchRuntime.listBackgrounds() = listOf(DARK, LIGHT).forEach {
    listColors("${it.theme}_background", separateColors("${it.theme}_background", it.styles, BRAND_BACKGROUNDS) + it.color)
}

/** Lets the app color the player's buttons. Fullscreen and the skip buttons take their tint from the theme, cast and captions have a layout of their own. */
internal fun PatchRuntime.addPlayerButtonColor() {
    addButtonColor()
    val themeTints = listOf(DARK, LIGHT).flatMap { separateColors("player_buttons_${it.theme}", it.styles, BUTTON_TINTS) }
    tintPlayerButtons("PlayerButton", ownTints = themeTints + BUTTON_COLOR)
    mapOf("player_cast_mdx_entry_point_button" to BUTTON_COLOR, "youtube_controls_overlay_subtitle_button" to PLAYER_BUTTON_TINT).forEach { (layout, tint) ->
        resources.editXml("layout", layout) { root["android:tint"] = COLOR + tint }
    }
}

/** A launch screen for every pair of backgrounds, for the app to choose from. The pair of defaults is the app's own. */
internal fun PatchRuntime.addLaunchScreens() {
    fun ChoiceSetting.backgrounds() = choices.map { it.value }.filter { it != CUSTOM_BACKGROUND }
    fun ThemeBackground.launchColor(choice: String) = if (choice.isEmpty()) COLOR + color else "#$choice"
    val launcher = "@style/" + LAUNCHER_THEMES.first { resources.exists("style", it) }
    ThemeSettings.darkBackground.backgrounds().forEach { dark ->
        ThemeSettings.lightBackground.backgrounds().filter { dark.isNotEmpty() || it.isNotEmpty() }.forEach { light ->
            addLaunchScreen("${dark}_$light", launcher, DARK.launchColor(dark), LIGHT.launchColor(light))
        }
    }
    addLaunchScreen("material_you", launcher, "@android:color/${DARK.systemColor}", "@android:color/${LIGHT.systemColor}")
}

private fun PatchRuntime.addLaunchScreen(name: String, launcher: String, dark: String, light: String) {
    resources.style("reseam_launch_$name", launcher) { this[LAUNCH_BACKGROUND] = light }
    resources.styleIn("reseam_launch_$name", "night", launcher) { this[LAUNCH_BACKGROUND] = dark }
}
