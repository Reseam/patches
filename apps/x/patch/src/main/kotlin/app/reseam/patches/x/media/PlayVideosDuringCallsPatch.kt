// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.media

import app.reseam.patch.Type
import app.reseam.patch.appEntry
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.x.XPatchStrings
import app.reseam.patches.x.core.X
import app.reseam.patches.x.core.XSettingsPages
import app.reseam.patches.x.core.xSettings
import app.reseam.x.settings.VideoSettings
import app.reseam.x.settings.XStrings
import app.reseam.x.video.bindings.CallPlayback

val playVideosDuringCalls = patch(XPatchStrings.playVideosDuringCalls) {
    description(XPatchStrings.playVideosDuringCallsDescription)
    compatibleWith(X)
    settings(xSettings, section(XSettingsPages.Media, XStrings.sectionVideo, VideoSettings.playVideosDuringCalls))

    execute {
        appEntry { CallPlayback.init(application) }
        // A call holds the audio focus, and X pauses a video that is refused it. During one, videos don't ask.
        gate(VideoSettings.playVideosDuringCalls) {
            videoBecomesAudible.before { whenTrue(CallPlayback.inCall()) { returnVoid() } }
        }
    }
}

private val videoAudioFocus = klass("videoAudioFocus") { strings("VideoAudioFocus", "onAudible: focus granted") }

private val videoBecomesAudible = method("videoBecomesAudible") {
    inClass(videoAudioFocus)
    strings("onAudible: focus granted")
    returns(Type.Void)
}
