// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.layout

import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.youtube.YouTubePatchStrings
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.patches.youtube.internal.formFactorValue
import app.reseam.youtube.misc.bindings.FormFactor
import app.reseam.youtube.settings.AppearanceSettings
import app.reseam.youtube.settings.YouTubeStrings

val changeFormFactor = patch(YouTubePatchStrings.changeFormFactor) {
    description(YouTubePatchStrings.changeFormFactorDescription)
    compatibleWith(YOUTUBE)
    settings(youTubeSettings, section(YouTubeSettingsPages.Appearance, YouTubeStrings.sectionFormFactor, AppearanceSettings.changeFormFactor))

    execute {
        // The enum carries the wire value in its only instance field, and the client info builder
        // is the one place that field is read.
        formFactorValue
            .captureAs("formFactor", Type.Int)
            .after { capture("formFactor").assign(FormFactor.formFactor(capture("formFactor"))) }
    }
}
