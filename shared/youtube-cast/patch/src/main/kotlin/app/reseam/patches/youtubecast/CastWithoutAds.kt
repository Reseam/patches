// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubecast

import app.reseam.patch.CompatiblePackage
import app.reseam.patch.PatchRuntime
import app.reseam.patch.ReseamPatch
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.classTarget
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.returnType
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.SettingsHost
import app.reseam.patch.settings.SettingsSection
import app.reseam.patches.youtubecommon.audioTracks
import app.reseam.patches.youtubecommon.mediaRouteButton
import app.reseam.patches.youtubecommon.playingVideo
import app.reseam.youtube.cast.bindings.CastButton

private const val ENTRY_POINT_BUTTON = "com.google.android.libraries.youtube.mdx.mediaroute.entrypoint.MdxEntryPointButton"

/** The app's own Cast button opens the devices without ads. [streams] is the app's patch that gets streams from other clients. */
fun castWithoutAdsFor(
    app: CompatiblePackage,
    settings: SettingsHost,
    section: SettingsSection,
    streams: ReseamPatch,
    extra: PatchRuntime.() -> Unit = {},
): ReseamPatch = patch(CastPatchStrings.castWithoutAds) {
    description(CastPatchStrings.castWithoutAdsDescription)
    compatibleWith(app)
    dependsOn(playingVideo, audioTracks, streams)
    settings(settings, section)

    execute {
        castButton.method("performClick").before { whenTrue(CastButton.open(thisObject)) { returnTrue() } }
        bytecode.findClass(ENTRY_POINT_BUTTON)?.let {
            entryPointClickListener.before {
                CastButton.addEntryPoint(thisObject, thisObject.field(entryPointStateField))
                capture("listener").assign(CastButton.onClick(capture("listener")))
            }
            setEntryPointState.before {
                param(0).assign(CastButton.entryPointState(thisObject, param(0)).cast(entryPointState.descriptor))
            }
            CastButton.setEntryPointState.implement {
                param(0).cast(entryPointButton.descriptor).call(setEntryPointState, param(1).cast(entryPointState.descriptor))
                returnVoid()
            }
        }

        castEnabled.after { capture("enabled").assign(CastButton.castEnabled(capture("enabled"))) }
        deviceFound.after { capture("found").assign(CastButton.deviceFound(capture("found"))) }

        connectionLook.before { CastButton.onDraw(thisObject) }
        connectionLook.point("connection") { opcode(Opcode.IGET) }.captureAs("connection", Type.Int)
            .after { capture("connection").assign(CastButton.connection(capture("connection"))) }

        extra()
    }
}

private val castButton = klass("com.google.android.libraries.youtube.mdx.mediaroute.MdxMediaRouteButton")

private val entryPointButton = klass(ENTRY_POINT_BUTTON)

// The button's own setOnClickListener only gets some of the clicks.
private val entryPointClickListener = method("cast entry point click listener") {
    inClass(entryPointButton)
    calls { name("setOnClickListener") }
}.point { invoke(Opcode.INVOKE_SUPER) { name("setOnClickListener") } }
    .captureArgumentAs("listener", 1, "android.view.View\$OnClickListener")

private val entryPointState = klass("cast entry point state") {
    strings("ACTIVE_DEVICE_DETECTED_WITH_PLAYBACK")
    extends("java.lang.Enum")
}

private val setEntryPointState = method("cast entry point state setter") {
    inClass(entryPointButton)
    params(entryPointState.descriptor)
    returns(Type.Void)
}

private val entryPointStateField = setEntryPointState.point("cast entry point state") { opcode(Opcode.IPUT_OBJECT) }
    .field("cast entry point state field")

private val connectionLook = mediaRouteButton.method("onCreateDrawableState")

private val buttonController = classTarget("cast button controller") {
    bytecode.findClass(registerButton.owner) ?: error("The cast button controller is missing")
}

private val registerButton = method("cast button registration") {
    params(mediaRouteButton.descriptor)
    returns(Type.Void)
    calls { owner("java.util.Set"); name("add") }
}

private val updateButtons = method("cast button update") {
    inClass(buttonController)
    params()
    returns(Type.Void)
    callsMethod { returnType == Type.Boolean && parameterTypes.size == 2 && parameterTypes[1] == Type.Int }
}

// Not where buttons register: with casting on, the app takes them as shown already and leaves them hidden.
private val castEnabled = updateButtons.point("casting enabled") { opcode(Opcode.IGET_BOOLEAN) }.captureAs("enabled", Type.Boolean)

private val deviceFound = updateButtons.point("cast device lookup") {
    invokeStatic { returns(Type.Boolean); paramCount(2) }
}.next { resultOf(Type.Boolean) }.captureAs("found", Type.Boolean)
