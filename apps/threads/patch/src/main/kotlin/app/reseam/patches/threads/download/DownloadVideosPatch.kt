// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.threads.download

import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.enumConstant
import app.reseam.patch.field
import app.reseam.patch.fieldOfType
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.proto
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.threads.ThreadsPatchStrings
import app.reseam.patches.threads.core.THREADS
import app.reseam.patches.threads.core.signatureCheck
import app.reseam.patches.threads.core.threadsSettings
import app.reseam.threads.download.bindings.VideoDownloads
import app.reseam.threads.settings.DownloadSettings
import app.reseam.threads.settings.ThreadsStrings

private const val MEDIA = "com.instagram.feed.media.Media"
private const val VIDEO_VERSION = "com.instagram.api.schemas.VideoVersionIntf"

val downloadVideos = patch(ThreadsPatchStrings.downloadVideos) {
    description(ThreadsPatchStrings.downloadVideosDescription)
    compatibleWith(THREADS)
    dependsOn(signatureCheck)
    settings(threadsSettings, section(ThreadsStrings.sectionDownloads, DownloadSettings.saveVideos, DownloadSettings.downloadFolder))

    execute {
        // Threads offers to save photos and leaves videos out.
        gate(DownloadSettings.saveVideos) { videoCheck.next { resultOf() }.captureAs("video").after { capture("video").assign(bool(false)) } }
        saveLabel.captureAs("label").after {
            val sheet = thisObject.field(klass(sheetRows.owner).fieldOfType(shownMedia.owner))
            capture("label").assign(VideoDownloads.saveLabel(capture("label"), sheet.field(shownMedia)))
        }
        saveTapped.before { whenTrue(VideoDownloads.save(param(0), thisObject.field(shownMedia))) { returnVoid() } }

        val isVideo = videoCheck.callee("isVideo")
        VideoDownloads.isVideo.implement { returnValue(param(0).cast(MEDIA).call(isVideo)) }
        VideoDownloads.idOf.implement { returnValue(param(0).cast(MEDIA).callVirtual(MEDIA, "getId", proto(Type.String))) }
        VideoDownloads.versions.implement { returnValue(param(0).cast(MEDIA).call(videoVersions)) }
        VideoDownloads.urlOf.implement { returnValue(param(0).cast(VIDEO_VERSION).callInterface(VIDEO_VERSION, "getUrl", proto(Type.String))) }
        mapOf(VideoDownloads.widthOf to "width", VideoDownloads.heightOf to "height").forEach { (size, key) ->
            size.implement { returnValue(param(0).cast(VIDEO_VERSION).callInterface(VIDEO_VERSION, sizeGetter(key).name, proto("java.lang.Integer"))) }
        }
    }
}

private val mediaAction = klass("mediaAction") { enumConstants("Markup", "SaveImage", "QuoteIgMedia") }

// The sheet you get by holding a post's media: which of the actions it lists, and a tap on Save.
private val sheetActions = method("sheetActions") {
    accesses { owner(mediaAction.descriptor); name(mediaAction.enumConstant("SaveImage").name) }
    calls { owner(MEDIA); params(); returns(Type.Boolean) }
}

private val videoCheck = sheetActions.point { invokeVirtual { owner(MEDIA); params(); returns(Type.Boolean) } }

private val shownMedia = sheetActions.field("shownMedia") { type(MEDIA) }

private val saveTapped = method("saveTapped") { inClass(klass(shownMedia.owner)); params(Type.Context); returns(Type.Void) }

private val sheetRows = method("sheetRows") { stringsStartingWith("com.instagram.barcelona.postmedia.ui.MediaActionMenuSheet.<anonymous>") }

private val saveListener = method("saveListener") { calls(saveTapped) }

// The save row loads its label right before it makes its listener.
private val saveLabel = sheetRows.point { invokeStatic { returns(saveListener.owner) } }
    .previous { invokeStatic { returns(Type.String); paramCount(2) } }
    .next { resultOf(Type.String) }

private val videoVersions = method("videoVersions") { inClass(klass(MEDIA)); strings("video_versions"); returns(Type.List); params() }

private fun sizeGetter(key: String) = method("video $key") {
    inClass(klass("com.instagram.api.schemas.ImmutablePandoVideoVersion"))
    literals(key.hashCode().toLong())
    returns("java.lang.Integer")
}
