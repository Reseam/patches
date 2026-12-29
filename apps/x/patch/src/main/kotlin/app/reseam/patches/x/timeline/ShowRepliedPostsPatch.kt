// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.timeline

import app.reseam.patch.appEntry
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.x.XPatchStrings
import app.reseam.patches.x.core.X
import app.reseam.patches.x.core.XSettingsPages
import app.reseam.patches.x.core.postsById
import app.reseam.patches.x.core.xSettings
import app.reseam.x.postfilters.bindings.PostFilters
import app.reseam.x.settings.TimelineSettings
import app.reseam.x.settings.XStrings

val showRepliedPosts = patch(XPatchStrings.showRepliedPosts) {
    description(XPatchStrings.showRepliedPostsDescription)
    compatibleWith(X)
    dependsOn(postsById)
    settings(xSettings, section(XSettingsPages.Home, XStrings.sectionTimeline, TimelineSettings.showRepliedPosts))

    execute {
        appEntry { PostFilters.showRepliedPosts() }
    }
}
