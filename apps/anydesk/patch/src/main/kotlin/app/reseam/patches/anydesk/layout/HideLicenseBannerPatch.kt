// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.anydesk.layout

import app.reseam.anydesk.settings.AnyDeskSettings
import app.reseam.anydesk.settings.AnyDeskStrings
import app.reseam.patch.Type
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.anydesk.AnyDeskPatchStrings
import app.reseam.patches.anydesk.core.ANYDESK
import app.reseam.patches.anydesk.core.anyDeskSettings

private const val VIEW_GONE = 8

val hideLicenseBanner = patch(AnyDeskPatchStrings.hideLicenseBanner) {
    description(AnyDeskPatchStrings.hideLicenseBannerDescription)
    compatibleWith(ANYDESK)
    settings(anyDeskSettings, section(AnyDeskStrings.sectionLayout, AnyDeskSettings.hideLicenseBanner))

    execute {
        gate(AnyDeskSettings.hideLicenseBanner) {
            licenseBannerVisibility.before { capture("visibility").assign(int(VIEW_GONE)) }
        }
    }
}

private val licenseBannerVisibility = method("updateLicenseBanner") {
    inClass(klass("licenseBanner") { strings("ad.banner.expired.needs_review_by_legal.android") })
    calls { params(Type.View, Type.Int); returns(Type.Void) }
}
    .point { invokeStatic { params(Type.View, Type.Int); returns(Type.Void) } }
    .captureArgumentAs("visibility", 1, Type.Int)
