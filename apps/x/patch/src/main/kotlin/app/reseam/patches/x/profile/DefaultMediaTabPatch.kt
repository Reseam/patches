// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.profile

import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.x.XPatchStrings
import app.reseam.patches.x.core.X
import app.reseam.patches.x.core.XSettingsPages
import app.reseam.patches.x.core.xSettings
import app.reseam.x.profile.bindings.ProfileMedia
import app.reseam.x.settings.ProfileSettings
import app.reseam.x.settings.XStrings

val defaultMediaTab = patch(XPatchStrings.defaultMediaTab) {
    description(XPatchStrings.defaultMediaTabDescription)
    compatibleWith(X)
    settings(xSettings, section(XSettingsPages.Profile, XStrings.sectionProfile, ProfileSettings.defaultMediaTab))

    execute {
        combinedTimeline.before {
            val initial = paramOfType(profileSubTab.descriptor)
            initial.assign(ProfileMedia.initialSubTab(paramOfType(Type.List), initial).cast(profileSubTab.descriptor))
        }
    }
}

internal val profileSubTab = klass("profileSubTab") { enumConstants("Posts", "Media", "Photos", "Videos") }

internal val combinedTimeline = klass("combinedProfileTimeline") {
    strings("Combined timeline requires at least two sub-tabs")
}.method("<init>") { hasParam(Type.List); hasParam(profileSubTab.descriptor) }
