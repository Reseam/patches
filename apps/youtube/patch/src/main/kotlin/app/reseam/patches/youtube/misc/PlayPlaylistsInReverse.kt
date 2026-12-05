// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.misc

import app.reseam.patch.enumConstant
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.youtube.YouTubePatchStrings
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.youtube.settings.PlayerSettings
import app.reseam.youtube.settings.YouTubeStrings

val playPlaylistsInReverse = patch(YouTubePatchStrings.playPlaylistsInReverse) {
    description(YouTubePatchStrings.playPlaylistsInReverseDescription)
    compatibleWith(YOUTUBE)
    settings(youTubeSettings, section(YouTubeSettingsPages.Player, YouTubeStrings.sectionPlayer, PlayerSettings.playPlaylistsInReverse))

    execute {
        val previousDirection = navigationDirection.enumConstant("PREVIOUS")
        gate(PlayerSettings.playPlaylistsInReverse) {
            listItemDirection.after {
                whenEqual(capture("direction"), staticField(autoplayDirection)) {
                    capture("direction").assign(staticField(previousDirection))
                }
            }
        }
    }
}

// The item a list moves to in a direction; asking whether one exists and moving both go through it.
private val listItemForDirection = listNavigationAvailability
    .point { invokeVirtual { params(listNavigationAvailability.parameterTypes.single()) } }
    .callee("list item for direction")

private val listItemDirection = listItemForDirection
    .point { field { type(navigationDirection.descriptor) } }
    .captureAs("direction")
