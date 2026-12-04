// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.baconreader

import app.reseam.baconreader.requests.bindings.BaconRequests
import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.replace

private const val REQUEST_TASK = $$"com.onelouder.baconreader.reddit.RedditApi$1"

// Rebuilt without the catch that turned every failure into the farewell message.
val showRequestErrors = patch(BaconReaderPatchStrings.showRequestErrors) {
    description(BaconReaderPatchStrings.showRequestErrorsDescription)
    compatibleWith(BACONREADER)

    execute {
        runTask.replace {
            val body = call(
                sendRequest,
                thisObject.field(task.field("val\$context")),
                thisObject.field(task.field("val\$method")),
                thisObject.field(task.field("val\$path")),
                thisObject.field(task.field("val\$params")),
                thisObject.field(task.field("val\$token")),
            )
            returnValue(BaconRequests.result(body, thisObject.field(task.field("val\$typeRef"))))
        }
    }
}

private val task = klass(REQUEST_TASK)
private val runTask = task.method("runTask")
private val sendRequest = klass("com.onelouder.baconreader.reddit.RedditApi").method("access\$000")
