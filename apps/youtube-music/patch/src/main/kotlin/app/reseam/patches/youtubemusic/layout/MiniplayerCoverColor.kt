// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubemusic.layout

import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.youtubemusic.YouTubeMusicPatchStrings
import app.reseam.patches.youtubemusic.core.YOUTUBE_MUSIC
import app.reseam.patches.youtubemusic.core.YouTubeMusicSettingsPages
import app.reseam.patches.youtubemusic.core.youTubeMusicSettings
import app.reseam.youtubemusic.settings.YouTubeMusicSettings
import app.reseam.youtubemusic.settings.YouTubeMusicStrings

private const val FIRST_SECTION = "Palette{section1Color="

val miniplayerCoverColor = patch(YouTubeMusicPatchStrings.miniplayerCoverColor) {
    description(YouTubeMusicPatchStrings.miniplayerCoverColorDescription)
    compatibleWith(YOUTUBE_MUSIC)
    settings(youTubeMusicSettings, section(YouTubeMusicSettingsPages.Player, YouTubeMusicStrings.sectionMiniplayer, YouTubeMusicSettings.miniplayerCoverColor))

    execute {
        gate(YouTubeMusicSettings.miniplayerCoverColor) {
            miniplayerPaint.before {
                val scheme = thisObject.field(shownScheme)
                whenNotNull(scheme) {
                    whenNotEqual(scheme, staticField(defaultScheme)) {
                        val color = scheme.field(darkPalette).field(topColor)
                        capture("top").assign(color)
                        capture("bottom").assign(color)
                    }
                }
            }
        }
    }
}

private val colorScheme = klass("color scheme") { strings("ColorScheme{vibrant=") }

private val palette = klass("palette") { strings(FIRST_SECTION) }

private val topColor = palette.method("toString") { params() }.point("top color") { string(FIRST_SECTION) }.next { field { type(Type.Int) } }.field("top color")

private val showScheme = method("show color scheme") {
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params(colorScheme.descriptor, Type.Long)
    returns(Type.Void)
}

private val shownScheme = showScheme.point("shown color scheme") { field { type(colorScheme.descriptor) } }.field("shown color scheme")

private val paintPlayer = showScheme.point("paint player") { invokeDirect { params(colorScheme.descriptor, Type.Long) } }.callee("paint player")

private val defaultScheme = paintPlayer.point("default color scheme") { opcode(Opcode.SGET_OBJECT) }.field("default color scheme")

private val darkPalette = paintPlayer.point("dark palette") { field { type(palette.descriptor) } }.field("dark palette")

// The miniplayer has no background. It shows the player page behind it, which the app paints grey for it.
private val miniplayerPaint = showScheme.point("paint miniplayer") { invokeDirect { params(); returns(Type.Void) } }.callee("paint miniplayer")
    .point("miniplayer color") { invokeDirect { params(Type.Int, Type.Int, Type.Long) } }
    .captureArgumentAs("top", 1)
    .captureArgumentAs("bottom", 2)
