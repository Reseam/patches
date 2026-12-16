// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.discord.media

import app.reseam.discord.bindings.ProfileDecorations
import app.reseam.discord.phoenix.features.bindings.Media
import app.reseam.discord.settings.DiscordSettings
import app.reseam.discord.settings.DiscordStrings
import app.reseam.patch.function
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.discord.DiscordPatchStrings
import app.reseam.patches.discord.core.DISCORD
import app.reseam.patches.discord.core.discordModules
import app.reseam.patches.discord.core.discordSettings
import app.reseam.patches.discord.phoenix.phoenix
import app.reseam.patches.discord.phoenix.phoenixRuntime

val staticProfileDecorations = patch(DiscordPatchStrings.staticProfileDecorations) {
    description(DiscordPatchStrings.staticProfileDecorationsDescription)
    compatibleWith(DISCORD)
    dependsOn(discordModules, phoenixRuntime)
    settings(discordSettings, section(DiscordStrings.sectionMedia, DiscordSettings.staticProfileDecorations))

    execute {
        gate(DiscordSettings.staticProfileDecorations) {
            phoenix(Media.staticProfileDecorations)
            getAvatarDecorationURL.setArgument(0, "canAnimate", false)
            getNameplateAssets.after { returnValue(ProfileDecorations.getNameplateAssets(result)) }
            wrappedProfileEffect.before { param(0).assign(ProfileDecorations.WrappedProfileEffect(param(0))) }
        }
    }
}

private val getAvatarDecorationURL = function {
    name("getAvatarDecorationURL")
    strings("canAnimate", "AVATAR_DECORATION_PRESETS")
    paramCount(1)
}

private val getNameplateAssets = function {
    name("getNameplateAssets")
    strings("getCollectiblesItemAssetUrl", "STATIC", "ANIMATED")
    paramCount(1)
}

private val wrappedProfileEffect = function {
    name("WrappedProfileEffect")
    strings("useThumbnail", "thumbnailUrlOverride")
    paramCount(1)
}
