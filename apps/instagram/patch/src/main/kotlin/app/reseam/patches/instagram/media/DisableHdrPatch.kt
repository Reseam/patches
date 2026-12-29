// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.media

import app.reseam.instagram.hdr.bindings.HdrVideo
import app.reseam.instagram.settings.InstagramStrings
import app.reseam.instagram.settings.MediaSettings
import app.reseam.patch.Type
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.instagram.InstagramPatchStrings
import app.reseam.patches.instagram.core.INSTAGRAM
import app.reseam.patches.instagram.core.InstagramSettingsPages
import app.reseam.patches.instagram.core.instagramSettings
import app.reseam.patches.instagram.core.signatureCheck

private const val WINDOW = "android.view.Window"

val disableHdr = patch(InstagramPatchStrings.disableHdr) {
    description(InstagramPatchStrings.disableHdrDescription)
    compatibleWith(INSTAGRAM)
    dependsOn(signatureCheck)
    settings(instagramSettings, section(InstagramSettingsPages.Media, InstagramStrings.sectionMedia, MediaSettings.disableHdr))

    execute {
        val colorModeChanges = windowColorModeChanges.all.also { check(it.isNotEmpty()) { "No window color mode changes" } }
        gate(MediaSettings.disableHdr) {
            hdrSupported.after { capture("hdrSupported").assign(bool(false)) }
            // Instagram only changes the color mode to switch a window to HDR and back.
            colorModeChanges.forEach { it.skip() }
            videoSurfaceCreated.after { HdrVideo.limitBrightness(result) }
        }
    }
}

private val hdrSupported = method("screenCapabilities") { strings("isHdrSupported", "ScreenCapabilityUtil") }
    .point { string("isHdrSupported") }
    .previous { resultOf(Type.Boolean) }
    .captureAs("hdrSupported")

private val videoSurfaceCreated = method("videoSurfaceCreated") {
    calls { owner("android.view.SurfaceView"); name("setDesiredHdrHeadroom") }
    returns(Type.View)
}

private val windowColorModeChanges = methods("windowColorModeChanges") { calls { owner(WINDOW); name("setColorMode") } }
    .points("windowColorModeChanges") { invokeVirtual { owner(WINDOW); name("setColorMode") } }
