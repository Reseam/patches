// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubemusic.layout

import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.youtubecommon.miniplayerRenderer
import app.reseam.patches.youtubecommon.miniplayerRendererExtension
import app.reseam.patches.youtubemusic.YouTubeMusicPatchStrings
import app.reseam.patches.youtubemusic.core.YOUTUBE_MUSIC
import app.reseam.patches.youtubemusic.core.YouTubeMusicSettingsPages
import app.reseam.patches.youtubemusic.core.youTubeMusicSettings
import app.reseam.youtubemusic.settings.YouTubeMusicSettings
import app.reseam.youtubemusic.settings.YouTubeMusicStrings

private const val OPTIONAL = "j$.util.Optional"

val kidsMiniplayer = patch(YouTubeMusicPatchStrings.kidsMiniplayer) {
    description(YouTubeMusicPatchStrings.kidsMiniplayerDescription)
    compatibleWith(YOUTUBE_MUSIC)
    settings(youTubeMusicSettings, section(YouTubeMusicSettingsPages.Player, YouTubeMusicStrings.sectionMiniplayer, YouTubeMusicSettings.kidsMiniplayer))

    execute {
        gate(YouTubeMusicSettings.kidsMiniplayer) {
            miniplayerPolicy.after { capture("policy").assign(callStatic(OPTIONAL, "empty", "()Lj$/util/Optional;")) }
        }
    }
}

private val miniplayerPolicy = method("miniplayer policy") {
    accesses { owner(miniplayerRendererExtension.owner) }
    params(Type.Object)
    returns(Type.Void)
}.point("kept miniplayer policy") { checkCast(miniplayerRenderer.type) }
    .next { invokeStatic { owner(OPTIONAL); name("of") } }
    .next { resultOf(OPTIONAL) }
    .captureAs("policy", OPTIONAL)
