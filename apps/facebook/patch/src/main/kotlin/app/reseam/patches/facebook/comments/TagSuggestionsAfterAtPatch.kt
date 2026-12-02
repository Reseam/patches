// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.comments

import app.reseam.facebook.comments.bindings.Mentions
import app.reseam.facebook.settings.FacebookStrings
import app.reseam.facebook.settings.WritingSettings
import app.reseam.patch.before
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FacebookSettingsPages
import app.reseam.patches.facebook.core.facebookSettings
import app.reseam.patches.facebook.core.signatureCheck

val tagSuggestionsAfterAt = patch(FacebookPatchStrings.tagSuggestionsAfterAt) {
    description(FacebookPatchStrings.tagSuggestionsAfterAtDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck)
    settings(facebookSettings, section(FacebookSettingsPages.Sharing, FacebookStrings.sectionWriting, WritingSettings.tagSuggestionsAfterAt))

    execute {
        implicitMentions.before {
            whenFalse(Mentions.suggests(param(0))) { returnVoid() }
        }
    }
}

// Suggests people to tag from ordinary words while you type.
private val implicitMentions = method("implicitMentions") {
    name("performFiltering")
    strings("mentionsTokenUtils")
}

