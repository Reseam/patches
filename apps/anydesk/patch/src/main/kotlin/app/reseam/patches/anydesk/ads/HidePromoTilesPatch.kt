// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.anydesk.ads

import app.reseam.anydesk.settings.AnyDeskSettings
import app.reseam.anydesk.settings.AnyDeskStrings
import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.anydesk.AnyDeskPatchStrings
import app.reseam.patches.anydesk.core.ANYDESK
import app.reseam.patches.anydesk.core.anyDeskSettings

val hidePromoTiles = patch(AnyDeskPatchStrings.hidePromoTiles) {
    description(AnyDeskPatchStrings.hidePromoTilesDescription)
    compatibleWith(ANYDESK)
    settings(anyDeskSettings, section(AnyDeskStrings.sectionAds, AnyDeskSettings.hidePromoTiles))

    execute {
        gate(AnyDeskSettings.hidePromoTiles) {
            promoTiles.before { returnValue(newInstance(Type.ArrayList)) }
        }
    }
}

private val promoTiles = method("promoTiles") {
    inClass(klass("com.anydesk.jni.JniAdExt"))
    calls { owner("java.util.Collections"); name("reverse") }
}
