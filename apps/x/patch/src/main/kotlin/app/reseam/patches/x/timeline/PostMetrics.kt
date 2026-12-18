// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.timeline

import app.reseam.patch.MethodTarget
import app.reseam.patch.MethodsTarget
import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patches.x.core.MODIFIER
import app.reseam.patches.x.core.actionType
import app.reseam.patches.x.core.availablePost

internal const val BOXED_LONG = "Ljava/lang/Long;"

internal val actionBarState = klass("actionBarState") { strings("InlineActionBarState(entries=") }

/** The only composable taking an action type. */
internal val actionButton = method("actionButton") {
    hasParam(actionType.descriptor)
    hasParam(MODIFIER)
    flags(AccessFlags.STATIC)
}

/** The button's first String: the count as its caller formatted it. X draws no number for a null one. */
internal val countText get() = actionButton.parameterTypes.indexOf(Type.String)

// The button's recompose lambda, the one with two parameters, passes on what its caller gave.
internal val actionButtonCallers = methods("actionButtonCallers") {
    calls(actionButton)
    custom { parameterTypes.size != 2 }
}

/** Formats the "N Views" of an opened post. */
internal fun PatchRuntime.openedPostViews(): MethodTarget {
    val views = resources.id("plurals", "post_detail_view_count")?.toLong() ?: error("plurals/post_detail_view_count missing")
    return method("openedPostViews") { literals(views) }
}

/** The composables that draw the line with an opened post's time and views. */
internal fun PatchRuntime.openedPostLines(): MethodsTarget {
    val views = openedPostViews()
    return methods("openedPostLines") { calls(views) }
}

/** Draws a post on its own page. */
internal fun PatchRuntime.openedPost(): MethodTarget {
    val line = openedPostLines().single { Type.String !in parameterTypes }
    return method("openedPost") {
        param(0, availablePost.descriptor)
        calls(line)
    }
}
