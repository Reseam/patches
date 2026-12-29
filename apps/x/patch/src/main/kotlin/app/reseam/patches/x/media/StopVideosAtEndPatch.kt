// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.media

import app.reseam.patch.Type
import app.reseam.patch.addMethod
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.x.XPatchStrings
import app.reseam.patches.x.core.FUNCTION0
import app.reseam.patches.x.core.X
import app.reseam.patches.x.core.XSettingsPages
import app.reseam.patches.x.core.labelledField
import app.reseam.patches.x.core.singleton
import app.reseam.patches.x.core.xSettings
import app.reseam.x.settings.VideoSettings
import app.reseam.x.settings.XStrings
import app.reseam.x.video.bindings.VideoEnd
import app.reseam.x.video.bindings.WaitAtEnd

val stopVideosAtEnd = patch(XPatchStrings.stopVideosAtEnd) {
    description(XPatchStrings.stopVideosAtEndDescription)
    compatibleWith(X)
    settings(xSettings, section(XSettingsPages.Media, XStrings.sectionVideo, VideoSettings.stopVideosAtEnd))

    execute {
        WaitAtEnd.target.classDef.addInterface(loopStrategy.type)
        WaitAtEnd.target.addMethod(repeatForever.name, repeatForever.proto) { returnValue(int(Int.MAX_VALUE)) }

        gate(VideoSettings.stopVideosAtEnd) {
            val configure = immersivePlayer.point { invokeDirect { owner(playerConfiguration.descriptor); name("<init>") } }
            // The new instance comes first.
            configure.captureArgumentAs("loops", configure.callee().parameterTypes.indexOf(loopStrategy.type) + 1)
                .before {
                    whenEqual(capture("loops"), staticField(klass(repeatForever.owner).singleton("repeatForever"))) {
                        capture("loops").assign(VideoEnd.waitAtEndStrategy().cast(loopStrategy.type))
                    }
                }
            // Players are shared, so each one is told either way.
            startPlayer.point { invokeInterface { params(Type.Int); returns(Type.Void) } }
                .captureArgumentAs("player", 0)
                .after {
                    val waitsAtEnd = VideoEnd.waitsAtEnd(thisObject.fieldOfType(playerConfiguration.descriptor).field(loopStrategy))
                    capture("player").cast(EXO_PLAYER).callInterface(EXO_PLAYER, setPauseAtEnd.name, setPauseAtEnd.proto, waitsAtEnd)
                }
            // X shows the play button only for a pause it knows about, such as unplugged headphones.
            playerPausedItself.before {
                whenEqual(param(0), int(PAUSED_AT_END_OF_MEDIA_ITEM)) { param(0).assign(int(PAUSED_BY_UNPLUGGED_AUDIO)) }
            }
        }
    }
}

private const val EXO_PLAYER = "Landroidx/media3/exoplayer/ExoPlayer;"
private const val MSG_SET_PAUSE_AT_END_OF_WINDOW = 23L
private const val PAUSED_BY_UNPLUGGED_AUDIO = 3
private const val PAUSED_AT_END_OF_MEDIA_ITEM = 5

private val playerConfiguration = klass("playerConfiguration") { strings("PlayerConfiguration(videoScale=") }
private val loopStrategy = playerConfiguration.labelledField("loopStrategy")

private val repeatForever = method("repeatForever") {
    params(Type.Long)
    returns(Type.Int)
    literals(Int.MAX_VALUE.toLong())
    custom { loopStrategy.type in classDef.interfaces }
}

private val persistentVideoSettings = klass("persistentVideoSettings") { strings("PersistentVideoSettings(hasLockedPlaybackSpeed=") }
private val autoAdvance = persistentVideoSettings.labelledField("isAutoAdvanceEnabled")

private val immersivePlayer = method("immersivePlayer") {
    calls { owner(playerConfiguration.descriptor); name("<init>") }
    accesses { owner(persistentVideoSettings.descriptor); name(autoAdvance.name) }
}

private val startPlayer = method("startPlayer") {
    name("invokeSuspend")
    accesses { owner(playerConfiguration.descriptor); name(playerConfiguration.labelledField("playbackSpeed").name) }
    accesses { type(EXO_PLAYER) }
}

private val playerPausedItself = method("playerPausedItself") {
    params(Type.Int, Type.Boolean)
    returns(Type.Void)
    literals(PAUSED_BY_UNPLUGGED_AUDIO.toLong())
    calls { owner(FUNCTION0); name("invoke") }
}

private val setPauseAtEnd = method("setPauseAtEnd") {
    params(Type.Boolean)
    returns(Type.Void)
    literals(MSG_SET_PAUSE_AT_END_OF_WINDOW)
    custom { EXO_PLAYER in classDef.interfaces }
}
