// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.internal

import app.reseam.patch.ExtMethod
import app.reseam.patch.MethodRefMatch
import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.methods
import app.reseam.patch.points

private val setBackgroundColor: MethodRefMatch.() -> Unit = { owner("android.view.View"); name("setBackgroundColor"); params(Type.Int) }

/** Passes [recolor] the background of whole pages, which can come from the server instead of the theme. */
internal fun PatchRuntime.hookPageBackgrounds(recolor: ExtMethod) {
    val stock = checkNotNull(resources.id("attr", "ytBaseBackground")) { "attr/ytBaseBackground is missing" }
    methods("page backgrounds") {
        returns(Type.Void)
        params()
        literals(stock.toLong())
        calls(setBackgroundColor)
    }.points { invokeVirtual(setBackgroundColor) }.forEach {
        captureArgumentAs("color", 1).before { capture("color").assign(recolor(capture("color"))) }
    }
}
