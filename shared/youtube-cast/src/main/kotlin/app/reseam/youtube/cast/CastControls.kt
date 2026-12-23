// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.cast

import app.reseam.runtime.ui.Icons
import app.reseam.runtime.ui.Ui
import app.reseam.youtubecast.settings.CastStrings
import kotlin.math.roundToInt

private const val VOLUME_STEPS = 20

internal class CastControls(ui: Ui, device: CastDevice, onStop: () -> Unit) {
    private var changing = false
    private val volume =
        ui.slider(VOLUME_STEPS).apply {
            contentDescription = CastStrings.castVolume
            setOnChangeListener { _, position, settled ->
                changing = !settled
                Casting.setVolume(position / VOLUME_STEPS.toFloat())
            }
        }

    val row = ui.listItem(device.name).icon(if (device.hasScreen) DeviceIcons.tv else DeviceIcons.speaker).below(volume)
    val stop = ui.tonalButton(CastStrings.castStop, Icons.CLOSE) { onStop() }

    init {
        update()
    }

    fun update() {
        row.supporting(
            when (checkNotNull(Casting.state)) {
                Follower.State.EMPTY -> CastStrings.castEmpty
                Follower.State.LOADING -> CastStrings.castLoading
                Follower.State.PLAYING -> CastStrings.castPlaying
                Follower.State.PAUSED -> CastStrings.castPaused
                Follower.State.ON_PHONE -> CastStrings.castOnPhone
            }
        )
        val level = Casting.volume
        volume.isEnabled = level != null
        if (level != null && !changing) volume.setPosition((level * VOLUME_STEPS).roundToInt())
    }
}
