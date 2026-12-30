// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.layout

import app.reseam.patch.PatchRuntime
import app.reseam.patch.PointTarget
import app.reseam.patch.Type
import app.reseam.patch.dex.Opcode
import app.reseam.patch.invoke
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.resourceRef
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.youtube.YouTubePatchStrings
import app.reseam.patches.youtube.core.YOUTUBE_PACKAGE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.patches.youtube.hide.IMAGE_VIEW
import app.reseam.patches.youtube.internal.BUTTON_COLOR
import app.reseam.patches.youtube.internal.addButtonColor
import app.reseam.patches.youtube.internal.id
import app.reseam.youtube.settings.PlayerSettings
import app.reseam.youtube.settings.YouTubeStrings

private const val PARENT_ID = 0

val miniplayerSeekButtons = patch(YouTubePatchStrings.miniplayerSeekButtons) {
    description(YouTubePatchStrings.miniplayerSeekButtonsDescription)
    compatibleWith(YOUTUBE_PACKAGE("21.40.166", "21.51.370"))
    settings(youTubeSettings, section(YouTubeSettingsPages.Player, YouTubeStrings.sectionMiniplayer, PlayerSettings.miniplayerSeekButtons))

    execute {
        addButtonColor()
        listOf("modern_miniplayer_rewind_button", "modern_miniplayer_forward_button").forEach { styleSeekButton(it) }
        gate(PlayerSettings.miniplayerSeekButtons) {
            // YouTube sets both buttons up, then keeps them hidden.
            klass(miniplayerSeekButton.owner).methods("miniplayer seek button visibility") { calls { params(Type.View, Type.Boolean) } }
                .points("miniplayer seek button shown") { invokeStatic { params(Type.View, Type.Boolean); returns(Type.Void) } }
                .all.forEach { it.captureArgumentAs("shown", 1, Type.Boolean).before { capture("shown").assign(bool(true)) } }
            // The layout has the play button in the middle, between the other two. YouTube then drops the constraints that keep it there.
            playButtonConstraints().forEach { it.captureAs("constraint", Type.Int).before { capture("constraint").assign(int(PARENT_ID)) } }
        }
    }
}

internal val miniplayerSeekButton = method("miniplayer seek button") {
    params(IMAGE_VIEW, Type.Boolean)
    returns(Type.Void)
    calls { owner(IMAGE_VIEW); name("setImageDrawable") }
}

private fun PatchRuntime.playButtonConstraints(): List<PointTarget> {
    val id = resources.id("modern_miniplayer_overlay_action_button")
    val bottom = method("miniplayer play button") { params(); literals(id) }
        .point("play button bottom constraint") { opcode(Opcode.IPUT) }
    return listOf(bottom, bottom.next { opcode(Opcode.IPUT) })
}

private fun PatchRuntime.styleSeekButton(name: String) {
    val id = resources.id(name)
    resources.editXml("layout", "modern_miniplayer_controls_overlay") {
        root.children.single { resourceRef(it["android:id"].orEmpty())?.toLong() == id }.apply {
            listOf("width", "height").forEach { set("android:layout_$it", "40dp") }
            set("android:padding", "8dp")
            set("android:background", "@drawable/player_button_circle_background")
            // YouTube shows black icons here.
            set("android:tint", "@color/$BUTTON_COLOR")
        }
    }
}
