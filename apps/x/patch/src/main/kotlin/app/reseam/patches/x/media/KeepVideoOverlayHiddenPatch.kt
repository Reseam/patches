// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.media

import app.reseam.patch.before
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.x.XPatchStrings
import app.reseam.patches.x.core.X
import app.reseam.patches.x.core.XSettingsPages
import app.reseam.patches.x.core.unitInstance
import app.reseam.patches.x.core.xSettings
import app.reseam.x.settings.VideoSettings
import app.reseam.x.settings.XStrings

val keepVideoOverlayHidden = patch(XPatchStrings.keepVideoOverlayHidden) {
    description(XPatchStrings.keepVideoOverlayHiddenDescription)
    compatibleWith(X)
    settings(xSettings, section(XSettingsPages.Media, XStrings.sectionVideo, VideoSettings.keepVideoOverlayHidden))

    execute {
        gate(VideoSettings.keepVideoOverlayHidden) {
            overlayChanges.before {
                // It also takes the orientation, which is not a number.
                whenInstanceOf(param(0), "java.lang.Number") { returnValue(staticField(unitInstance)) }
            }
        }
    }
}

internal val overlayChanges = method("videoOverlayChanges") {
    name("emit")
    calls { name("setVisible") }
}
