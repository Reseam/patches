// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.misc

import app.reseam.patch.patch
import app.reseam.patches.youtube.YouTubePatchStrings
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtubecommon.shareStoriesToAnyInstagram

val shareToClonedInstagram = patch(YouTubePatchStrings.shareToClonedInstagram) {
    description(YouTubePatchStrings.shareToClonedInstagramDescription)
    compatibleWith(YOUTUBE)

    execute { shareStoriesToAnyInstagram() }
}
