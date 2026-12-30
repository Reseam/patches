// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.internal

import app.reseam.patch.ExtMethod
import app.reseam.patch.MethodRefMatch
import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.dex.literal
import app.reseam.patch.methods
import app.reseam.patch.points

private const val WHITE = -1L

private val iconFilter: MethodRefMatch.() -> Unit = { name("setColorFilter"); params(Type.Int); returns(Type.Void) }

/** Passes each icon that YouTube paints white in code through [recolor], a static `(ImageView, int) -> int`. Older releases ship white icons instead. */
internal fun hookWhiteIcons(recolor: ExtMethod) {
    val painters = methods("white icons") { calls(iconFilter); calls { name("setImageResource"); params(Type.Int) }; literals(WHITE) }
    if (painters.all.isEmpty()) return
    painters.points("white icon") { invokeVirtual(iconFilter); argument(1) { literal(WHITE) } }.all.forEach {
        it.captureArgumentAs("icon", 0).captureArgumentAs("color", 1, Type.Int).before { capture("color").assign(call(recolor, capture("icon"), capture("color"))) }
    }
}
