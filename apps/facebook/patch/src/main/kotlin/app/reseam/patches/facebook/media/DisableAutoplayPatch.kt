// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.media

import app.reseam.facebook.settings.FacebookStrings
import app.reseam.facebook.settings.PlaybackSettings
import app.reseam.patch.after
import app.reseam.patch.enumConstant
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FacebookSettingsPages
import app.reseam.patches.facebook.core.facebookSettings
import app.reseam.patches.facebook.core.signatureCheck

// Reads as Facebook's own Never autoplay; the choice saved to the account stays as it is.
val disableAutoplay = patch(FacebookPatchStrings.disableAutoplay) {
    description(FacebookPatchStrings.disableAutoplayDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck)
    settings(facebookSettings, section(FacebookSettingsPages.Video, FacebookStrings.sectionPlayback, PlaybackSettings.disableVideoAutoplay))

    execute {
        gate(PlaybackSettings.disableVideoAutoplay) {
            effectiveAutoplay.after { returnValue(staticField(autoplayOff)) }
        }
    }
}

// Facebook's own check of whether a video may autoplay, which also follows power saving.
private val autoplayCheck = klass("autoplayCheck") { strings("VideoAutoPlayPowerSettings") }

// The autoplay setting in effect: the account's choice, or Facebook's default for it.
private val effectiveAutoplay = method("effectiveAutoplay") {
    inClass(klass(autoplayCheck.descriptor))
    params()
    custom { returnType.startsWith("L") }
}

private val autoplayOff get() = klass(effectiveAutoplay.returnType).enumConstant("OFF")
