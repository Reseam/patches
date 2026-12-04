// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.rifisfun

import app.reseam.patch.alwaysReturnNull
import app.reseam.patch.method
import app.reseam.patches.redditclient.hideShutdownNoticeFor

val hideShutdownNotice = hideShutdownNoticeFor(RIF_IS_FUN) {
    remoteAnnouncement.alwaysReturnNull()
}

private val remoteAnnouncement = method("remoteAnnouncement") { strings("Skipping rif_announcement empty string") }
