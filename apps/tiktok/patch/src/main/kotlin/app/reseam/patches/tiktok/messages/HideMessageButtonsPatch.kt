// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.messages

import app.reseam.patch.field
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
        "QuickLiveReactItem",
        "QuickBotReactItem",
    )

private val SINGLE_BUTTONS =
    listOf(
        "ForwardOrReply",
        "ReplyToSticker",
        "AddToFavorites",
        "QuickLiveReact",
        "QuickBotReact",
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
                singleButtonSlots.forEach { slot ->
                    slot.before {
                        SINGLE_BUTTONS.forEach { button ->
                            whenInstanceOf(param(0), "$CHAT_MODELS.$button") {
                                param(0).assign(staticField(noButton))
                            }
                        }
                    }
                }
            }
        }
    }

// An experiment picks between this list and a single button.
private val sideActions = klass("$CHAT_MODELS.SideActions").method("<init>")

private val singleButtonSlots =
    listOf(
            "slots.SideMessageStatusReusedSkeletonUISlot",
            "viewholder.template.media.protocol.DMAwemeSideMessageStatusReusedSkeletonUISlot",
            "viewholder.template.media.protocol.DMCameraSideMessageStatusReusedSkeletonUISlot",
        )
        .map { slot ->
            method("singleButton $slot") {
                inClass(klass("com.ss.android.ugc.aweme.im.sdk.chat.ui.$slot"))
                param(0, "$CHAT_MODELS.MessageLeftIconState")
            }
        }

private val noButton = klass("$CHAT_MODELS.NoButton").field("INSTANCE")
