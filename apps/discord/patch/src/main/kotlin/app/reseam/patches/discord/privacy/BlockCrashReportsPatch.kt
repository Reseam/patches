// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.discord.privacy

import app.reseam.discord.settings.DiscordSettings
import app.reseam.discord.settings.DiscordStrings
import app.reseam.patch.Type
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.discord.DiscordPatchStrings
import app.reseam.patches.discord.core.DISCORD
import app.reseam.patches.discord.core.discordSettings

private const val PHOENIX_DSN_KEY = "com.discord.nativeapp.SENTRY_DSN"

val blockCrashReports = patch(DiscordPatchStrings.blockCrashReports) {
    description(DiscordPatchStrings.blockCrashReportsDescription)
    compatibleWith(DISCORD)
    settings(discordSettings, section(DiscordStrings.sectionPrivacy, DiscordSettings.blockCrashReports))

    execute {
        gate(DiscordSettings.blockCrashReports) {
            sentryDsn.before { param(0).assign(string("")) }
            phoenixCrashDsn.after { capture("dsn").assign(string("")) }
        }
    }
}

// Sentry treats an empty DSN as disabled.
private val sentryDsn = method("sentryDsn") {
    name("setDsn")
    params(Type.String)
    returns(Type.Void)
}

private val phoenixCrashDsn = method("phoenixCrashDsnLookup") { strings(PHOENIX_DSN_KEY) }
    .point("phoenixCrashDsn") {
        invokeVirtual { name("getString"); params(Type.String) }
        argument(1) { string(PHOENIX_DSN_KEY) }
    }
    .next { resultOf() }
    .captureAs("dsn")
