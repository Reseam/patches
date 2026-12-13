// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.discord.chat

import app.reseam.discord.bindings.Reviews
import app.reseam.discord.phoenix.features.bindings.Chat
import app.reseam.discord.reviews.bindings.ReviewsPackage
import app.reseam.discord.settings.DiscordSettings
import app.reseam.discord.settings.DiscordStrings
import app.reseam.patch.function
import app.reseam.patch.patch
import app.reseam.patch.settings.addReactPackage
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.discord.DiscordPatchStrings
import app.reseam.patches.discord.core.DISCORD
import app.reseam.patches.discord.core.discordModules
import app.reseam.patches.discord.core.discordSettings
import app.reseam.patches.discord.core.reactPackageList
import app.reseam.patches.discord.phoenix.phoenix
import app.reseam.patches.discord.phoenix.phoenixRuntime

val reviewDb = patch(DiscordPatchStrings.reviewDb) {
    description(DiscordPatchStrings.reviewDbDescription)
    compatibleWith(DISCORD)
    dependsOn(discordModules, phoenixRuntime)
    settings(discordSettings, section(DiscordStrings.sectionChat, DiscordSettings.reviewDb))

    execute {
        gate(DiscordSettings.reviewDb) {
            phoenix(Chat.reviewDb)
            reactPackageList.after { addReactPackage(result, ReviewsPackage.addTo) }
            userProfileNote.after { returnValue(Reviews.withReviews(result, param(0))) }
        }
    }
}

// The Note card on a profile's main tab.
private val userProfileNote = function {
    name("UserProfileNote")
    strings("useUserProfileAnalyticsContext", "PaperPlusIcon")
    paramCount(1)
}
