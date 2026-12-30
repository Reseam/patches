// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.internal

import app.reseam.patch.after
import app.reseam.patch.classTarget
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.typeRef
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.patches.youtubecommon.parseProtobuf
import app.reseam.patches.youtubecommon.protobufBytes
import app.reseam.youtube.navbuttons.bindings.BottomBar

private const val BOTTOM_BAR_MESSAGE = 117866661L

/** Moves the icons of a bar without labels down. Only releases that draw such a bar have it. */
internal const val LOW_ICONS_WITHOUT_LABELS = 45845634L

/** Hands the buttons of the bottom bar to the extension wherever the app reads them. */
val bottomBarHook = patch {
    compatibleWith(YOUTUBE)
    dependsOn(youTubeSettings)

    execute {
        BottomBar.drawsIconOnlyTabs.implement { returnValue(bool(hasFeature(LOW_ICONS_WITHOUT_LABELS))) }
        methods("bottom bar readers") { literals(BOTTOM_BAR_MESSAGE) }.points { checkCast(bottomBar.descriptor) }.forEach {
            captureAs("bar", bottomBar.descriptor).after {
                capture("bar").assign(parseProtobuf(bottomBar, "bottom bar", BottomBar.arrange(protobufBytes(capture("bar")))))
            }
        }
    }
}

// Built by the app itself, for before the server sends one.
private val defaultBottomBar = method("default bottom bar") {
    strings("FEwhat_to_watch", "FEshorts", "FEsubscriptions", "FElibrary")
    params()
}

private val bottomBar = classTarget("bottom bar") {
    val message = defaultBottomBar.point { literal(BOTTOM_BAR_MESSAGE) }
        .previous { opcode(Opcode.IPUT_OBJECT) }
        .writer(1)
        .next { opcode(Opcode.CHECK_CAST) }
    bytecode.findClass(message.instruction.typeRef!!) ?: error("The bottom bar class is missing")
}
