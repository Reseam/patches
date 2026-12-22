// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: GPL-3.0-or-later

package app.reseam.patches.youtube.layout

import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.literal
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.settings.section
import app.reseam.patches.youtube.YouTubePatchStrings
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.patches.youtube.internal.miniplayerRectHook
import app.reseam.patches.youtube.internal.miniplayerSizing
import app.reseam.patches.youtube.internal.watchPageChange
import app.reseam.patches.youtube.internal.watchPageHook
import app.reseam.youtube.miniplayer.bindings.Miniplayer
import app.reseam.youtube.settings.PlayerSettings
import app.reseam.youtube.settings.YouTubeStrings

val miniplayer = patch(YouTubePatchStrings.miniplayer) {
    description(YouTubePatchStrings.miniplayerDescription)
    compatibleWith(YOUTUBE)
    dependsOn(miniplayerRectHook, watchPageHook)
    settings(youTubeSettings, section(YouTubeSettingsPages.Player, YouTubeStrings.sectionMiniplayer,
        PlayerSettings.disableMiniplayer,
        PlayerSettings.hideMiniplayerOverlayButtons,
        PlayerSettings.hideMiniplayerSubtext,
        PlayerSettings.miniplayerWidthDip,
    ))

    execute {
        val viewClass = klass(method("miniplayerView") {
            strings("player_overlay_modern_mini_player_controls")
            returns(Type.String)
        }.owner)
        listOf(
            "modern_miniplayer_close" to Miniplayer.hideOverlayButton,
            "modern_miniplayer_expand" to Miniplayer.hideOverlayButton,
            "modern_miniplayer_overlay_action_button" to Miniplayer.hideOverlayButton,
            "modern_miniplayer_subtitle_text" to Miniplayer.hideSubtext,
        ).forEach { (name, hook) ->
            val id = resources.id("id", name)?.toLong() ?: error("id/$name is missing")
            val views = viewClass.methods(name) { literals(id) }.points(name) {
                invokeVirtual { name("findViewById"); params(Type.Int); returns(Type.View) }
                argument(1) { literal(id) }
            }.all
            check(views.isNotEmpty()) { "No miniplayer lookup for $name" }
            views.forEach { view ->
                view.next { resultOf(Type.View) }.captureAs("view", Type.View).after {
                    call(hook, capture("view"))
                }
            }
        }

        val sizing = miniplayerSizing()
        // The first 192dp conversion initializes the current width. The later conversion
        // initializes the resize minimum; leave that native constraint intact. Some releases
        // inline the conversion as 192f times the density, so the width is taken where it is stored.
        sizing.point("initialMiniplayerWidth") { where { literal in INITIAL_WIDTH_DIP } }
            .next { opcode(Opcode.IPUT); field { owner(sizing.owner); type(Type.Int) } }
            .captureAs("width", Type.Int).before {
                capture("width").assign(Miniplayer.width(capture("width")))
            }

        // The app has a case of its own that closes a minimized video, while the cast panel is open.
        val pageChange = watchPageChange()
        val close = pageChange.point("close on minimize") {
            invokeVirtual { owner(pageChange.owner); params(Type.Boolean); returns(Type.Void) }
        }.callee()
        pageChange.after { Miniplayer.watchPageChanged(thisObject) }
        Miniplayer.closeWatchPage.implement {
            param(0).cast(pageChange.owner).call(close, bool(true))
            returnVoid()
        }
    }
}

private val INITIAL_WIDTH_DIP = listOf(192L, 192f.toRawBits().toLong())
