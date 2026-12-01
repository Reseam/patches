// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.twitch.chat

import app.reseam.patch.function
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.twitch.TwitchPatchStrings
import app.reseam.patches.twitch.core.TWITCH
import app.reseam.patches.twitch.core.TwitchSettingsPages
import app.reseam.patches.twitch.core.twitchSettings
import app.reseam.twitch.settings.ChatSettings
import app.reseam.twitch.settings.TwitchStrings

val hideExtensions = patch(TwitchPatchStrings.hideExtensions) {
    description(TwitchPatchStrings.hideExtensionsDescription)
    compatibleWith(TWITCH)
    settings(twitchSettings, section(TwitchSettingsPages.Chat, TwitchStrings.sectionChatButtons, ChatSettings.hideExtensions))

    execute {
        gate(ChatSettings.hideExtensions) { installedExtensionsCheck.alwaysReturn(false) }
    }
}

// The stream's chat band, the channel page and the extension icon show extensions only when this returns true.
private val installedExtensionsCheck = function {
    name("hasInstalledExtensions")
    paramCount(1)
}
