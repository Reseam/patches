// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubemusic.playback

import app.reseam.patch.ClassTarget
import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.addMethod
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.youtubecommon.parseProtobuf
import app.reseam.patches.youtubecommon.protobufBytes
import app.reseam.patches.youtubemusic.YouTubeMusicPatchStrings
import app.reseam.patches.youtubemusic.core.YOUTUBE_MUSIC
import app.reseam.patches.youtubemusic.core.YouTubeMusicSettingsPages
import app.reseam.patches.youtubemusic.core.queueChanged
import app.reseam.patches.youtubemusic.core.queueContents
import app.reseam.patches.youtubemusic.core.youTubeMusicSettings
import app.reseam.youtubemusic.playback.bindings.SongVideos
import app.reseam.youtubemusic.settings.YouTubeMusicSettings
import app.reseam.youtubemusic.settings.YouTubeMusicStrings

private const val LIST = "java.util.List"
private const val SPARSE_ARRAY = "android.util.SparseArray"

val unlockSongVideoSwitch = patch(YouTubeMusicPatchStrings.unlockSongVideoSwitch) {
    description(YouTubeMusicPatchStrings.unlockSongVideoSwitchDescription)
    compatibleWith(YOUTUBE_MUSIC)
    settings(youTubeMusicSettings, section(YouTubeMusicSettingsPages.Player, YouTubeMusicStrings.sectionPlayer, YouTubeMusicSettings.unlockSongVideoSwitch))

    execute {
        val unavailable = resources.id("string", "av_switch_video_unavailable") ?: error("The app has no string/av_switch_video_unavailable")
        val switch = klass(method("switch unavailable message") { literals(unavailable.toLong()) }.owner)
        allowSwitch(switch)
        pairPlayingTrack(switch)
    }
}

// Whether the account may switch. Its own check covers a tap, and the callers read the account themselves for the grey state.
private fun PatchRuntime.allowSwitch(switch: ClassTarget) {
    val switchAllowed = method("song and video switch allowed") {
        inClass(switch)
        params()
        returns(Type.Boolean)
        calls(audioOnlyAllowed)
    }
    val callers = methods("song and video switch callers") {
        calls(audioOnlyAllowed)
        calls { owner(switch.descriptor) }
    }
    gate(YouTubeMusicSettings.unlockSongVideoSwitch) {
        switchAllowed.alwaysReturn(true)
        callers.points("account check") { calls(audioOnlyAllowed) }.forEach {
            next { resultOf(Type.Boolean) }.captureAs("allowed", Type.Boolean).after { capture("allowed").assign(bool(true)) }
        }
    }
}

private fun PatchRuntime.pairPlayingTrack(switch: ClassTarget) {
    val pairSides = method("queue pair sides") { strings("Counterpart renderer absent in response. ") }
    val track = pairSides.point("queue pair track") { opcode(Opcode.IPUT_OBJECT) }.field("queue pair track").type
    val pairInit = klass(pairSides.owner).method("<init>")
    val (_, pairMessage, modes) = pairInit.parameterTypes
    val single = klass(method("single queue entry") { name("<init>"); params(Type.Long, track, Type.Boolean) }.owner)
    val entryId = method("queue entry id") { inClass(single); params(); returns(Type.Long) }

    val replacePlaying = queueContents.addMethod("reseam_replacePlaying", "(${Type.Object}${Type.Object})V") {
        whenEqual(call(playingEntry, thisObject), param(0)) {
            val entries = thisObject.fieldOfType(SPARSE_ARRAY).callVirtual(SPARSE_ARRAY, "get", "(I)${Type.Object}", int(0)).cast(LIST)
            entries.callInterface(LIST, "set", "(I${Type.Object})${Type.Object}", thisObject.fieldOfType(Type.Int), param(1))
            thisObject.call(queueChanged, nullObject)
        }
        returnVoid()
    }
    val switchState = klass("song and video switch state") { enumConstants("MUSIC_PLAYBACK_CONTENT_MODE_STATE_DISABLED") }
    val updateSwitch = method("update song and video switch") {
        inClass(switch)
        params()
        returns(Type.Void)
        accesses { owner(switchState.descriptor) }
    }
    SongVideos.replacePlaying.implement {
        val shownSwitch = param(3).cast(switch.descriptor)
        val message = parseProtobuf(klass(pairMessage), "queue pair", param(2))
        val id = param(1).cast(single.descriptor).call(entryId)
        val pair = newInstance(pairInit.owner, pairInit.proto, id, message, shownSwitch.fieldOfType(modes))
        param(0).cast(queueContents.descriptor).call(replacePlaying, param(1), pair)
        shownSwitch.call(updateSwitch)
        returnVoid()
    }
    switch.method("<init>").after { SongVideos.setSwitch(thisObject) }
    // The entry plays already. Announced as a pair, it would start again.
    listOf(startAnnounced, startAnnouncedSequence).forEach { start ->
        start.before { whenTrue(SongVideos.isPairing()) { returnVoid() } }
    }
    gate(YouTubeMusicSettings.unlockSongVideoSwitch) {
        queueChanged.after {
            val entry = call(playingEntry, thisObject)
            whenInstanceOf(entry, single.descriptor) {
                SongVideos.onTrack(thisObject, entry, protobufBytes(entry.cast(single.descriptor).fieldOfType(track)))
            }
        }
    }
}

private val playingEntry = queueChanged.point("playing entry") { invokeStatic { paramCount(1) } }.callee("playing entry")

private val queueListener = queueChanged.point("queue listener") { invokeInterface { paramCount(2) } }.callee("queue listener")

private val startAnnounced = method("start announced entry") {
    params(Type.Object, queueChanged.parameterTypes.single())
    returns(Type.Void)
    calls { params(playingEntry.returnType, queueChanged.parameterTypes.single(), Type.Boolean) }
}

// The app's newer player, which only some accounts have, takes the whole queue instead.
private val startAnnouncedSequence = method("start announced sequence") {
    inClass(klass("queue sequence") { strings("autoplay_enabled"); implements(queueListener.owner) })
    params(Type.Object, queueChanged.parameterTypes.single())
    returns(Type.Void)
}
