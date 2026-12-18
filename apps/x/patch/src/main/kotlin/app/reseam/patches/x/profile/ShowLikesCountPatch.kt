// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.profile

import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.appEntry
import app.reseam.patch.before
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.reserveLocal
import app.reseam.patch.settings.section
import app.reseam.patches.x.XPatchStrings
import app.reseam.patches.x.core.X
import app.reseam.patches.x.core.XSettingsPages
import app.reseam.patches.x.core.stringId
import app.reseam.patches.x.core.xApi
import app.reseam.patches.x.core.xSettings
import app.reseam.x.history.bindings.LikesCount
import app.reseam.x.settings.ProfileSettings
import app.reseam.x.settings.XStrings

val showLikesCount = patch(XPatchStrings.showLikesCount) {
    description(XPatchStrings.showLikesCountDescription)
    compatibleWith(X)
    dependsOn(xApi)
    settings(xSettings, section(XSettingsPages.Profile, XStrings.sectionProfile, ProfileSettings.showLikesCount))

    execute {
        appEntry { LikesCount.init() }

        // History picks each tab's title, then one call loads it as the tab's label.
        val likes = stringId("history_tab_likes")
        val historyTabs = method("historyTabs") { literals(likes) }
        val title = historyTabs.reserveLocal("title", Type.Int)
        val loadLabel = historyTabs.point { literal(likes) }.next { invokeStatic { returns(Type.String) } }
        loadLabel.captureArgumentAs("titleId", 1).before { local(title).assign(capture("titleId")) }
        loadLabel.next { resultOf(Type.String) }.captureAs("label").after {
            whenEqual(local(title), int(likes.toInt())) { capture("label").assign(LikesCount.withCount(capture("label"))) }
        }
    }
}
