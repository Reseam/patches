// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubemusic.playback

import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.enumConstant
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.youtubemusic.YouTubeMusicPatchStrings
import app.reseam.patches.youtubemusic.core.YOUTUBE_MUSIC
import app.reseam.patches.youtubemusic.core.YouTubeMusicSettingsPages
import app.reseam.patches.youtubemusic.core.startPlayback
import app.reseam.patches.youtubemusic.core.youTubeMusicSettings
import app.reseam.youtubemusic.playback.bindings.RememberShuffle
import app.reseam.youtubemusic.settings.YouTubeMusicSettings
import app.reseam.youtubemusic.settings.YouTubeMusicStrings

val rememberShuffleAndRepeat = patch(YouTubeMusicPatchStrings.rememberShuffleAndRepeat) {
    description(YouTubeMusicPatchStrings.rememberShuffleAndRepeatDescription)
    compatibleWith(YOUTUBE_MUSIC)
    settings(youTubeMusicSettings, section(YouTubeMusicSettingsPages.Playback, YouTubeMusicStrings.sectionQueue, YouTubeMusicSettings.rememberShuffleAndRepeat))

    execute {
        gate(YouTubeMusicSettings.rememberShuffleAndRepeat) { repeatReset.skip() }
        rememberShuffle()
    }
}

// Sets the repeat mode and stores it for the next launch.
private val setRepeatMode = method("setRepeatMode") {
    strings("pref_key_loop_mode")
    paramCount(2)
    returns(Type.Void)
}

// Starting playback from the app turns repeat off.
private val repeatReset = startPlayback.point("repeatReset") { calls(setRepeatMode) }

private val queueManager = klass("queueManager") { strings("Trying to call shuffle on a non shuffleable queue.") }

private val queueContents = klass("queueContents") { strings("Attempted to move a queue item to a negative position.") }

// Tells the queue's listeners that its items changed; a new queue's songs arrive this way.
private val queueChanged = method("queueChanged") {
    inClass(queueContents)
    paramCount(1)
    returns(Type.Void)
    calls { owner("java.util.Set"); name("iterator") }
    custom { parameterTypes.single() != Type.Int }
}

private fun PatchRuntime.rememberShuffle() {
    val shuffleOnLabel = resources.id("string", "accessibility_shuffle_on") ?: error("The app has no string/accessibility_shuffle_on")
    // The shuffle button describes each shuffle state; its parameter is the state type.
    val shuffleLabel = method("shuffleLabel") {
        literals(shuffleOnLabel.toLong())
        returns(Type.String)
    }
    val shuffleState = shuffleLabel.parameterTypes.single()
    val setShuffle = method("setShuffle") {
        params(shuffleState)
        returns(Type.Void)
        calls { owner("android.os.Handler"); name("post") }
    }
    val shuffleController = klass(setShuffle.owner)
    val toggleShuffle = method("toggleShuffle") {
        inClass(shuffleController)
        params()
        returns(Type.Void)
        calls(setShuffle)
    }
    val shuffleControllerInit = method("shuffleControllerInit") {
        inClass(shuffleController)
        name("<init>")
        hasParam(queueManager.descriptor)
    }
    val shuffleAll = klass(shuffleState).enumConstant("SHUFFLE_ALL")

    RememberShuffle.shuffleAll.implement {
        param(0).cast(shuffleController.descriptor).call(setShuffle, staticField(shuffleAll))
        returnVoid()
    }
    gate(YouTubeMusicSettings.rememberShuffleAndRepeat) {
        shuffleControllerInit.after { RememberShuffle.controller(thisObject) }
        toggleShuffle.point { invokeVirtual { name(setShuffle.name); params(shuffleState) } }
            .captureArgumentAs("state", 1, shuffleState)
            .before { RememberShuffle.chosen(capture("state")) }
        startPlayback.before { RememberShuffle.queueStarted() }
        queueChanged.after { RememberShuffle.queueChanged() }
    }
}
