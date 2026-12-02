// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.stories

import app.reseam.facebook.settings.FacebookStrings
import app.reseam.facebook.settings.StorySettings
import app.reseam.facebook.stories.bindings.StoryPlayback
import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.section
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FacebookSettingsPages
import app.reseam.patches.facebook.core.STORY_CARD
import app.reseam.patches.facebook.core.facebookSettings
import app.reseam.patches.facebook.core.signatureCheck

// Taps and swipes navigate on their own, so only a finished card's own advance stops here.
val disableStoryAutoAdvance = patch(FacebookPatchStrings.disableStoryAutoAdvance) {
    description(FacebookPatchStrings.disableStoryAutoAdvanceDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck)
    settings(facebookSettings, section(FacebookSettingsPages.Home, FacebookStrings.sectionStories, StorySettings.disableAutoAdvance, StorySettings.replayFinishedStory))

    execute {
        cardFinished.before {
            whenTrue(StoryPlayback.holdsFinishedCard()) {
                whenTrue(StoryPlayback.replaysFinishedCard()) {
                    val playback = call(playbackController, paramOfType(cardFinished.parameterTypes[1]).call(storyEnvironment))
                    playback.callInterface(cardReset.owner, cardReset.name, cardReset.proto, bool(true))
                }
                returnVoid()
            }
        }
    }
}

// Moves on to the next card or person once a card has played to its end.
private val cardFinished = method("cardFinished") {
    param(0, STORY_CARD)
    paramCount(2)
    returns(Type.Void)
    calls { name("getUploadState") }
}

// Facebook's own restart of a person's only card, which a replay reuses.
private val cardResetCall = cardFinished.point { invokeInterface { params(Type.Boolean); returns(Type.Void) } }

private val cardReset = cardResetCall.callee("cardReset")

private val playbackController = cardResetCall.previous { invokeStatic { } }.callee("playbackController")

private val storyEnvironment = cardResetCall.previous { invokeVirtual { params() } }.callee("storyEnvironment")
