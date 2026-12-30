// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.layout

import app.reseam.patch.Type
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.youtube.YouTubePatchStrings
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.patches.youtube.internal.ClientContextEndpoint
import app.reseam.patches.youtube.internal.clientContextHook
import app.reseam.patches.youtube.internal.hookBrowseFormFactor
import app.reseam.patches.youtube.internal.overrideClientContextFormFactor
import app.reseam.patches.youtubecommon.MESSAGE_LITE
import app.reseam.youtube.misc.bindings.PlaybackInFeeds
import app.reseam.youtube.settings.FeedSettings
import app.reseam.youtube.settings.YouTubeStrings

private const val PHONE = 1

val playbackInFeedsOnTablets = patch(YouTubePatchStrings.playbackInFeedsOnTablets) {
    description(YouTubePatchStrings.playbackInFeedsOnTabletsDescription)
    compatibleWith(YOUTUBE)
    dependsOn(clientContextHook)
    settings(youTubeSettings, section(YouTubeSettingsPages.Feed, YouTubeStrings.sectionFeed, FeedSettings.playbackInFeedsOnTablets))

    execute {
        // The server lists YouTube's settings per kind of device. This one is all that tablets lack.
        overrideClientContextFormFactor(ClientContextEndpoint.SETTINGS, FeedSettings.playbackInFeedsOnTablets, PHONE)
        hookBrowseFormFactor(PlaybackInFeeds.homeFormFactor)
        gate(FeedSettings.playbackInFeedsOnTablets) {
            onlyPlaysInOneColumn.after { capture("onlyPlaysInOneColumn").assign(bool(false)) }
            portrait.after { capture("portrait").assign(bool(true)) }
        }
    }
}

private const val ACCESSIBILITY_LISTENER = "AccessibilityManager\$AccessibilityStateChangeListener"
private const val ONE_COLUMN_PROPERTY = "enable_imp_for_single_column_grid"

// Turns the part of a card that plays into a view, or into a plain picture where the feed has several columns.
private val playableCard = method("playable card") {
    strings(ONE_COLUMN_PROPERTY)
    hasParam(MESSAGE_LITE)
}

private val onlyPlaysInOneColumn = playableCard
    .point("one column property") { string(ONE_COLUMN_PROPERTY) }
    .next { invokeVirtual { name("containsKey") } }
    .next { resultOf(Type.Boolean) }
    .captureAs("onlyPlaysInOneColumn", Type.Boolean)

// Decides whether feeds play at all; in landscape they do not, which is how tablets are mostly held.
private val feedPlayback = klass("feed playback") {
    custom {
        interfaces.any { ACCESSIBILITY_LISTENER in it } &&
            fields.any { it.fieldType == "Ljava/lang/Boolean;" } &&
            methods.any { it.parameterTypes == listOf("Landroid/content/res/Configuration;") }
    }
}

private val portraitField = method("feed playback rotation") {
    inClass(feedPlayback)
    params("android.content.res.Configuration")
    returns(Type.Void)
}.point { opcode(Opcode.IPUT_BOOLEAN) }.field()

private val portrait = method("feed playback allowed") {
    inClass(feedPlayback)
    params()
    returns(Type.Boolean)
    accesses { type("java.lang.Boolean") }
}.point { opcode(Opcode.IGET_BOOLEAN); field { owner(portraitField.owner); name(portraitField.name) } }
    .captureAs("portrait", Type.Boolean)
