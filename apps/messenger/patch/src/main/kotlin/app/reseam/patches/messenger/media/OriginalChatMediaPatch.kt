// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.media

import app.reseam.messenger.media.bindings.OriginalPhotos
import app.reseam.messenger.media.bindings.OriginalVideos
import app.reseam.messenger.settings.MediaSettings
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.signatureCheck

private const val ORIGINAL_QUALITY = 100

val originalChatMedia = patch(MessengerPatchStrings.originalChatMedia) {
    description(MessengerPatchStrings.originalChatMediaDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck)
    settings(messengerSettings, section(MessengerSettingsPages.Media, MessengerStrings.sectionMedia, MediaSettings.originalPhotos, MediaSettings.originalVideos))

    execute {
        // Re-encoding still drops the location and other metadata.
        photoTranscode.before {
            param(4).assign(OriginalPhotos.maxSide(param(2), param(4)))
            param(5).assign(OriginalPhotos.maxSide(param(2), param(5)))
        }
        gate(MediaSettings.originalPhotos) { photoQuality.alwaysReturn(ORIGINAL_QUALITY) }
        // Messenger's forceTranscode option, set for edited videos, is checked after this and still wins.
        videoPassthrough.after { capture("passthrough").assign(OriginalVideos.passthrough(capture("passthrough"), param(2))) }
    }
}

private val transcoder = klass("com.facebook.msys.mci.transcoder.DefaultMediaTranscoder")

// Both transcodeImage and transcodeImageAsync resize and encode here.
private val photoTranscode = method("photoTranscode") {
    inClass(transcoder)
    params(transcoder.descriptor, "java.io.ByteArrayOutputStream", Type.String, "java.util.Map", Type.Double, Type.Double)
}

// The passthrough answer is unboxed from the decision pair's first value, its only read in the worker.
private val videoPassthrough = method("videoWorker") { strings("mci_video_passthrough") }
    .point { field { name("first"); type("java.lang.Object") } }
    .next { resultOf(Type.Boolean) }
    .captureAs("passthrough")

private val photoQuality = transcoder.method("getImageTranscodeQuality")
