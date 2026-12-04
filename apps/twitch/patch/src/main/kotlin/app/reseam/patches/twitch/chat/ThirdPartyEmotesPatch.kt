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
import app.reseam.patches.twitch.core.chatMessageRow
import app.reseam.patches.twitch.core.reactNativeModules
import app.reseam.patches.twitch.core.twitchModules
import app.reseam.patches.twitch.core.twitchSettings
import app.reseam.twitch.bindings.ThirdPartyEmotes
import app.reseam.twitch.emotes.bindings.EmotesModule
import app.reseam.twitch.settings.ChatSettings
import app.reseam.twitch.settings.TwitchStrings

val thirdPartyEmotes = patch(TwitchPatchStrings.thirdPartyEmotes) {
    description(TwitchPatchStrings.thirdPartyEmotesDescription)
    compatibleWith(TWITCH)
    dependsOn(twitchModules)
    settings(
        twitchSettings,
        section(
            TwitchSettingsPages.Chat,
            TwitchStrings.sectionEmotes,
            ChatSettings.thirdPartyEmotes,
            ChatSettings.sevenTvEmotes,
            ChatSettings.bttvEmotes,
            ChatSettings.ffzEmotes,
        ),
    )

    execute {
        gate(ChatSettings.thirdPartyEmotes) {
            reactNativeModules.after { returnValue(EmotesModule.withEmotesModule(result, param(0))) }
            chatMessageRow.before { param(0).assign(ThirdPartyEmotes.withThirdPartyEmotes(param(0))) }
            // The part runs its React hooks before its emote is swapped in.
            emotePart.after { returnValue(ThirdPartyEmotes.thirdPartyEmotePart(param(0), result)) }
            emoteCard.after { returnValue(ThirdPartyEmotes.withThirdPartyCard(result, param(0))) }

            emotePicker.before { param(0).assign(ThirdPartyEmotes.withThirdPartySections(param(0))) }
            emotePickerTabs.after { returnValue(ThirdPartyEmotes.withThirdPartyTabs(result, param(1))) }
            emotePickerTab.after { returnValue(ThirdPartyEmotes.withProviderLabel(result, param(0))) }
            emoteTypeLabel.after { returnValue(ThirdPartyEmotes.withThirdPartyTypeLabel(result, param(1))) }
            emoteUrl.after { returnValue(ThirdPartyEmotes.withThirdPartyUrl(result)) }

            chatComposer.before { param(0).assign(ThirdPartyEmotes.withThirdPartySuggestions(param(0))) }
        }
    }
}

// Draws one emote of a chat message, from the emote's position in the message.
private val emotePart = function {
    name("EmotePart")
    paramCount(1)
}

// Draws the sheet that opens when the user taps an emote in chat.
private val emoteCard = function {
    name("EmoteCardHost")
    paramCount(1)
}

private val emotePicker = function {
    name("EmotePickerTray")
    paramCount(1)
}

// Builds the tabs above the emote picker's grid. Each tab jumps to a section.
private val emotePickerTabs = function {
    name("buildNavCategories")
    paramCount(3)
}

private val emotePickerTab = function {
    name("NavTabComponent")
    paramCount(1)
}

// The emote picker's preview names an emote's type under its name.
private val emoteTypeLabel = function {
    name("emoteTypeLabel")
    paramCount(2)
}

// The emote picker, its preview, the emote card and the chat autocomplete get emote addresses here.
private val emoteUrl = function {
    name("makeEmoteURL")
    paramCount(1)
}

// The chat input's autocomplete matches what the user types against this hook's emoteSuggestions.
private val chatComposer = function {
    name("useChatComposer")
    paramCount(1)
}
