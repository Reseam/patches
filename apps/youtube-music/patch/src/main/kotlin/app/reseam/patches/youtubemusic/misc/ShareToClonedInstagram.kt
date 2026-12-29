// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubemusic.misc

import app.reseam.patch.patch
import app.reseam.patches.youtubemusic.YouTubeMusicPatchStrings
import app.reseam.patches.youtubemusic.core.YOUTUBE_MUSIC
import app.reseam.patches.youtubecommon.shareStoriesToAnyInstagram

val shareToClonedInstagram = patch(YouTubeMusicPatchStrings.shareToClonedInstagram) {
    description(YouTubeMusicPatchStrings.shareToClonedInstagramDescription)
    compatibleWith(YOUTUBE_MUSIC)

    execute { shareStoriesToAnyInstagram() }
}
