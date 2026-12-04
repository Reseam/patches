// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.boostforreddit

import app.reseam.patch.alwaysReturn
import app.reseam.patch.method
import app.reseam.patches.redditclient.hideShutdownNoticeFor

val hideShutdownNotice = hideShutdownNoticeFor(BOOST_FOR_REDDIT) {
    val lemmyView = method("lemmyView") { literals(resources.id("layout", "view_lemmy")?.toLong() ?: error("layout/view_lemmy missing")) }
    method("showLemmyPrompt") { calls { owner(lemmyView.owner); name("<init>") } }.alwaysReturn()
}
