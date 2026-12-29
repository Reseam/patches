// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.nothingx.core

import app.reseam.gmscore.settings.GmsCoreStrings
import app.reseam.patch.settings.settingsHost
import app.reseam.patches.bundle.reseamAbout
import app.reseam.patches.bundle.reseamBrand

val nothingXSettings = settingsHost("nothing-x") {
    compatibleWith(NOTHING_X)
    brand(reseamBrand)
    about(reseamAbout)
    strings(GmsCoreStrings)
}
