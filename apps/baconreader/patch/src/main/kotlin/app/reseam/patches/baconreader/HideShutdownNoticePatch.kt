// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.baconreader

import app.reseam.patch.alwaysReturn
import app.reseam.patch.method
import app.reseam.patches.redditclient.hideShutdownNoticeFor

val hideShutdownNotice = hideShutdownNoticeFor(BACONREADER) {
    showShutdownNotice.alwaysReturn()
}

private val showShutdownNotice = method("showShutdownNotice") { strings("FINAL RELEASE ANNOUNCEMENT!") }
