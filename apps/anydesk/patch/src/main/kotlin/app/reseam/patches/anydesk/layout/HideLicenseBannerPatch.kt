// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.anydesk.layout

import app.reseam.anydesk.settings.AnyDeskSettings
import app.reseam.anydesk.settings.AnyDeskStrings
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.anydesk.AnyDeskPatchStrings
import app.reseam.patches.anydesk.core.ANYDESK
import app.reseam.patches.anydesk.core.anyDeskSettings

private const val NO_BANNER = 1

val hideLicenseBanner = patch(AnyDeskPatchStrings.hideLicenseBanner) {
    description(AnyDeskPatchStrings.hideLicenseBannerDescription)
    compatibleWith(ANYDESK)
    settings(anyDeskSettings, section(AnyDeskStrings.sectionLayout, AnyDeskSettings.hideLicenseBanner))

    execute {
        gate(AnyDeskSettings.hideLicenseBanner) {
            licenseBannerType.alwaysReturn(NO_BANNER)
        }
    }
}

private val licenseBannerType = method("licenseBannerType") { calls { name("jniGetLicenseBannerType") } }
