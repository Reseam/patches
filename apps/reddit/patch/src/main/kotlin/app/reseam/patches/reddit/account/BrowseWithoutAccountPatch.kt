// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.reddit.account

import app.reseam.patch.Type
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.reddit.RedditPatchStrings
import app.reseam.patches.reddit.core.REDDIT
import app.reseam.patches.reddit.core.redditSettings
import app.reseam.reddit.settings.RedditSettings
import app.reseam.reddit.settings.RedditStrings

val browseWithoutAccount = patch(RedditPatchStrings.browseWithoutAccount) {
    description(RedditPatchStrings.browseWithoutAccountDescription)
    compatibleWith(REDDIT)
    settings(redditSettings, section(RedditStrings.sectionAccount, RedditSettings.browseWithoutAccount))

    execute {
        // Without an account, Reddit opens its welcome screen while a login is forced or until it has shown the screen once.
        gate(RedditSettings.browseWithoutAccount) {
            isLoginForced.alwaysReturn(false)
            hasSeenWelcome.alwaysReturn(true)
        }
    }
}

private val isLoginForced = method("isLoginForced") {
    calls(klass("com.reddit.auth.login.forcelogin.RedditForceLoginGate\$isLoginForced\$1\$job\$1").method("<init>"))
    returns(Type.Boolean)
}

private val hasSeenWelcome = method("hasSeenWelcome") {
    inClass(klass("introductionFlags") { strings("isIntroductionSeen", "hasAutologinBudgetExceeded") })
    params()
    returns(Type.Boolean)
}
