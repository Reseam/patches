// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubemusic.layout

import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.XmlElement
import app.reseam.patch.after
import app.reseam.patch.appEntry
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.points
import app.reseam.patch.resourceRef
import app.reseam.patch.settings.onShown
import app.reseam.patch.settings.section
import app.reseam.patches.bundle.descendants
import app.reseam.patches.youtubecommon.PLAYER_BUTTON_TINT
import app.reseam.patches.youtubecommon.hookLikeAnimation
import app.reseam.patches.youtubecommon.listColors
import app.reseam.patches.youtubecommon.lithoColorHook
import app.reseam.patches.youtubecommon.registerLithoColorHook
import app.reseam.patches.youtubecommon.registerLithoGradientHook
import app.reseam.patches.youtubecommon.registerLithoTextColorHook
import app.reseam.patches.youtubecommon.separateColors
import app.reseam.patches.youtubecommon.separateTextColors
import app.reseam.patches.youtubecommon.tintPlayerButtons
import app.reseam.patches.youtubemusic.YouTubeMusicPatchStrings
import app.reseam.patches.youtubemusic.core.YOUTUBE_MUSIC
import app.reseam.patches.youtubemusic.core.YouTubeMusicSettingsPages
import app.reseam.patches.youtubemusic.core.youTubeMusicSettings
import app.reseam.youtube.colors.bindings.ThemeColors
import app.reseam.youtubemusic.layout.bindings.MusicTheme
import app.reseam.youtubemusic.settings.ThemeSettings
import app.reseam.youtubemusic.settings.YouTubeMusicStrings

private const val THEME = "dark"
private const val BACKGROUND = "reseam_theme_dark_background"
private const val BARS_AND_MENUS = "ytm_color_grey_12"
private const val APP_THEME = "Theme.YouTubeMusic"
private const val WHITE = "ytm_color_white"
// Player buttons with a tint of their own. They follow the text until they get a color.
private const val BUTTON_TINT = "quantum_white_100"
private const val PLAYER_CONTROL = "reseam_theme_player_control"
private val STYLES = listOf("yt.sys.color.baseline.dark", "Themed.YouTube.Dark.AppCompat")

val theme = patch(YouTubeMusicPatchStrings.theme) {
    description(YouTubeMusicPatchStrings.themeDescription)
    compatibleWith(YOUTUBE_MUSIC)
    dependsOn(lithoColorHook)
    settings(youTubeMusicSettings, section(YouTubeMusicSettingsPages.Interface, YouTubeMusicStrings.sectionTheme, ThemeSettings.materialYou,
        ThemeSettings.background, ThemeSettings.customBackground, ThemeSettings.textColor, ThemeSettings.playerButtonColor))

    val backgroundColor = stringOption(
        "backgroundColor",
        title = YouTubeMusicPatchStrings.themeBackgroundColor,
        description = YouTubeMusicPatchStrings.themeBackgroundColorDescription,
        default = "#FF000000",
        required = true,
    )

    execute {
        val icons = separateColors("icons", listOf(APP_THEME), listOf("colorControlNormal"))
        resources.addColor(PLAYER_CONTROL, "#FFFFFFFF")
        separateTextColors(THEME, STYLES, primary = icons + listOf(WHITE, BUTTON_TINT, PLAYER_CONTROL, PLAYER_BUTTON_TINT),
            secondary = listOf("ytm_text_color_secondary", "ytm_text_color_secondary_translucent", "yt_white1_opacity70"))
        // The backgrounds of the app's themes resolve to the constant yt_black_pure refers to.
        val pureBlack = resources.getRaw("color", "yt_black_pure")?.let { resources.reference(it.toUInt()) }
            ?: error("color/yt_black_pure does not refer to a color")
        resources.addColor(BACKGROUND, options[backgroundColor])
        resources.addColor(pureBlack.removePrefix("@color/"), "@color/$BACKGROUND")
        listColors("${THEME}_background", listOf(BACKGROUND, BARS_AND_MENUS))
        tintPlayerButtons("MusicPlayerButton", ownTints = listOf(BUTTON_TINT, PLAYER_CONTROL))
        tintShuffleAndRepeat()
        tintPlayButton()
        tintCastButtons()
        appEntry { MusicTheme.init(application) }
        registerLithoColorHook(MusicTheme.paintColor)
        registerLithoGradientHook(MusicTheme.gradient)
        registerLithoTextColorHook(MusicTheme.textColor)
        hookLikeAnimation(MusicTheme.colorLikeAnimation)
        onShown(ThemeSettings.materialYou) { returnValue(ThemeColors.hasWallpaperColors()) }
        onShown(ThemeSettings.background) { returnValue(MusicTheme.showsBackgrounds()) }
        onShown(ThemeSettings.customBackground) { returnValue(MusicTheme.showsCustomBackground()) }
        listOf(ThemeSettings.textColor, ThemeSettings.playerButtonColor).forEach { onShown(it) { returnValue(ThemeColors.canReplaceColors()) } }
    }
}

private fun PatchRuntime.tintShuffleAndRepeat() = resources.editXml("layout", "music_playback_control_button_view") {
    root.children.single { it.refers("yt:tint", idOf("color", WHITE)) }["yt:tint"] = "@color/$PLAYER_CONTROL"
}

/** The round play button is a white circle, which the app tints in code. */
private fun PatchRuntime.tintPlayButton() {
    val circle = idOf("drawable", "circle_background").toLong()
    val color = idOf("color", PLAYER_CONTROL).toInt()
    methods("round play button") { literals(circle) }.points("circle") { literal(circle) }.all.forEach { site ->
        site.next { literal(idOf("color", WHITE).toLong()) }.captureAs("color", Type.Int).after { capture("color").assign(int(color)) }
    }
}

private fun PatchRuntime.tintCastButtons() {
    val style = idOf("style", "Widget.MediaRouter.MediaRouteButton")
    fun XmlElement.castButtons() = descendants().filter { it.refers("style", style) }
    resources.names("layout").filter { name -> resources.xml("layout", name).use { it.root.castButtons().any() } }.forEach { layout ->
        resources.editXml("layout", layout) {
            declareNamespace("yt", "http://schemas.android.com/apk/res-auto")
            root.castButtons().forEach { it["yt:mediaRouteButtonTint"] = "@color/$PLAYER_CONTROL" }
        }
    }
}

private fun PatchRuntime.idOf(type: String, name: String): UInt = resources.id(type, name) ?: error("$type/$name is missing")

private fun XmlElement.refers(attribute: String, id: UInt): Boolean = this[attribute]?.let(::resourceRef) == id
