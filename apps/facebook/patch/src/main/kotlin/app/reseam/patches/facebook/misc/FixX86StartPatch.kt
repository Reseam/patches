// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.misc

import app.reseam.facebook.startup.bindings.StartupTasks
import app.reseam.patch.after
import app.reseam.patch.field
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK

val fixX86Start = patch(FacebookPatchStrings.fixX86Start) {
    description(FacebookPatchStrings.fixX86StartDescription)
    compatibleWith(FACEBOOK)

    execute {
        skippedTasksStore.after { setStatic(skippedTasks, StartupTasks.skipped(staticField(skippedTasks))) }
    }
}

// The start-up tasks the scheduler skips, logged and then stored for it.
private val skippedTasksStore = method("startupTasks") { strings("FacebookApplication.createDelegate") }
    .point { field { type("java.util.Set") } }

private val skippedTasks = skippedTasksStore.field("skippedTasks")
