// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.layout

import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.youtube.YouTubePatchStrings
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.patches.youtube.internal.commandClass
import app.reseam.patches.youtube.internal.commandRouter
import app.reseam.patches.youtube.internal.overrideBooleanFeature
import app.reseam.patches.youtube.internal.playerTypeHook
import app.reseam.patches.youtube.internal.videoIdHook
import app.reseam.patches.youtube.internal.videoInformationHook
import app.reseam.patches.youtube.internal.watchPageHook
import app.reseam.patches.youtubecommon.playerTimeMethod
import app.reseam.patches.youtubecommon.protobufBytes
import app.reseam.patches.youtubespoof.afterVideoDetails
import app.reseam.youtube.miniplayer.bindings.ContinueWatching
import app.reseam.youtube.settings.PlayerSettings
import app.reseam.youtube.settings.YouTubeStrings

val continueWatching = patch(YouTubePatchStrings.continueWatching) {
    description(YouTubePatchStrings.continueWatchingDescription)
    compatibleWith(YOUTUBE)
    dependsOn(commandRouter, playerTypeHook, videoInformationHook, videoIdHook, watchPageHook)
    settings(youTubeSettings, section(YouTubeSettingsPages.Player, YouTubeStrings.sectionMiniplayer, PlayerSettings.continueWatching))

    execute {
        showMiniplayer.before { whenTrue(ContinueWatching.onShowMiniplayer(protobufBytes(param(0)))) { returnVoid() } }
        overrideBooleanFeature(SKIP_CLOSED_VIDEO, ContinueWatching.skipsClosedVideo)
        afterVideoDetails { details ->
            whenTrue(ContinueWatching.wantsVideoDetails()) { ContinueWatching.onVideoDetails(protobufBytes(details)) }
        }
        playerTimeMethod.before { ContinueWatching.onProgress(param(0)) }
        launchIntent.after { ContinueWatching.onLaunch(param(0)) }
    }
}

private const val SKIP_CLOSED_VIDEO = 45401122L

// Runs the server's command to show a video in the miniplayer, playing or paused.
private val showMiniplayer = method("show miniplayer") {
    inClass(klass(method("start in miniplayer") {
        strings("start_watch_minimized", "PLAYBACK_START_DESCRIPTOR_MUTATOR")
        paramCount(5)
    }.owner))
    params(commandClass.descriptor, "java.util.Map")
    returns(Type.Void)
}
