// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.profile

import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.x.XPatchStrings
import app.reseam.patches.x.core.X
import app.reseam.patches.x.core.XSettingsPages
import app.reseam.patches.x.core.xSettings
import app.reseam.x.settings.ProfileSettings
import app.reseam.x.settings.XStrings

val fullSizeVideos = patch(XPatchStrings.fullSizeVideos) {
    description(XPatchStrings.fullSizeVideosDescription)
    compatibleWith(X)
    settings(xSettings, section(XSettingsPages.Profile, XStrings.sectionProfile, ProfileSettings.fullSizeVideos))

    execute {
        gate(ProfileSettings.fullSizeVideos) { smallVideoRows.alwaysReturnNull() }
    }
}

internal val viewTimeline = method("viewTimeline") { strings("Unsupported sub-tab type for combined tab: ") }

private val smallVideoRows = viewTimeline
    .point { field { owner(profileSubTab.descriptor); name("Videos") } }
    .next { invokeVirtual { paramCount(2) } }
    .callee("smallVideoRows")
