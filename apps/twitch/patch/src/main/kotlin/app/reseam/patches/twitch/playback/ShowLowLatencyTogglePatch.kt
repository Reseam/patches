// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.twitch.playback

import app.reseam.patch.function
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.twitch.TwitchPatchStrings
import app.reseam.patches.twitch.core.TWITCH
import app.reseam.patches.twitch.core.TwitchSettingsPages
import app.reseam.patches.twitch.core.twitchSettings
import app.reseam.twitch.bindings.TheatreLowLatency
import app.reseam.twitch.settings.PlaybackSettings
import app.reseam.twitch.settings.TwitchStrings

val showLowLatencyToggle = patch(TwitchPatchStrings.showLowLatencyToggle) {
    description(TwitchPatchStrings.showLowLatencyToggleDescription)
    compatibleWith(TWITCH)
    settings(twitchSettings, section(TwitchSettingsPages.Video, TwitchStrings.sectionVideoQuality, PlaybackSettings.showLowLatencyToggle))

    execute {
        gate(PlaybackSettings.showLowLatencyToggle) {
            theatreModes.after { returnValue(TheatreLowLatency.rememberLowLatencyChange(result, param(0))) }
            playbackSettingsSheet.before { param(0).assign(TheatreLowLatency.withLowLatencyToggle(param(0))) }
        }
    }
}

// Returns the handler that saves the theatre's low latency choice, which the Android build never hands to the sheet.
private val theatreModes = function {
    name("useTheatreModes")
    paramCount(1)
}

// Draws the Low Latency Player row only when it gets a change handler.
private val playbackSettingsSheet = function {
    name("PlaybackSettingsSheet")
    paramCount(1)
}
