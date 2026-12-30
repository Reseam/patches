// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.internal

import app.reseam.patch.MethodTarget
import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.youtube.miniplayer.bindings.MiniplayerRect

private const val SELF_PLACED_MINIPLAYER = 45866746L

/** Lets the extension choose where the player goes when it is minimized. */
val miniplayerRectHook = patch {
    compatibleWith(YOUTUBE)
    dependsOn(mainActivityHook, watchPageHook)

    execute {
        val floatingRect = floatingRect()
        floatingRect.before { param(0).assign(MiniplayerRect.place(thisObject, param(0))) }
        MiniplayerRect.moveTo.implement {
            param(0).cast(floatingRect.owner).call(floatingRect, param(1))
            returnVoid()
        }
        overrideOptionalBooleanFeature(SELF_PLACED_MINIPLAYER, MiniplayerRect.placesItself)
    }
}

// Places the floating miniplayer: YouTube animates the player to this rect on minimize and from it on expand.
private fun PatchRuntime.floatingRect() = method("miniplayer floating rect") {
    inClass(klass(miniplayerSizing().owner))
    params("android.graphics.Rect")
    returns(Type.Void)
}

/** Sizes and places the floating miniplayer. */
internal fun PatchRuntime.miniplayerSizing(): MethodTarget {
    val maxSize = resources.id("dimen", "miniplayer_max_size")?.toLong()
        ?: error("dimen/miniplayer_max_size is missing")
    return method("miniplayerSizing") {
        flags(AccessFlags.CONSTRUCTOR)
        literals(maxSize)
    }
}
