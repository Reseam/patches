// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.internal

import app.reseam.patch.after
import app.reseam.patch.patch
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtube.core.mainActivityOnCreate
import app.reseam.youtube.misc.bindings.FixStatusBarRoom

/**
 * A phone set to hide its camera cutout starts the window below the status bar and still reports the bar's height,
 * so YouTube leaves that room twice.
 */
val fixStatusBarRoom = patch {
    compatibleWith(YOUTUBE)
    dependsOn(mainActivityHook)

    execute {
        mainActivityOnCreate.after { FixStatusBarRoom.fitInsets(thisObject) }
        bytecode.redirectCalls("android.view.View", "getRootWindowInsets", FixStatusBarRoom.rootInsets)
    }
}
