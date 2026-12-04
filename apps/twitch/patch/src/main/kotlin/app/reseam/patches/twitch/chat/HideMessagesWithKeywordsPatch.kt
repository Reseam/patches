// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.twitch.chat

import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.twitch.TwitchPatchStrings
import app.reseam.patches.twitch.core.TWITCH
import app.reseam.patches.twitch.core.TwitchSettingsPages
import app.reseam.patches.twitch.core.chatLine
import app.reseam.patches.twitch.core.reactNativeModules
import app.reseam.patches.twitch.core.twitchModules
import app.reseam.patches.twitch.core.twitchSettings
import app.reseam.twitch.bindings.ChatKeywords
import app.reseam.twitch.chatkeywords.bindings.ChatKeywordsModule
import app.reseam.twitch.settings.ChatSettings
import app.reseam.twitch.settings.TwitchStrings

val hideMessagesWithKeywords = patch(TwitchPatchStrings.hideMessagesWithKeywords) {
    description(TwitchPatchStrings.hideMessagesWithKeywordsDescription)
    compatibleWith(TWITCH)
    dependsOn(twitchModules)
    settings(
        twitchSettings,
        section(
            TwitchSettingsPages.Chat,
            TwitchStrings.sectionChatMessages,
            ChatSettings.hideMessagesWithKeywords,
            ChatSettings.hiddenKeywords,
        ),
    )

    execute {
        gate(ChatSettings.hideMessagesWithKeywords) {
            // Hermes hooks read only toggles, so the chat extension reads the keywords through a Reseam module.
            reactNativeModules.after { returnValue(ChatKeywordsModule.withChatKeywordsModule(result, param(0))) }

            // A line keeps its text, chat never recycles its component, and the extension reads the keywords once,
            // so skipping its React hooks is safe.
            chatLine.before { whenTrue(ChatKeywords.hasHiddenKeyword(param(0))) { returnNull() } }
        }
    }
}
