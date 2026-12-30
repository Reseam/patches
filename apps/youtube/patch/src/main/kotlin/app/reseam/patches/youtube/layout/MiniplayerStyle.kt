// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.layout

import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.dex.Opcode
import app.reseam.patch.invoke
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.section
import app.reseam.patches.youtube.YouTubePatchStrings
import app.reseam.patches.youtube.core.YOUTUBE_PACKAGE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.youtube.miniplayer.bindings.MiniplayerStyle
import app.reseam.youtube.settings.PlayerSettings
import app.reseam.youtube.settings.YouTubeStrings

val miniplayerStyle = patch(YouTubePatchStrings.miniplayerStyle) {
    description(YouTubePatchStrings.miniplayerStyleDescription)
    compatibleWith(YOUTUBE_PACKAGE("20.26.46", "21.23.492"))
    settings(youTubeSettings, section(YouTubeSettingsPages.Player, YouTubeStrings.sectionMiniplayer, PlayerSettings.miniplayerStyle))

    execute {
        val styleRead = miniplayerSeekButton.point("miniplayer style") { opcode(Opcode.IGET); field { type(Type.Int) } }
        val style = styleRead.field()
        val floats = styleRead.previous { invokeVirtual { params(); returns(Type.Boolean) } }.callee()
            .point("miniplayer floats") { opcode(Opcode.IGET_BOOLEAN) }.field()
        method("miniplayer config") { inClass(klass(style.owner)); name("<init>") }.after {
            thisObject.set(style, MiniplayerStyle.style(thisObject.field(style)))
            thisObject.set(floats, MiniplayerStyle.floats(thisObject.field(floats)))
        }
    }
}
