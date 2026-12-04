// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.rifisfun

import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.method
import app.reseam.patch.point
import app.reseam.patches.redditclient.hideRandomFeedsFor

private const val SHOW_RANDOM = "pickSubredditShowRandom"

val hideRandomFeeds = hideRandomFeedsFor(RIF_IS_FUN) {
    showRandom.captureAs("show").after { capture("show").assign(bool(false)) }
}

private val showRandom = method("readSettings") {
    strings(SHOW_RANDOM)
    params("android.content.SharedPreferences")
}
    .point { string(SHOW_RANDOM) }
    .next { resultOf(Type.Boolean) }
