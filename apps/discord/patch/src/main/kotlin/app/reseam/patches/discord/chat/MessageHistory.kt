// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.discord.chat

import app.reseam.discord.bindings.MessageHistory
import app.reseam.discord.history.bindings.MessageArchivePackage
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.function
import app.reseam.patch.patch
import app.reseam.patch.settings.addReactPackage
import app.reseam.patches.discord.core.DISCORD
import app.reseam.patches.discord.core.createMessageContent
import app.reseam.patches.discord.core.discordModules
import app.reseam.patches.discord.core.reactPackageList

/** Tracks the messages this phone shows, for the deleted message and edit history patches, and saves what they keep. */
internal val messageHistory = patch {
    compatibleWith(DISCORD)
    dependsOn(discordModules)

    execute {
        reactPackageList.after { addReactPackage(result, MessageArchivePackage.addTo) }
        createMessageContent.before { param(0).assign(MessageHistory.withHistory(param(0))) }
        dispatch.before { MessageHistory.onDispatch(param(0)) }
    }
}

private val dispatch = function {
    name("_dispatch")
    strings("_interceptors", "getOrderedActionHandlers", "__subscriptions")
    paramCount(2)
}
