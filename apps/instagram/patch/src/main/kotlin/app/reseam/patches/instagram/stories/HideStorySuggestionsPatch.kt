// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.stories

import app.reseam.instagram.settings.StorySettings
import app.reseam.instagram.stories.bindings.StorySuggestions
import app.reseam.patch.Type
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.instagram.InstagramPatchStrings
import app.reseam.patches.instagram.core.INSTAGRAM
import app.reseam.patches.instagram.core.InstagramSettingsPages
import app.reseam.patches.instagram.core.instagramSettings
import app.reseam.patches.instagram.core.signatureCheck

val hideStorySuggestions = patch(InstagramPatchStrings.hideStorySuggestions) {
    description(InstagramPatchStrings.hideStorySuggestionsDescription)
    compatibleWith(INSTAGRAM)
    dependsOn(signatureCheck)
    settings(instagramSettings, section(InstagramSettingsPages.Stories, StorySettings.hideSuggestedUsers))

    execute {
        gate(StorySettings.hideSuggestedUsers) {
            midcardFetch.alwaysReturn()
            trayEligibility.before {
                whenTrue(StorySuggestions.isSuggested(param(0).field(reelType))) { returnFalse() }
            }
        }
    }
}

private val midcardFetch = method("midcardFetch") {
    strings("ReelStore.fetchClientInjectedMidcards")
    returns(Type.Void)
}

private val reelStore get() = klass(midcardFetch.owner)

private val trayReels = method("trayReels") {
    inClass(reelStore)
    params(Type.List)
    returns(Type.List)
}

// Every tray list, and so the viewer's paging, keeps only the reels this accepts.
private val trayEligibility = method("trayEligibility") {
    inClass(reelStore)
    calledBy(trayReels)
    returns(Type.Boolean)
}

private val reelTypes = klass("reelTypes") { strings("ReelType_unspecified") }

private val reelType = trayEligibility.point { field { type(reelTypes.descriptor) } }.field("reelType")
