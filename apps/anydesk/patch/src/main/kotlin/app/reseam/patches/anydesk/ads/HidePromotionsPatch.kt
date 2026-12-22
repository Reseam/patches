// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.anydesk.ads

import app.reseam.anydesk.settings.AnyDeskSettings
import app.reseam.anydesk.settings.AnyDeskStrings
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.anydesk.AnyDeskPatchStrings
import app.reseam.patches.anydesk.core.ANYDESK
import app.reseam.patches.anydesk.core.anyDeskSettings

val hidePromotions = patch(AnyDeskPatchStrings.hidePromotions) {
    description(AnyDeskPatchStrings.hidePromotionsDescription)
    compatibleWith(ANYDESK)
    settings(anyDeskSettings, section(AnyDeskStrings.sectionAds, AnyDeskSettings.hidePromotions))

    execute {
        gate(AnyDeskSettings.hidePromotions) {
            promotionReceived.forEach { it.alwaysReturn() }
        }
    }
}

private val promotionReceived = listOf("onMotdText", "onMotdImage", "onMotdCombined").map { klass("com.anydesk.jni.JniAdExt").method(it) }
