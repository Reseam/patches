// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubemusic.layout

import app.reseam.patch.before
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.youtubemusic.YouTubeMusicPatchStrings
import app.reseam.patches.youtubemusic.core.YOUTUBE_MUSIC
import app.reseam.patches.youtubemusic.core.YouTubeMusicSettingsPages
import app.reseam.patches.youtubemusic.core.rewriteWatchNext
import app.reseam.patches.youtubemusic.core.watchNextModelInit
import app.reseam.patches.youtubemusic.core.youTubeMusicSettings
import app.reseam.youtubemusic.dislikes.bindings.Dislikes
import app.reseam.youtubemusic.settings.YouTubeMusicSettings
import app.reseam.youtubemusic.settings.YouTubeMusicStrings

val showDislikes = patch(YouTubeMusicPatchStrings.showDislikes) {
    description(YouTubeMusicPatchStrings.showDislikesDescription)
    compatibleWith(YOUTUBE_MUSIC)
    settings(youTubeMusicSettings, section(YouTubeMusicSettingsPages.Player, YouTubeMusicStrings.sectionActionButtons, YouTubeMusicSettings.showDislikes))

    execute {
        watchNextModelInit.before {
            whenTrue(Dislikes.isEnabled()) { rewriteWatchNext(Dislikes.withDislikes) }
        }
    }
}
