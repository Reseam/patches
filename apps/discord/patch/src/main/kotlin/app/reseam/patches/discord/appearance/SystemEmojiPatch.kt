// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.discord.appearance

import app.reseam.discord.emoji.bindings.SystemEmoji
import app.reseam.discord.settings.DiscordSettings
import app.reseam.discord.settings.DiscordStrings
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patch.types.MethodRef
import app.reseam.patches.discord.DiscordPatchStrings
import app.reseam.patches.discord.core.DISCORD
import app.reseam.patches.discord.core.discordSettings

private const val ASSET_MANAGER = "Landroid/content/res/AssetManager;"
private const val STRING = "Ljava/lang/String;"
private const val INPUT_STREAM = "Ljava/io/InputStream;"

// Both clients show a standard emoji as an image in Discord's assets, which Java opens for them.
val systemEmoji = patch(DiscordPatchStrings.systemEmoji) {
    description(DiscordPatchStrings.systemEmojiDescription)
    compatibleWith(DISCORD)
    settings(discordSettings, section(DiscordStrings.sectionAppearance, DiscordSettings.systemEmoji))

    execute {
        val phoenix = bytecode.redirectCalls(MethodRef(ASSET_MANAGER, "open", "($STRING)$INPUT_STREAM"), SystemEmoji.open)
        val reactNative = bytecode.redirectCalls(MethodRef(ASSET_MANAGER, "open", "(${STRING}I)$INPUT_STREAM"), SystemEmoji.openWithMode)
        check(phoenix > 0 && reactNative > 0) { "No asset loading found" }
        log.info("Redirected ${phoenix + reactNative} asset loads")
    }
}
