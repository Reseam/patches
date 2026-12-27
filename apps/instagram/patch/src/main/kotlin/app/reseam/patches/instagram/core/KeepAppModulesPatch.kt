// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.core

import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patches.instagram.InstagramPatchStrings

val keepAppModules = patch(InstagramPatchStrings.keepAppModules) {
    description(InstagramPatchStrings.keepAppModulesDescription)
    compatibleWith(INSTAGRAM)

    execute {
        // The Play Store removes a module by updating the app. Android then sees it as the app's installer and asks before
        // anyone else's update.
        removeModules.before { returnValue(call(playStoreMissing)) }
    }
}

private val removeModules = method("removeModules") {
    strings("deferredUninstall(%s)")
    params(Type.List)
}

// What it returns on phones without the Play Store: a failed task.
private val playStoreMissing = removeModules.point("Play Store missing") { invokeStatic { params() } }.callee("playStoreMissing")
