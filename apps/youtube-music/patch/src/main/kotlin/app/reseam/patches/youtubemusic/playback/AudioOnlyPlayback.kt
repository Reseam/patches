// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubemusic.playback

import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.classTarget
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.youtubecommon.parseProtobuf
import app.reseam.patches.youtubecommon.protobufBytes
import app.reseam.patches.youtubecommon.videoIdGetter
import app.reseam.patches.youtubemusic.YouTubeMusicPatchStrings
import app.reseam.patches.youtubemusic.core.YOUTUBE_MUSIC
import app.reseam.patches.youtubemusic.core.YouTubeMusicSettingsPages
import app.reseam.patches.youtubemusic.core.youTubeMusicSettings
import app.reseam.youtubemusic.playback.bindings.AlbumSongs
import app.reseam.youtubemusic.settings.YouTubeMusicSettings
import app.reseam.youtubemusic.settings.YouTubeMusicStrings

val audioOnlyPlayback = patch(YouTubeMusicPatchStrings.audioOnlyPlayback) {
    description(YouTubeMusicPatchStrings.audioOnlyPlaybackDescription)
    compatibleWith(YOUTUBE_MUSIC)
    settings(youTubeMusicSettings, section(YouTubeMusicSettingsPages.Playback, YouTubeMusicStrings.sectionAudio, YouTubeMusicSettings.audioOnlyPlayback))

    execute {
        gate(YouTubeMusicSettings.audioOnlyPlayback) {
            audioOnlyAllowed.alwaysReturn(true)
            // The app takes an album's Play button for an album start, not a tap on one of its tracks.
            albumStart.after {
                whenNotNull(capture("command")) {
                    whenTrue(AlbumSongs.startsInAlbum(protobufBytes(capture("command")))) { capture("album").assign(bool(true)) }
                }
            }
            watchNextModelInit.before {
                whenTrue(AlbumSongs.canLookUp()) {
                    val songs = AlbumSongs.withSongs(protobufBytes(param(0)))
                    whenNotNull(songs) { param(0).assign(parseProtobuf(watchNextResponse, "watch next response", songs)) }
                }
            }
            // A music video can still report that it loaded after its song took over, and its picture would stay.
            awaitsCover.after {
                val response = param(0).cast(loadedResponse.owner).field(loadedResponse)
                whenNotNull(response) {
                    whenTrue(AlbumSongs.isReplaced(response.call(videoIdGetter))) { capture("awaitsCover").assign(bool(false)) }
                }
            }
        }
    }
}

// Whether the account may play audio only. Data saving sets the visibility of its "Don't play
// music videos" row from it, right after loading the row's key.
private val audioOnlyAllowed = klass("com.google.android.apps.youtube.music.settings.fragment.DataSavingSettingsFragment")
    .method("onCreatePreferences")
    .point("dontPlayVideoRow") { string("pref_key_dont_play_video") }
    .next { invokeVirtual { params(); returns(Type.Boolean) } }
    .callee("audioOnlyAllowed")

// Picks whether a new queue plays songs or music videos.
private val playbackMode = method("playback mode") {
    strings("pref_key_dont_play_video")
    calls(audioOnlyAllowed)
    params(Type.Object)
    returns(Type.Void)
}

private val albumStart = playbackMode.point("album start") { calls(audioOnlyAllowed) }
    .previous { invokeStatic { paramCount(1); returns(Type.Boolean) } }
    .captureArgumentAs("command", 0)
    .next { resultOf(Type.Boolean) }
    .captureAs("album", Type.Boolean)

private val setPlayerCover = method("player cover setter") {
    paramCount(1)
    returns(Type.Void)
    accesses { owner("android.util.DisplayMetrics"); name("widthPixels") }
    calls { params("android.graphics.Bitmap"); returns(Type.Void) }
}

private val playerCoverEvents = method("player cover events") {
    params(Type.Object)
    returns(Type.Void)
    calls(setPlayerCover)
}

// The player takes its cover from the first response that loads after a new video starts.
private val coverFromResponse = playerCoverEvents.point("player cover from a response") { calls(setPlayerCover) }

private val loadedResponse = coverFromResponse.previous { field { type(videoIdGetter.owner) } }.field("loaded response")

private val awaitsCover = coverFromResponse.previous { field { owner(setPlayerCover.owner); type(Type.Boolean) } }
    .captureAs("awaitsCover", Type.Boolean)

private val storeWatchNext = method("store watch next response") { strings("Error inserting watch next response") }

private val watchNextModelInit = classTarget("watch next model") {
    bytecode.findClass(storeWatchNext.parameterTypes.last()) ?: error("The watch next model class is missing")
}.method("<init>") { paramCount(1) }

private val watchNextResponse = classTarget("watch next response") {
    bytecode.findClass(watchNextModelInit.parameterTypes.single()) ?: error("The watch next response class is missing")
}
