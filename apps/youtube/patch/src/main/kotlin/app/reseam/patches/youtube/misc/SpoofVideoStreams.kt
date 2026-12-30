// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.misc

import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.youtube.YouTubePatchStrings
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.mainActivityOnCreate
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.patches.youtube.internal.ClientContextEndpoint
import app.reseam.patches.youtube.internal.clientContextHook
import app.reseam.patches.youtube.internal.hookBackgroundPlayVideoId
import app.reseam.patches.youtube.internal.hookClientContextOsName
import app.reseam.patches.youtube.internal.hookVideoId
import app.reseam.patches.youtube.internal.playerResponseHook
import app.reseam.patches.youtube.internal.playerTypeHook
import app.reseam.patches.youtube.internal.registerPlayerResponseVideoIdHook
import app.reseam.patches.youtube.internal.videoIdHook
import app.reseam.patches.youtubespoof.spoofStreams
import app.reseam.youtube.player.bindings.InlinePlayback
import app.reseam.youtube.settings.YouTubeStrings
import app.reseam.youtube.spoof.bindings.SpoofVideoStreams
import app.reseam.youtubespoof.settings.SpoofSettings

val spoofVideoStreams = patch(YouTubePatchStrings.spoofVideoStreams) {
    description(YouTubePatchStrings.spoofVideoStreamsDescription)
    compatibleWith(YOUTUBE)
    dependsOn(videoIdHook, clientContextHook, playerResponseHook, playerTypeHook)
    settings(
        youTubeSettings,
        section(
            YouTubeSettingsPages.Advanced,
            YouTubeStrings.sectionStreamCompatibility,
            SpoofSettings.spoofVideoStreams,
            SpoofSettings.spoofVideoStreamsClient,
            SpoofSettings.spoofVideoStreamsStatsForNerds,
        ),
    )

    execute {
        spoofStreams(mainActivityOnCreate)
        registerPlayerResponseVideoIdHook(SpoofVideoStreams.prefetchStreams)
        // Spoofed streams start later, long enough for Home's inline preview to reclaim the player of an opened video.
        inlinePlaybackControllers().forEach { controller ->
            inlinePlaybackTransition(controller).before { whenFalse(InlinePlayback.mayStart(param(0))) { returnVoid() } }
        }

        // The active video selects the client shown in stats for nerds.
        hookVideoId(SpoofVideoStreams.onVideoChanged)
        hookBackgroundPlayVideoId(SpoofVideoStreams.onVideoChanged)
        nerdsStatsVideoFormatBuilder.after {
            result.assign(SpoofVideoStreams.appendSpoofedClient(result))
        }

        hookClientContextOsName(ClientContextEndpoint.BROWSE, SpoofVideoStreams.rewriteClientContextOsName)
        hookClientContextOsName(ClientContextEndpoint.SEARCH, SpoofVideoStreams.rewriteClientContextOsName)
        hookClientContextOsName(ClientContextEndpoint.REEL, SpoofVideoStreams.rewriteClientContextOsName)
    }
}

private val nerdsStatsVideoFormatBuilder = method("stats for nerds video format builder") {
    flags(AccessFlags.PUBLIC or AccessFlags.STATIC)
    paramCount(1)
    returns(Type.String)
    strings("codecs=\"", " otf")
}

private val INLINE_PLAYBACK_CONTROLLERS = listOf(
    "com.google.android.apps.youtube.app.common.ui.inline.InlinePlaybackLifecycleController",
    "com.google.android.apps.youtube.app.common.ui.inline.DefaultInlinePlaybackLifecycleController",
)

private val inlinePlaybackControllerV2 = methods("inline playback controller v2") {
    strings("InlinePlaybackLifecycleControllerV2.kt")
}

private fun PatchRuntime.inlinePlaybackControllers(): List<String> =
    INLINE_PLAYBACK_CONTROLLERS.mapNotNull { bytecode.findClass(it)?.descriptor } +
        inlinePlaybackControllerV2.all.map { it.owner }.distinct()

// Moves a feed's inline preview to a state, PLAYING among them, once the controller's check allows the move.
private fun inlinePlaybackTransition(controller: String) = method("inline playback transition $controller") {
    inClass(klass(controller))
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    paramCount(2)
    param(0, Type.Int)
    returns(Type.Void)
    calls { owner(controller); paramCount(2); returns(Type.Boolean) }
}
