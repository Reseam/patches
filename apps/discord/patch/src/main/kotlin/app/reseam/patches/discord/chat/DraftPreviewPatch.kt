// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.discord.chat

import app.reseam.discord.bindings.DraftPreview
import app.reseam.discord.phoenix.features.bindings.Chat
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

val draftPreview = patch(DiscordPatchStrings.draftPreview) {
    description(DiscordPatchStrings.draftPreviewDescription)
    compatibleWith(DISCORD)
    dependsOn(discordModules, phoenixRuntime)
    settings(discordSettings, section(DiscordStrings.sectionChat, DiscordSettings.draftPreview))

    execute {
        gate(DiscordSettings.draftPreview) {
            phoenix(Chat.draftPreview)
            chatInputActionButton.after {
                returnValue(DraftPreview.withLongPress(result, param(0)))
            }
            sendButton.after {
                returnValue(DraftPreview.sendButtonWithPreview(result, param(0)))
            }
            sendButtonItem.after {
                returnValue(DraftPreview.sendButtonItemWithPreview(result, param(0)))
            }
        }
    }
}

/** A round button beside the message box, such as send or attach. */
private val chatInputActionButton = function {
    strings("CHAT_INPUT_ACTION_BUTTON_SIZE", "CHAT_INPUT_BUTTON_MIN_TOUCH_TARGET_SIZE", "activeIconStyle")
    paramCount(1)
}

/** The send button while voice messages are unavailable. */
private val sendButton = function {
    strings("SendMessageIcon", "canSendVoiceMessage", "TransitionGroup")
    paramCount(1)
}

/** The send button as one item of the send and voice message transition. */
private val sendButtonItem = function {
    strings("SendMessageIcon", "BUTTON_SEND_VOICE_MESSAGE", "withBounce")
    paramCount(1)
}
