// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.core

import app.reseam.meta.settings.MetaStrings
import app.reseam.patch.settings.settingsHost
import app.reseam.patches.bundle.reseamAbout
import app.reseam.patches.bundle.reseamBrand

val facebookSettings = settingsHost("facebook") {
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck)
    brand(reseamBrand)
    about(reseamAbout)
    strings(MetaStrings)
}
