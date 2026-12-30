// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.bookmarks

import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.appEntry
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patch.settings.stored
import app.reseam.patches.x.XPatchStrings
import app.reseam.patches.x.core.X
import app.reseam.patches.x.core.XSettingsPages
import app.reseam.patches.x.core.postsById
import app.reseam.patches.x.core.xSettings
import app.reseam.patches.x.featureswitches.featureSwitchOverrides
import app.reseam.patches.x.featureswitches.forceFeatureSwitches
import app.reseam.patches.x.timeline.keepLoadingPages
import app.reseam.x.bookmarks.bindings.BookmarkFolders
import app.reseam.x.settings.ProfileSettings
import app.reseam.x.settings.XStrings

val bookmarkFolders = patch(XPatchStrings.bookmarkFolders) {
    description(XPatchStrings.bookmarkFoldersDescription)
    compatibleWith(X)
    dependsOn(postsById, featureSwitchOverrides)
    settings(
        xSettings,
        section(XSettingsPages.Profile, XStrings.sectionProfile, ProfileSettings.bookmarkFolders),
        stored(ProfileSettings.savedBookmarkFolders),
    )

    execute {
        appEntry { BookmarkFolders.init(application) }
        hasFeature.after { result.assign(BookmarkFolders.unlockFolders(param(0), result)) }
        forceFeatureSwitches(ProfileSettings.bookmarkFolders, "bookmarks_tray_android_enabled" to "true")
        keepLoadingPages(ProfileSettings.bookmarkFolders)
    }
}

private val hasFeature = method("hasFeature") {
    strings("client_feature_switch/", "/true")
    params(Type.String)
    returns(Type.Boolean)
}
