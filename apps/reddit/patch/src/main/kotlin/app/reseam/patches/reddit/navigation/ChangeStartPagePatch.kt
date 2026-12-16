// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.reddit.navigation

import app.reseam.patch.after
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.reddit.RedditPatchStrings
import app.reseam.patches.reddit.core.REDDIT
import app.reseam.patches.reddit.core.mainActivityOnCreate
import app.reseam.patches.reddit.core.redditSettings
import app.reseam.reddit.settings.RedditSettings
import app.reseam.reddit.settings.RedditStrings
import app.reseam.reddit.start.bindings.StartPage

val changeStartPage = patch(RedditPatchStrings.changeStartPage) {
    description(RedditPatchStrings.changeStartPageDescription)
    compatibleWith(REDDIT)
    settings(redditSettings, section(RedditStrings.sectionNavigation, RedditSettings.startPage))

    execute {
        mainActivityOnCreate.after { StartPage.open(thisObject, param(0)) }
    }
}
