// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubemusic.layout

import app.reseam.patch.Type
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.youtubemusic.YouTubeMusicPatchStrings
import app.reseam.patches.youtubemusic.core.YOUTUBE_MUSIC
import app.reseam.youtubemusic.settings.YouTubeMusicSettings
import app.reseam.patches.youtubemusic.core.YouTubeMusicSettingsPages
import app.reseam.patches.youtubemusic.core.startPlayback
import app.reseam.patches.youtubemusic.core.youTubeMusicSettings
import app.reseam.youtubemusic.settings.YouTubeMusicStrings

val startMinimized = patch(YouTubeMusicPatchStrings.startMinimized) {
    description(YouTubeMusicPatchStrings.startMinimizedDescription)
    compatibleWith(YOUTUBE_MUSIC)
    settings(youTubeMusicSettings, section(YouTubeMusicSettingsPages.Player, YouTubeMusicStrings.sectionMiniplayer, YouTubeMusicSettings.startMinimized))

    execute {
        gate(YouTubeMusicSettings.startMinimized) {
            startsMinimized.after { capture("minimized").assign(bool(true)) }
        }
    }
}

// Whether to stay minimized comes from the request, or from the playback descriptor when the
// request does not say; it is the first Boolean the method unboxes.
private val startsMinimized = startPlayback.point("startMinimized") { invokeVirtual { owner("java.lang.Boolean"); name("booleanValue") } }
    .next { resultOf(Type.Boolean) }
    .captureAs("minimized", Type.Boolean)
