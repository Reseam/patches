// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubemusic.layout

import app.reseam.patch.patch
import app.reseam.patches.youtubecommon.lithoColorHook
import app.reseam.patches.youtubecommon.registerLithoColorHook
import app.reseam.patches.youtubemusic.YouTubeMusicPatchStrings
import app.reseam.patches.youtubemusic.core.YOUTUBE_MUSIC
import app.reseam.youtubemusic.layout.bindings.MusicTheme

val theme = patch(YouTubeMusicPatchStrings.theme) {
    description(YouTubeMusicPatchStrings.themeDescription)
    compatibleWith(YOUTUBE_MUSIC)
    dependsOn(lithoColorHook)
    val backgroundColor = stringOption(
        "backgroundColor",
        title = YouTubeMusicPatchStrings.themeBackgroundColor,
        description = YouTubeMusicPatchStrings.themeBackgroundColorDescription,
        default = "#FF000000",
        required = true,
    )

    execute {
        val color = options[backgroundColor]
        val argb = java.lang.Long.parseLong(color.removePrefix("#"), 16).toInt()
        // The backgrounds of the app's themes resolve to the constant yt_black_pure refers to.
        val pureBlack = resources.getRaw("color", "yt_black_pure")?.let { resources.reference(it.toUInt()) }
            ?: error("color/yt_black_pure does not refer to a color")
        resources.addColor(pureBlack.removePrefix("@color/"), color)
        MusicTheme.background.implement { returnValue(int(argb)) }
        registerLithoColorHook(MusicTheme.paintColor)
    }
}
