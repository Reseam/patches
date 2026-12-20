// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:Suppress("unused")

package app.reseam.patches.tiktok.inbox

import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.patch
import app.reseam.patch.settings.ToggleSetting
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.tiktok.TikTokPatchStrings
import app.reseam.patches.tiktok.core.TIKTOK
import app.reseam.patches.tiktok.core.TikTokSettingsPages
import app.reseam.patches.tiktok.core.tiktokSettings
import app.reseam.tiktok.settings.InboxSettings
import app.reseam.tiktok.settings.TikTokStrings

// Inbox and New followers add each section through an injector whose enable() decides whether it
// appears.
private val SECTIONS: Map<ToggleSetting, List<String>> =
    mapOf(
        InboxSettings.hideInboxStories to listOf("inbox.skylight.InboxSkylightWidgetV2Injector"),
        InboxSettings.hideInboxSuggestions to
            listOf(
                "relation.recuser.inbox.RecommendUserWidgetV2Injector",
                "inbox.v2.container.InboxUserCardWidgetContainerInjector",
                "inbox.v2.container.UserCardWidgetContainerInjector",
                "inbox.v2.container.UserCardWidgetVisibleContainerInjector",
                "relation.recuser.inbox.FollowerUserCardWidgetV2Injector",
                "inbox.widget.multi.FollowerUserCardLoadingWidgetV2Injector",
                "inbox.followerv2.FollowerUserCardWidgetContainerInjector",
                "im.chatlist.impl.feature.maf.ui.MafChatListWidgetV2Injector",
            ),
        InboxSettings.hideInboxBanners to
            listOf(
                "notification.banner.InboxBannerWidgetInjector",
                "notification.banner.InboxLegacyTopBannerWidgetInjector",
                "inbox.v2.container.TopBannerWidgetContainerInjector",
                "notification.view.guidepush.BulletBoardGuideWidgetInjector",
            ),
    )

val inbox =
    patch(TikTokPatchStrings.inbox) {
        description(TikTokPatchStrings.inboxDescription)
        compatibleWith(TIKTOK)
        settings(
            tiktokSettings,
            section(
                TikTokSettingsPages.Inbox,
                TikTokStrings.sectionInbox,
                *SECTIONS.keys.toTypedArray(),
                InboxSettings.hideInboxCamera,
            ),
        )

        execute {
            SECTIONS.forEach { (toggle, injectors) ->
                gate(toggle) {
                    injectors.forEach { injector ->
                        val enabled = sectionEnabled(injector)
                        enabled.alwaysReturn(false)
                        log.info(
                            "Inbox: ${enabled.descriptor} returns false while ${toggle.key} is on."
                        )
                    }
                }
            }

            gate(InboxSettings.hideInboxBanners) {
                contactsCard.alwaysReturnNull()
                log.info("Inbox: ${contactsCard.descriptor} never lists the contacts permission card.")

                postInboxRows.before {
                    thisObject.field(followerGuideHelper).set(followerGuide, nullObject)
                }
                log.info(
                    "Inbox: ${postInboxRows.descriptor} posts the rows without the follower guide in ${followerGuide.owner}->${followerGuide.name}."
                )
            }

            gate(InboxSettings.hideInboxCamera) {
                chatCameraIconConstructor.after { thisObject.set(showChatCameraIcon, bool(false)) }
                chatCameraIconSetter.before { paramOfType(Type.Boolean).assign(bool(false)) }
                log.info(
                    "Inbox: ${chatCameraIconConstructor.descriptor} and ${chatCameraIconSetter.descriptor} keep the chat camera button hidden."
                )
            }
        }
    }
