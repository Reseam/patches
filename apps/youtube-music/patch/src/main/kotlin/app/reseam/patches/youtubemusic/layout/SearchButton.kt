// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubemusic.layout

import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.youtubemusic.YouTubeMusicPatchStrings
import app.reseam.patches.youtubemusic.core.YOUTUBE_MUSIC
import app.reseam.patches.youtubemusic.core.YouTubeMusicSettingsPages
import app.reseam.patches.youtubemusic.core.youTubeMusicSettings
import app.reseam.youtubemusic.layout.bindings.ToolbarButtons
import app.reseam.youtubemusic.settings.YouTubeMusicSettings
import app.reseam.youtubemusic.settings.YouTubeMusicStrings

val searchButton = patch(YouTubeMusicPatchStrings.searchButton) {
    description(YouTubeMusicPatchStrings.searchButtonDescription)
    compatibleWith(YOUTUBE_MUSIC)
    settings(youTubeMusicSettings, section(YouTubeMusicSettingsPages.Interface, YouTubeMusicStrings.sectionButtons, YouTubeMusicSettings.searchButton))

    execute {
        gate(YouTubeMusicSettings.searchButton) { hideForSearchTab.alwaysReturn() }
        bytecode.redirectCalls("android.view.Menu", "removeGroup", ToolbarButtons.removeGroup)
    }
}

private val hideForSearchTab = method("searchTabVisibilityChangeEventHandler") { name("searchTabVisibilityChangeEventHandler") }
