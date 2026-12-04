// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.syncforreddit

import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.point
import app.reseam.patch.skipWhen
import app.reseam.patches.redditclient.hideShutdownNoticeFor

val hideShutdownNotice = hideShutdownNoticeFor(SYNC_FOR_REDDIT) {
    showShutdownNotice.skipWhen { bool(true) }
}

private val shutdownNoticeText = method("shutdownNoticeText") { stringsStartingWith("Dear Sync users,") }

private val showShutdownNotice = klass("com.laurencedawson.reddit_sync.ui.activities.MainActivity")
    .method("onCreate")
    .point {
        invokeStatic { params("java.lang.Class", "androidx.fragment.app.FragmentManager") }
        argument(0) { type(shutdownNoticeText.owner) }
    }
