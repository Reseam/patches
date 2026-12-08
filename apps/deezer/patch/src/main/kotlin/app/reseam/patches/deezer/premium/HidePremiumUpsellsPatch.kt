// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.deezer.premium

import app.reseam.deezer.licence.bindings.Licence
import app.reseam.deezer.settings.DeezerStrings
import app.reseam.deezer.settings.PremiumSettings
import app.reseam.patch.alwaysReturnNull
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.deezer.DeezerPatchStrings
import app.reseam.patches.deezer.core.DEEZER
import app.reseam.patches.deezer.core.deezerSettings
import app.reseam.patches.deezer.core.editLicence
import app.reseam.patches.deezer.core.licenceOptions

val hidePremiumUpsells = patch(DeezerPatchStrings.hidePremiumUpsells) {
    description(DeezerPatchStrings.hidePremiumUpsellsDescription)
    compatibleWith(DEEZER)
    dependsOn(licenceOptions)
    settings(deezerSettings, section(DeezerStrings.sectionPremium, PremiumSettings.hidePremiumUpsells))

    execute {
        editLicence(PremiumSettings.hidePremiumUpsells, Licence.hidePremiumUpsells)
        gate(PremiumSettings.hidePremiumUpsells) {
            signInEntrypoints.before { returnValue(callStatic("java.util.Collections", "emptyMap", "()Ljava/util/Map;")) }
            entrypointKept.skip()
            premiumTabPage.alwaysReturnNull()
        }
    }
}

private val signInEntrypoints = klass("core.auth.module.UserAuthParsedResult").method("getConversionEntrypoints")

private val premiumTabPage = klass("core.auth.module.models.Checksums").method("getPremiumTab")

private const val ENTRYPOINT = "core.auth.module.models.AppConversionEntrypoint"

private val entrypointKept = method("entrypointsLoaded") {
    calls { owner(ENTRYPOINT); name("getName") }
    calls { owner("java.util.HashMap"); name("put") }
}.point {
    invokeVirtual { owner(ENTRYPOINT); name("getName") }
    then(within = 2) { invokeVirtual { owner("java.util.HashMap"); name("put") } }
}
