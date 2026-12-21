// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-FileCopyrightText: 2026 ReVanced contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package app.reseam.patches.youtube.video

import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.method
import app.reseam.patch.methodTarget
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.youtube.YouTubePatchStrings
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.patches.youtube.internal.booleanFeatureReads
import app.reseam.patches.youtube.internal.playerTypeHook
import app.reseam.patches.youtubecommon.playableInBackground
import app.reseam.youtube.settings.VideoSettings
import app.reseam.youtube.video.bindings.BackgroundPlayback
import app.reseam.youtube.settings.YouTubeStrings

private val backgroundPlaybackManagerShorts = method("Shorts background playback policy") {
    literals(151635310L)
    paramCount(1)
    returns(Type.Boolean)
    opcode(Opcode.IGET_BOOLEAN)
}

// The miniplayer renderer extension carries the kids playback policy and its command.
private val miniplayerRenderer = method("miniplayer renderer extension") {
    name("<clinit>")
    literals(207720144L)
}.point {
    invokeStatic { name("newSingularGeneratedExtension") }
}.writer(1).field()

// The policy is the one method that takes the renderer.
private val kidsPlaybackPolicy = method("kids background playback policy") {
    accesses { owner(miniplayerRenderer.type) }
    hasParam(miniplayerRenderer.type)
    param(0, Type.Int)
    returns(Type.Void)
}

val removeBackgroundPlaybackRestrictions = patch(YouTubePatchStrings.removeBackgroundPlaybackRestrictions) {
    description(YouTubePatchStrings.removeBackgroundPlaybackRestrictionsDescription)
    compatibleWith(YOUTUBE)
    dependsOn(playerTypeHook)
    settings(
        youTubeSettings,
        section(YouTubeSettingsPages.Video, YouTubeStrings.sectionBackgroundPlayback, VideoSettings.removeBackgroundPlaybackRestrictions, VideoSettings.allowShortsBackgroundPlayback),
    )

    execute {
        val categoryId = resources.id("string", "pref_background_and_offline_category")?.toLong()
            ?: error("string/pref_background_and_offline_category is missing")
        val categoryTitles = methods("background playback settings category") { literals(categoryId) }
        // The category is titled from two checks, downloads and then background play; only the
        // second decides whether the Downloads page offers the background play setting.
        val settingsBoolean = methodTarget("background setting boolean method") {
            categoryTitles.all.flatMap { title ->
                methods("background setting check in ${title.descriptor}") {
                    calledBy(title)
                    params()
                    returns(Type.Boolean)
                    calls { params(Type.List, "java.lang.Class"); returns(Type.Boolean) }
                }.all
            }.map { it.method }.distinct().single()
        }

        gate(VideoSettings.removeBackgroundPlaybackRestrictions) {
            playableInBackground.after { result.assign(BackgroundPlayback.isAllowed()) }
        }
        // YouTube also asks this while a regular video plays over an unclosed Short.
        gate(VideoSettings.removeBackgroundPlaybackRestrictions) {
            backgroundPlaybackManagerShorts.after { result.assign(BackgroundPlayback.isAllowed()) }
        }
        gate(VideoSettings.removeBackgroundPlaybackRestrictions) {
            settingsBoolean.alwaysReturn(true)
        }
        // ReVanced also forces feature 45698813 off here, for background playback of some video
        // types. Up to 21.40 that flag selects the player-type enum the control overlay is built
        // from, so forcing it off leaves the player with no controls and no seekbar at all.
        booleanFeatureReads(45415425L).forEach { site ->
            gate(VideoSettings.removeBackgroundPlaybackRestrictions) {
                site.next { resultOf(Type.Boolean) }.captureAs("enabled", Type.Boolean)
                    .after { capture("enabled").assign(bool(true)) }
            }
        }
        gate(VideoSettings.removeBackgroundPlaybackRestrictions) {
            kidsPlaybackPolicy.alwaysReturn()
        }
    }
}
