// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.feed

import app.reseam.facebook.feed.bindings.PostText
import app.reseam.facebook.settings.FacebookStrings
import app.reseam.facebook.settings.PostSettings
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.section
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FacebookSettingsPages
import app.reseam.patches.facebook.core.facebookSettings
import app.reseam.patches.facebook.core.signatureCheck

val showPostDates = patch(FacebookPatchStrings.showPostDates) {
    description(FacebookPatchStrings.showPostDatesDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck)
    settings(facebookSettings, section(FacebookSettingsPages.Home, FacebookStrings.sectionPosts, PostSettings.showDates, PostSettings.hideSong, PostSettings.boldTime))

    execute {
        subtitleCycling.captureAs("cycling").after { capture("cycling").assign(PostText.keepsCycling(capture("cycling"))) }
        songLookup.before { whenTrue(PostText.hidesSong()) { returnNull() } }
        postTime.after { capture("time").assign(PostText.time(capture("time"))) }
    }
}

// The line under a poster's name can rotate through other details instead of the time.
private val subtitleCycling = method("postSubtitle") { strings("in_cycling_experiment_check") }
    .point { invokeVirtual { owner("java.lang.Boolean"); name("booleanValue") } }
    .next { resultOf(Type.Boolean) }

private const val SONG_PIECE = "com.facebook.feed.plugins.header.subtitle.impl.storyattribution.StoryAttributionPlugin"

// The song piece's text and its needed check both look the song up here; with none, the piece is left out.
private val songLookup = method("songText") {
    inClass(klass(SONG_PIECE))
    returns(Type.CharSequence)
}.point { invokeStatic { owner(SONG_PIECE); paramCount(1) } }
    .callee("songLookup")

// Every subtitle plugin's text comes out of one switch; the time is the field read before its null check.
// A post's time piece of the subtitle: its formatted text, the feed type and the time line itself.
private val timeInfo = klass("timeInfo") {
    hasInstanceField("android.text.SpannableString")
    hasInstanceField("com.facebook.api.feedtype.FeedType")
    hasInstanceField(Type.CharSequence)
}

private val postTime = method("postSubtitleText") {
    paramCount(2)
    returns(Type.CharSequence)
    accesses { owner(timeInfo.descriptor); type(Type.CharSequence) }
}.point { field { owner(timeInfo.descriptor); type(Type.CharSequence) } }
    .captureAs("time")

