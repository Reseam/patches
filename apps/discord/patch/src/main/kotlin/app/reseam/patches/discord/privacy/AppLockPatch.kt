// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.discord.privacy

import app.reseam.discord.lock.bindings.AppLock
import app.reseam.discord.settings.DiscordSettings
import app.reseam.discord.settings.DiscordStrings
import app.reseam.patch.appEntry
import app.reseam.patch.patch
import app.reseam.patch.settings.enabledWhile
import app.reseam.patch.settings.onEnabled
import app.reseam.patch.settings.section
import app.reseam.patches.discord.DiscordPatchStrings
import app.reseam.patches.discord.core.DISCORD
import app.reseam.patches.discord.core.discordSettings

val appLock = patch(DiscordPatchStrings.appLock) {
    description(DiscordPatchStrings.appLockDescription)
    compatibleWith(DISCORD)
    settings(discordSettings, section(DiscordStrings.sectionPrivacy, DiscordSettings.appLock, DiscordSettings.appLockDelay))

    execute {
        onEnabled(DiscordSettings.appLock) { returnValue(AppLock.canLock(context)) }
        enabledWhile(DiscordSettings.appLockDelay, DiscordSettings.appLock)
        appEntry { AppLock.start(application) }
    }
}
