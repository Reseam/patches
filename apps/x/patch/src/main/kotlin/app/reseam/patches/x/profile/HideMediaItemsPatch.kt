// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.profile

import app.reseam.patch.appEntry
import app.reseam.patch.patch
import app.reseam.patch.settings.enabledWhile
import app.reseam.patch.settings.section
import app.reseam.patches.x.XPatchStrings
import app.reseam.patches.x.core.X
import app.reseam.patches.x.core.XSettingsPages
import app.reseam.patches.x.core.xApi
import app.reseam.patches.x.core.xSettings
import app.reseam.patches.x.featureswitches.featureSwitchOverrides
import app.reseam.patches.x.timeline.keepLoadingPages
import app.reseam.x.postfilters.bindings.PostFilters
import app.reseam.x.settings.ProfileSettings
import app.reseam.x.settings.XStrings

val hideMediaItems = patch(XPatchStrings.hideMediaItems) {
    description(XPatchStrings.hideMediaItemsDescription)
    compatibleWith(X)
    dependsOn(xApi, featureSwitchOverrides)
    settings(
        xSettings,
        section(
            XSettingsPages.Profile,
            XStrings.sectionProfile,
            ProfileSettings.hideMediaReplies,
            ProfileSettings.hideOwnMediaReplies,
            ProfileSettings.hideMediaGifs,
        ),
    )

    execute {
        enabledWhile(ProfileSettings.hideOwnMediaReplies, ProfileSettings.hideMediaReplies)
        appEntry { PostFilters.hideMediaItems() }
        for (setting in listOf(ProfileSettings.hideMediaReplies, ProfileSettings.hideMediaGifs)) keepLoadingPages(setting)
    }
}
