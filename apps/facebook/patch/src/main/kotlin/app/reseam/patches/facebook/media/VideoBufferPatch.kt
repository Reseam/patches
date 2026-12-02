// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.media

import app.reseam.facebook.media.bindings.VideoBuffer
import app.reseam.facebook.settings.FacebookStrings
import app.reseam.facebook.settings.PlaybackSettings
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FacebookSettingsPages
import app.reseam.patches.facebook.core.facebookSettings
import app.reseam.patches.facebook.core.signatureCheck

val videoBuffer = patch(FacebookPatchStrings.videoBuffer) {
    description(FacebookPatchStrings.videoBufferDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck)
    settings(facebookSettings, section(FacebookSettingsPages.Video, FacebookStrings.sectionPlayback, PlaybackSettings.videoBuffer))

    execute {
        VideoBuffer.bufferedUs.implement { returnValue(param(0).cast(loadParameters).field(bufferedUs)) }
        VideoBuffer.rebuffering.implement { returnValue(param(0).cast(loadParameters).field(rebuffering)) }
        val loadControl = bytecode.findClass(exoContinueLoading.owner)!!.interfaces.single()
        val (continueLoading, startPlayback) = loadDecisions.all
            .filter { loadControl in bytecode.findClass(it.owner)!!.interfaces }
            .partition { it.name == exoContinueLoading.name }
        continueLoading.forEach { it.after { returnValue(VideoBuffer.keepLoading(result, param(0))) } }
        startPlayback.forEach { it.after { returnValue(VideoBuffer.shouldStart(result, param(0))) } }
    }
}

// ExoPlayer's load control; Facebook's own players implement the same interface.
private val exoContinueLoading = method("exoContinueLoading") {
    strings("DefaultLoadControl")
}

private val loadParameters get() = exoContinueLoading.parameterTypes.single()

private val loadDecisions = methods("loadDecisions") {
    accesses { owner(loadParameters) }
    params(loadParameters)
    returns(Type.Boolean)
}

private val bufferedUs = exoContinueLoading.field("bufferedUs") { owner(loadParameters); type(Type.Long) }

private val rebuffering = method("exoStartPlayback") {
    inClass(klass(exoContinueLoading.owner))
    params(loadParameters)
    returns(Type.Boolean)
    custom { name != exoContinueLoading.name }
}.field("rebuffering") { owner(loadParameters); type(Type.Boolean) }
