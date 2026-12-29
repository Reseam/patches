// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.media

import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.klass
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.points
import app.reseam.patch.settings.enabledWhile
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patch.settings.valueOf
import app.reseam.patches.x.XPatchStrings
import app.reseam.patches.x.core.X
import app.reseam.patches.x.core.XSettingsPages
import app.reseam.patches.x.core.contextualPost
import app.reseam.patches.x.core.labelledField
import app.reseam.patches.x.core.xSettings
import app.reseam.x.settings.MediaSettings
import app.reseam.x.settings.XStrings

val showSensitiveMedia = patch(XPatchStrings.showSensitiveMedia) {
    description(XPatchStrings.showSensitiveMediaDescription)
    compatibleWith(X)
    settings(xSettings, section(XSettingsPages.Media, XStrings.sectionMedia, MediaSettings.showSensitiveMedia, MediaSettings.blurSensitiveMedia))

    execute {
        enabledWhile(MediaSettings.blurSensitiveMedia, MediaSettings.showSensitiveMedia)
        gate(MediaSettings.showSensitiveMedia) {
            val writes = mediaVisibilityWrites.all
            require(writes.isNotEmpty()) { "no ContextualPost constructor stores its media visibility" }
            // A post without media visibility results shows its media as is.
            writes.forEach { write ->
                write.captureAs("visibility", mediaVisibilityResults.descriptor).before {
                    whenFalse(valueOf(MediaSettings.blurSensitiveMedia)) { capture("visibility").assign(nullObject) }
                }
            }
            // The only action there is asks for proof of age. Without one, a tap shows the media.
            blurConstructors.all.also { check(it.isNotEmpty()) { "no BlurImageInterstitial constructor" } }.forEach { constructor ->
                constructor.before { paramOfType(blurAction.type).assign(nullObject) }
            }
        }
    }
}

private val mediaVisibilityResults = klass("mediaVisibilityResults") { strings("MediaVisibilityResults(blurImageInterstitial=") }

private val mediaVisibilityWrites = contextualPost
    .methods("contextualPostConstructors") {
        hasParam(mediaVisibilityResults.descriptor)
        flags(AccessFlags.CONSTRUCTOR)
    }
    .points("mediaVisibilityWrites") {
        opcode(Opcode.IPUT_OBJECT)
        field {
            owner(contextualPost.descriptor)
            type(mediaVisibilityResults.descriptor)
        }
    }

private val blur = klass("blur") { strings("BlurImageInterstitial(opacity=") }

private val blurAction = blur.labelledField("interstitialAction")

private val blurConstructors = blur.methods("blurConstructors") {
    hasParam(blurAction.type)
    flags(AccessFlags.CONSTRUCTOR)
}
