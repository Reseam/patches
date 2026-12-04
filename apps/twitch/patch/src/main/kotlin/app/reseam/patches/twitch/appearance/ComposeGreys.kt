// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.twitch.appearance

import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.method
import app.reseam.patch.point
import app.reseam.patches.twitch.core.resourceId
import app.reseam.twitch.theme.bindings.ComposeColors

/** Points the grey steps that Compose screens such as Settings build at the app's grey colors. */
internal fun PatchRuntime.recolorComposeGreys() {
    composeGreys.forEach { (step, composeGrey) ->
        val grey = resourceId("color", "$GREY$step").toInt()
        composeGrey.after { capture("greyStep$step").assign(ComposeColors.appColor(capture("greyStep$step"), int(grey))) }
    }
}

// The grey steps that Twitch's Compose tokens build from their own ARGB value and keep. The class also builds steps 5
// and 11 without keeping them.
private val composeGreyArgbs = mapOf(
    1 to 0xFF0E0E10,
    2 to 0xFF18181B,
    3 to 0xFF1F1F23,
    4 to 0xFF26262C,
    6 to 0xFF3B3B44,
    12 to 0xFFDEDEE3,
    13 to 0xFFE6E6EA,
    15 to 0xFFF7F7F8,
)

// Twitch's Compose color tokens build every color once, in the token class's initializer.
private val composeColorTokens = method("composeColorTokens") {
    name("<clinit>")
    literals(composeGreyArgbs.getValue(1), composeGreyArgbs.getValue(15))
}

private val composeGreyArgbPoints = composeGreyArgbs.mapValues { (step, argb) ->
    composeColorTokens.point("greyStep${step}Argb") { literal(argb) }
}

// The class builds step 14 from a register it loaded for an earlier color, so its color is the last result before
// the ARGB value of step 15.
private val composeGreys = composeGreyArgbPoints.map { (step, argbPoint) -> step to argbPoint.next { resultOf(Type.Long) } }
    .plus(14 to composeGreyArgbPoints.getValue(15).previous { resultOf(Type.Long) })
    .map { (step, result) -> step to result.captureAs("greyStep$step", Type.Long) }
