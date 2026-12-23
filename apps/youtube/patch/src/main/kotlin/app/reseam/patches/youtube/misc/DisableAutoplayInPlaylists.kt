// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.misc

import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.enumConstant
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.youtube.YouTubePatchStrings
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.patches.youtube.internal.playerControls
import app.reseam.patches.youtube.internal.playlistHook
import app.reseam.patches.youtube.internal.registerPlayerControlIcon
import app.reseam.patches.youtube.internal.registerPlayerControlInitializer
import app.reseam.patches.youtube.internal.registerPlayerControlLayout
import app.reseam.youtube.buttons.bindings.PlaylistButtons
import app.reseam.youtube.settings.PlayerSettings
import app.reseam.youtube.settings.YouTubeStrings

// The playback sequencer's own enum shares these names and adds START and RETRY.
internal val navigationDirection = klass("navigation direction") {
    strings("NEXT", "PREVIOUS", "AUTOPLAY", "AUTONAV", "JUMP", "INSERT")
    custom { staticFields.count { it.fieldType == descriptor } == 6 }
}

internal val autoplayDirection = navigationDirection.enumConstant("AUTOPLAY")

/** How a playlist or queue answers whether it can move in a direction. */
internal val listNavigationAvailability = method("list navigation availability") {
    returns(Type.Int)
    paramCount(1)
    accesses { owner(autoplayDirection.owner); name(autoplayDirection.name) }
}

// 1 is what a list answers when it has no item in that direction.
private const val UNAVAILABLE = 1

val disableAutoplayInPlaylists = patch(YouTubePatchStrings.disableAutoplayInPlaylists) {
    description(YouTubePatchStrings.disableAutoplayInPlaylistsDescription)
    compatibleWith(YOUTUBE)
    dependsOn(youTubeSettings, playlistHook, playerControls)
    settings(youTubeSettings, section(YouTubeSettingsPages.Player, YouTubeStrings.sectionPlayer, PlayerSettings.disableAutoplayInPlaylists, PlayerSettings.disableAutoplayInPlaylistsButton))

    execute {
        resources.addId("reseam_playlist_autoplay_button")
        registerPlayerControlIcon("reseam_playlist_autoplay_off", "/buttons/reseam_playlist_autoplay_off.xml",
            "/buttons/bold/reseam_playlist_autoplay_off.xml")
        registerPlayerControlIcon("reseam_playlist_autoplay_on", "/buttons/reseam_playlist_autoplay_on.xml",
            "/buttons/bold/reseam_playlist_autoplay_on.xml")
        registerPlayerControlLayout("/buttons/playlist_autoplay.xml", "/buttons/bold/playlist_autoplay.xml",
            "reseam_playlist_autoplay_button", position = 10)
        registerPlayerControlInitializer(PlaylistButtons.initializeAutoplay)

        gate(PlayerSettings.disableAutoplayInPlaylists) {
            listNavigationAvailability.before {
                whenEqual(param(0).fieldOfType(navigationDirection.descriptor), staticField(autoplayDirection)) {
                    returnValue(int(UNAVAILABLE))
                }
            }
        }
    }
}
