// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.twitch.appearance

import app.reseam.patch.PatchRuntime
import app.reseam.patch.after
import app.reseam.patch.function
import app.reseam.patch.patch
import app.reseam.patches.bundle.moduleExports
import app.reseam.patches.twitch.TwitchPatchStrings
import app.reseam.patches.twitch.core.TWITCH
import app.reseam.patches.twitch.core.reactNativeModules
import app.reseam.patches.twitch.core.twitchModules
import app.reseam.twitch.bindings.Theme
import app.reseam.twitch.theme.bindings.ThemeModule

private const val DARK_DEFAULT = "#FF0E0E10"
private const val LIGHT_DEFAULT = "#FFF7F7F8"
internal const val DARK_BACKGROUND = "reseam_twitch_theme_dark_background"
internal const val LIGHT_BACKGROUND = "reseam_twitch_theme_light_background"
internal const val GREY = "hinted_grey_"

// System dynamic colors exist from Android 12.
private const val DYNAMIC_COLORS = "v31"

// Material You's surface and container colors exist from Android 14.
private const val SURFACE_COLORS = "v34"

val theme = patch(TwitchPatchStrings.theme) {
    description(TwitchPatchStrings.themeDescription)
    compatibleWith(TWITCH)
    dependsOn(twitchModules)

    val darkThemeBackgroundColor = stringOption(
        "darkThemeBackgroundColor",
        title = TwitchPatchStrings.themeDarkThemeBackgroundColor,
        description = TwitchPatchStrings.themeDarkThemeBackgroundColorDescription,
        default = DARK_DEFAULT,
    )
    val lightThemeBackgroundColor = stringOption(
        "lightThemeBackgroundColor",
        title = TwitchPatchStrings.themeLightThemeBackgroundColor,
        description = TwitchPatchStrings.themeLightThemeBackgroundColorDescription,
        default = LIGHT_DEFAULT,
    )
    val materialYou = boolOption(
        "materialYou",
        title = TwitchPatchStrings.themeMaterialYou,
        description = TwitchPatchStrings.themeMaterialYouDescription,
        default = false,
    )

    execute {
        resources.addColor(DARK_BACKGROUND, options[darkThemeBackgroundColor])
        resources.addColor(LIGHT_BACKGROUND, options[lightThemeBackgroundColor])
        val (purples, greys) = if (options[materialYou]) {
            resources.addColor(DARK_BACKGROUND, "@android:color/system_neutral1_900", DYNAMIC_COLORS)
            resources.addColor(LIGHT_BACKGROUND, "@android:color/system_neutral1_50", DYNAMIC_COLORS)
            // On Android 14 the cards get Material You's container colors, so the background takes the surface color
            // those containers are built around.
            resources.addColor(DARK_BACKGROUND, "@android:color/system_surface_dark", SURFACE_COLORS)
            resources.addColor(LIGHT_BACKGROUND, "@android:color/system_surface_light", SURFACE_COLORS)
            // React Native screens write Twitch's purples and greys as hex, so the theme extension finds each step by
            // the value the APK ships.
            val purpleSteps = purpleTones.map { (purple, tone) -> recolorStep(purple, "@android:color/system_accent1_$tone", DYNAMIC_COLORS) }
            // Twitch paints the areas behind the system bars and some lists with the ends of its grey scale, which
            // are also the backgrounds it ships. Text uses them too, so a custom background color leaves them alone.
            val greySteps = listOf(
                recolorStep("${GREY}1", "@color/$DARK_BACKGROUND", DYNAMIC_COLORS),
                recolorStep("${GREY}15", "@color/$LIGHT_BACKGROUND", DYNAMIC_COLORS),
            ) + surfaceGreys.map { (step, color) -> recolorStep("$GREY$step", "@android:color/$color", SURFACE_COLORS) }
            purpleSteps.joinToString(",") to greySteps.joinToString(",")
        } else {
            "" to ""
        }
        require(resources.exists("color", "background_body")) { "color/background_body is missing" }
        resources.addColor("background_body", "@color/$LIGHT_BACKGROUND")
        resources.addColor("background_body", "@color/$DARK_BACKGROUND", "night")

        // React Native screens read the same colors back at startup, through a Reseam module.
        reactNativeModules.after { returnValue(ThemeModule.withThemeModule(result, param(0))) }
        themeTokens.after {
            Theme.applyTheme(moduleExports, string(purples), string(greys), string(DARK_BACKGROUND), string(LIGHT_BACKGROUND))
        }

        val webViewClients = themeWebPages()

        // Only Material You changes the purple and grey steps. React Native components and web stylesheets also write
        // the purple steps themselves, and Compose screens such as Settings write the grey steps.
        if (options[materialYou]) {
            normalizeColor.after { returnValue(Theme.recolorNormalized(result, string(purples))) }
            recolorComposeGreys()
        }
        val stylesheetPurples = if (options[materialYou]) pointStylesheetPurplesAtVariables() else 0
        log.info("Themed the web pages of $webViewClients web view clients, and $stylesheetPurples purple colors in their stylesheets")
    }
}

// Native semantic colors point at these steps of Twitch's purple scale. Each step gets the
// system accent tone closest to its lightness.
private val purpleTones = mapOf(
    "twitch_purple" to 500,
    "twitch_purple_2" to 1000,
    "twitch_purple_3" to 1000,
    "twitch_purple_4" to 900,
    "twitch_purple_5" to 800,
    "twitch_purple_6" to 800,
    "twitch_purple_7" to 700,
    "twitch_purple_8" to 600,
    "twitch_purple_9" to 500,
    "twitch_purple_10" to 400,
    "twitch_purple_11" to 300,
    "twitch_purple_12" to 200,
    "twitch_purple_13" to 100,
    "twitch_purple_14" to 100,
    "twitch_purple_15" to 50,
)

// Cards and borders use the grey steps between the background and the text. Each one gets the Material You color
// that is about as far from the surface color as the step is from Twitch's background. Step 6 waits for Android 14
// with the others, so it stays lighter than step 5.
private val surfaceGreys = mapOf(
    2 to "system_surface_container_dark",
    3 to "system_surface_container_high_dark",
    4 to "system_surface_container_highest_dark",
    5 to "system_surface_bright_dark",
    6 to "system_neutral1_700",
    12 to "system_surface_container_highest_light",
    13 to "system_surface_container_high_light",
    14 to "system_surface_container_light",
)

// @twitch-rn/tokens builds the dark, light and overlay themes of the React Native screens once,
// when the app first loads it.
private val themeTokens = function {
    name("")
    strings("darkTheme", "lightTheme", "overlayTheme", "twitchPurple")
    paramCount(7)
}

// React Native's normalizeColor turns each color of a style into a number, 0xrrggbbaa.
private val normalizeColor = function {
    name("normalizeColor")
    strings("normalizeColorObject")
    paramCount(1)
}

/** Points the color [name] at [color] under [qualifier], and returns its shipped value and name as `#rrggbb=name`. */
private fun PatchRuntime.recolorStep(name: String, color: String, qualifier: String): String {
    val shipped = requireNotNull(resources.getRaw("color", name)) { "color/$name is missing" }
    require(shipped ushr 24 == 0xFFL) { "color/$name is not an opaque color" }
    resources.addColor(name, color, qualifier)
    return "#%06x=%s".format(shipped and 0xFFFFFFL, name)
}
