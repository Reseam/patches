// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.messages

import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.classTarget
import app.reseam.patch.enumConstant
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.ToggleSetting
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.tiktok.TikTokPatchStrings
import app.reseam.patches.tiktok.core.TIKTOK
import app.reseam.patches.tiktok.core.TikTokSettingsPages
import app.reseam.patches.tiktok.core.boxed
import app.reseam.patches.tiktok.core.tiktokSettings
import app.reseam.tiktok.messages.bindings.ChatCleanup
import app.reseam.tiktok.settings.MessageSettings
import app.reseam.tiktok.settings.TikTokStrings

private const val IM = "com.ss.android.ugc.aweme.im"

private val NOTICES: Map<ToggleSetting, List<String>> =
    mapOf(
        MessageSettings.hideChatSuggestions to
            listOf(
                "WHEE_BUBBLE_DIVERSION_CARD",
                "STREAK_EXCLUSIVE_OUTFIT_FOR_WHEE",
                "STREAK_PET_BOT_WHEE_OPENING_CARD",
            ),
        MessageSettings.hideStickerSuggestions to
            listOf(
                "TYPING_RECOMMENDATION",
                "REPLY_STICKER_RECOMMENDATION",
                "PRESHOWN_STICKERS",
                "AI_MOJI_SUGGESTED",
                "PHOTO_COMMENT_STICKER_RECOMMENDATION_BANNER",
                "PHOTO_COMMENT_STICKER_RECOMMENDATION_MESSAGE",
            ),
    )

val cleanUpChats =
    patch(TikTokPatchStrings.cleanUpChats) {
        description(TikTokPatchStrings.cleanUpChatsDescription)
        compatibleWith(TIKTOK)
        settings(
            tiktokSettings,
            section(
                TikTokSettingsPages.Inbox,
                TikTokStrings.sectionMessages,
                MessageSettings.hideStreakMessages,
                MessageSettings.hideLikeMessages,
                MessageSettings.hideChatSuggestions,
                MessageSettings.hideStickerSuggestions,
            ),
        )

        execute {
            ChatCleanup.messageType.implement {
                returnValue(param(0).cast(message.descriptor).call(messageType))
            }
            ChatCleanup.messageScene.implement {
                returnValue(param(0).cast(message.descriptor).call(messageScene))
            }
            messageRows.before { param(0).assign(ChatCleanup.withoutHiddenRows(param(0))) }
            NOTICES.forEach { (toggle, notices) ->
                gate(toggle) {
                    addNotice.before {
                        // TikTok passes no notice when it resumes the method.
                        whenNotNull(param(0)) {
                            val notice = param(0).fieldOfType(noticeType.descriptor)
                            notices.forEach { name ->
                                whenEqual(notice, staticField(noticeType.enumConstant(name))) {
                                    returnValue(boxed(false))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

private val message =
    classTarget("message") {
        bytecode.findClass(noticeShown.parameterTypes.first())
            ?: error("The message class is missing")
    }

private val noticeShown =
    method("noticeShown") {
        inClass(klass("$IM.messagelist.api.notice.protocol.ISystemNoticeDisplayProtocol"))
        returns(Type.Boolean)
    }

private val messageType = message.method("getMsgType")

private val messageScene = message.method("getScene")

private val messageRows =
    method("messageRows") {
        name("intercept")
        params(Type.List)
        calls {
            owner("$IM.message.content.utils.SystemContentDismissUtil")
            name("shouldDismiss")
        }
    }

private val noticeType =
    klass("noticeType") { enumConstants(*NOTICES.values.flatten().toTypedArray()) }

private val addNotice =
    klass("com.ss.android.ugc.aweme.chatnoticenew.ChatNoticeFlowEngine").method("addTask")
