// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.media

import app.reseam.facebook.media.bindings.Hdr
import app.reseam.facebook.settings.FacebookStrings
import app.reseam.facebook.settings.PlaybackSettings
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FacebookSettingsPages
import app.reseam.patches.facebook.core.facebookSettings
import app.reseam.patches.facebook.core.signatureCheck

// The window's HDR mode raises the brightness; the display checks make the player pick HDR tracks.
val disableHdr = patch(FacebookPatchStrings.disableHdr) {
    description(FacebookPatchStrings.disableHdrDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck)
    settings(facebookSettings, section(FacebookSettingsPages.Video, FacebookStrings.sectionPlayback, PlaybackSettings.disableHdr))

    execute {
        val windows = bytecode.redirectCalls("android.view.Window", "setColorMode", Hdr.setColorMode)
        val displays = bytecode.redirectCalls("android.view.Display", "isHdr", Hdr.isHdr) +
            bytecode.redirectCalls("android.view.Display", "getHdrCapabilities", Hdr.hdrCapabilities)
        log.info("Redirected $windows color mode and $displays HDR display calls")
    }
}
