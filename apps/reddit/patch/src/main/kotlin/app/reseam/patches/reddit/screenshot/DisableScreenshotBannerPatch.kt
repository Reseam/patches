// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.reddit.screenshot

import app.reseam.patch.Type
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.reddit.RedditPatchStrings
import app.reseam.patches.reddit.core.REDDIT
import app.reseam.reddit.settings.RedditSettings
import app.reseam.patches.reddit.core.redditSettings
import app.reseam.reddit.settings.RedditStrings

val disableScreenshotBanner = patch(RedditPatchStrings.disableScreenshotBanner) {
    description(RedditPatchStrings.disableScreenshotBannerDescription)
    compatibleWith(REDDIT)
    settings(redditSettings, section(RedditStrings.sectionSharing, RedditSettings.disableScreenshotBanner))

    execute {
        gate(RedditSettings.disableScreenshotBanner) { listenForScreenshots.alwaysReturn() }
    }
}

private val listenForScreenshots = method("listenForScreenshots") {
    calls(klass("com.reddit.sharing.screenshot.RedditScreenshotTriggerSharingListener\$listenForScreenshotTrigger\$1").method("<init>"))
    returns(Type.Void)
}
