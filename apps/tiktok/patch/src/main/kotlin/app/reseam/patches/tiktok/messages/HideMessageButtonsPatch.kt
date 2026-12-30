// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.messages

import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.tiktok.TikTokPatchStrings
import app.reseam.patches.tiktok.core.TIKTOK
import app.reseam.patches.tiktok.core.TikTokSettingsPages
import app.reseam.patches.tiktok.core.tiktokSettings
import app.reseam.tiktok.messages.bindings.MessageButtons
import app.reseam.tiktok.settings.MessageSettings
import app.reseam.tiktok.settings.TikTokStrings

private const val CHAT_MODELS = "com.ss.android.ugc.aweme.im.sdk.chat.data.model"

private val MESSAGE_BUTTONS =
    listOf(
        "ForwardItem",
        "ReplyItem",
        "CompactReplyItem",
        "ReplyToStickerItem",
        "AddToFavoritesItem",
        "AddToStoryItem",
    )

val hideMessageButtons =
    patch(TikTokPatchStrings.hideMessageButtons) {
        description(TikTokPatchStrings.hideMessageButtonsDescription)
        compatibleWith(TIKTOK)
        settings(
            tiktokSettings,
            section(
                TikTokSettingsPages.Inbox,
                TikTokStrings.sectionMessages,
                MessageSettings.hideMessageButtons,
            ),
        )

        execute {
            MessageButtons.isMessageButton.implement {
                MESSAGE_BUTTONS.forEach { item ->
                    val button = klass("$CHAT_MODELS.$item")
                    whenInstanceOf(param(0), button.descriptor) { returnTrue() }
                }
                returnFalse()
            }
            gate(MessageSettings.hideMessageButtons) {
                sideActions.before {
                    param(0).assign(MessageButtons.withoutMessageButtons(param(0)))
                }
            }
        }
    }

private val sideActions = klass("$CHAT_MODELS.SideActions").method("<init>")
