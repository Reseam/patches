// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.premium

import app.reseam.patch.Type
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.x.XPatchStrings
import app.reseam.patches.x.core.X
import app.reseam.patches.x.core.XSettingsPages
import app.reseam.patches.x.core.labelledField
import app.reseam.patches.x.core.xSettings
import app.reseam.patches.x.featureswitches.disableFeatureSwitches
import app.reseam.patches.x.featureswitches.featureSwitchOverrides
import app.reseam.x.settings.AdsSettings
import app.reseam.x.settings.XStrings

val hideMoney = patch(XPatchStrings.hideMoney) {
    description(XPatchStrings.hideMoneyDescription)
    compatibleWith(X)
    dependsOn(featureSwitchOverrides)
    settings(xSettings, section(XSettingsPages.Ads, XStrings.sectionPremium, AdsSettings.hideMoney))

    execute {
        disableFeatureSwitches(AdsSettings.hideMoney, "payments_enabled")
        gate(AdsSettings.hideMoney) { canAccessMoney.alwaysReturn(false) }
    }
}

private val signedInAccount = klass("signedInAccount") { strings(", canAccessPayments=", ", isPaymentsEnrolled=") }
private val moneyAccess = signedInAccount.labelledField("canAccessPayments")

private val canAccessMoney = method("canAccessMoney") {
    inClass(klass("moneyConfig") { strings("payments_shutdown_min_android_version") })
    accesses { owner(signedInAccount.descriptor); name(moneyAccess.name) }
    params()
    returns(Type.Boolean)
}
