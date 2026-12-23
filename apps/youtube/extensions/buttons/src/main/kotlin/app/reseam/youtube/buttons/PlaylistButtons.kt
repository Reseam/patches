// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("PlaylistButtons")

package app.reseam.youtube.buttons

import android.view.View
import app.reseam.bundle.identifier
import app.reseam.runtime.Export
import app.reseam.runtime.ToggleValue
import app.reseam.youtube.controls.PlayerControlButton
import app.reseam.youtube.controls.playerControlButton
import app.reseam.youtube.settings.PlayerSettings
import app.reseam.youtube.settings.YouTubeStrings
import app.reseam.youtube.video.Playlists

@Export
fun initializeReverse(root: View) =
    playlistButton(
        root,
        "reseam_playlist_reverse",
        PlayerSettings.playPlaylistsInReverseButton,
        PlayerSettings.playPlaylistsInReverse,
        YouTubeStrings.playPlaylistsInReverse,
    )

@Export
fun initializeAutoplay(root: View) =
    playlistButton(
        root,
        "reseam_playlist_autoplay",
        PlayerSettings.disableAutoplayInPlaylistsButton,
        PlayerSettings.disableAutoplayInPlaylists,
        YouTubeStrings.disableAutoplayInPlaylists,
    )

/** Shows [name]'s button for playlists; it switches [setting] and is drawn as `<name>_on` or `<name>_off`. */
private fun playlistButton(root: View, name: String, shown: ToggleValue, setting: ToggleValue, title: String) {
    var button: PlayerControlButton? = null
    fun showState() {
        button?.setIcon(root.context.identifier(if (setting.value) "${name}_on" else "${name}_off", "drawable"))
        button?.setSelected(setting.value)
    }
    button = playerControlButton(
        root,
        "${name}_button",
        description = title,
        enabled = { shown.value && Playlists.isPlaying },
    ) {
        setting.value = !setting.value
        showState()
    }
    showState()
}
