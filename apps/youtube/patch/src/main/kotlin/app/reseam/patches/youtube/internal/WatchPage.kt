// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.internal

import app.reseam.patch.MethodTarget
import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtube.core.mainActivityOnCreate
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.youtube.player.bindings.WatchPage

val watchPageHook = patch {
    compatibleWith(YOUTUBE)
    dependsOn(youTubeSettings)

    execute {
        mainActivityOnCreate.before { WatchPage.reset() }
        watchPageChange().before { WatchPage.set(param(0)) }
    }
}

/** Told each time the watch page opened, was minimized or closed. */
internal fun PatchRuntime.watchPageChange(): MethodTarget {
    val panels = listOf("engagement_panel_root_view", "engagement_panel_lower_view").map {
        resources.id("layout", it)?.toLong() ?: error("layout/$it is missing")
    }
    val watchPage = klass(method("watch page inflation") {
        literals(*panels.toLongArray())
        calls { owner("java.util.concurrent.atomic.AtomicBoolean"); name("compareAndSet") }
    }.owner)
    return method("watch page change") {
        inClass(watchPage)
        params(Type.Int)
        returns(Type.Void)
        accesses { owner(watchPage.descriptor); type(Type.Boolean) }
    }
}
