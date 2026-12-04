// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.baconreader

import app.reseam.patch.alwaysReturn
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch

val disableAppRatePrompt = patch(BaconReaderPatchStrings.disableAppRatePrompt) {
    description(BaconReaderPatchStrings.disableAppRatePromptDescription)
    compatibleWith(BACONREADER)

    execute {
        showRatingPrompt.alwaysReturn()
    }
}

private val showRatingPrompt = klass("com.onelouder.baconreader.review.ReviewLegacyImpl").method("showReview")
