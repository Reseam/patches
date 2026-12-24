// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("CrashGuard")

package app.reseam.discord.phoenix.features

import android.content.Context
import app.reseam.bundle.showToast
import app.reseam.discord.phoenix.bridge.application
import app.reseam.discord.settings.DiscordSettings
import app.reseam.discord.settings.DiscordStrings
import app.reseam.runtime.Export

// Discord counts Phoenix starts that didn't last, and gives up on a Phoenix the user chose at this many.
private const val LAUNCH_PREFERENCES = "discord_fat_client"
private const val CRASH_COUNT = "phoenix_crash_loop_count"
private const val CRASH_LIMIT = 3

@Export
fun leavePhoenixAfterCrashes() {
    val crashes = application.getSharedPreferences(LAUNCH_PREFERENCES, Context.MODE_PRIVATE).getInt(CRASH_COUNT, 0)
    if (crashes < CRASH_LIMIT || !DiscordSettings.defaultToPhoenix.value) return
    DiscordSettings.defaultToPhoenix.value = false
    application.showToast(DiscordStrings.phoenixKeptCrashing)
}
