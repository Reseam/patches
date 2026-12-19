// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.stories

import app.reseam.instagram.settings.StorySettings
import app.reseam.patch.Type
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.instagram.InstagramPatchStrings
import app.reseam.patches.instagram.core.INSTAGRAM
import app.reseam.patches.instagram.core.InstagramSettingsPages
import app.reseam.patches.instagram.core.REEL_ITEM
import app.reseam.patches.instagram.core.instagramSettings
import app.reseam.patches.instagram.core.signatureCheck

val disableStoryAutoAdvance = patch(InstagramPatchStrings.disableStoryAutoAdvance) {
    description(InstagramPatchStrings.disableStoryAutoAdvanceDescription)
    compatibleWith(INSTAGRAM)
    dependsOn(signatureCheck)
    settings(instagramSettings, section(InstagramSettingsPages.Stories, StorySettings.disableAutoAdvance))

    execute {
        gate(StorySettings.disableAutoAdvance) {
            storyItemFinished.alwaysReturn()
        }
    }
}

private val storyViewer = klass("instagram.features.stories.fragment.ReelViewerFragment")

private val advanceStory = method("advanceStory") {
    inClass(storyViewer)
    strings("userSession", "comment")
    params(REEL_ITEM)
    returns(Type.Void)
}

// The photo timer and video completion both report a finished item through this method.
private val storyItemFinished = method("storyItemFinished") {
    inClass(storyViewer)
    calls(advanceStory)
    params(Type.Object)
    returns(Type.Void)
}
