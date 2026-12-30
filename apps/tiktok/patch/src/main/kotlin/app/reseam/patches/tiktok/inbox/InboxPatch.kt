// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.inbox

import app.reseam.patch.Type
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.ToggleSetting
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.tiktok.TikTokPatchStrings
import app.reseam.patches.tiktok.core.AWEME_PACKAGE
import app.reseam.patches.tiktok.core.INBOX_ROWS
import app.reseam.patches.tiktok.core.TIKTOK
import app.reseam.patches.tiktok.core.TikTokSettingsPages
import app.reseam.patches.tiktok.core.tiktokSettings
import app.reseam.tiktok.settings.InboxSettings
import app.reseam.tiktok.settings.TikTokStrings

private const val SKYLIGHT = "$AWEME_PACKAGE.inbox.widget.multi.horizontal"

// Inbox, Activity and New followers add each section through an injector whose enable() decides
// whether it appears.
private val SECTIONS: Map<ToggleSetting, List<String>> =
    mapOf(
        InboxSettings.hideInboxStories to listOf("inbox.skylight.InboxSkylightWidgetV2Injector"),
        InboxSettings.hideInboxSuggestions to
            listOf(
                "relation.recuser.inbox.RecommendUserWidgetV2Injector",
                "inbox.v2.container.InboxUserCardWidgetContainerInjector",
                "inbox.v2.container.UserCardWidgetContainerInjector",
                "inbox.v2.container.UserCardWidgetVisibleContainerInjector",
                "notification.v2.widget.container.UserCardWidgetContainerInjector",
                "relation.recuser.inbox.NotificationRecommendUserWidgetV2Injector",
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
                gate(toggle) { injectors.forEach { sectionEnabled(it).alwaysReturn(false) } }
            }
            gate(InboxSettings.hideInboxSuggestions) {
                storiesRowItem.before {
                    val data = param(0).field(itemData)
                    whenNotNull(data) {
                        whenTrue(call(isSuggested, data.field(itemUser))) { returnNull() }
                    }
                }
            }
            gate(InboxSettings.hideInboxBanners) {
                contactsCard.alwaysReturnNull()
                postInboxRows.before {
                    thisObject.field(followerGuideHelper).set(followerGuide, nullObject)
                }
            }
            gate(InboxSettings.hideInboxCamera) {
                chatOptions.after { thisObject.set(showCameraIcon, bool(false)) }
                setShowCameraIcon.before { param(0).assign(bool(false)) }
            }
        }
    }

private fun sectionEnabled(injector: String) =
    klass("$AWEME_PACKAGE.$injector").method("enable") { returns(Type.Boolean) }

private val rowItem = klass("$SKYLIGHT.SkylightData")

private val itemData = rowItem.field("customBizData")

private val itemUser = klass("$SKYLIGHT.CustomBizData").field("user")

// Recommended by TikTok and not followed; false for a missing user.
private val isSuggested =
    method("isSuggested") {
        flags(AccessFlags.STATIC)
        params("$AWEME_PACKAGE.profile.model.User")
        returns(Type.Boolean)
        calls { name("getAccurateRecType") }
        calls { name("getFollowStatus") }
    }

// Turns an item of the stories row into its cell; null for the types the row does not show.
private val storiesRowItem =
    method("storiesRowItem") {
        flags(AccessFlags.STATIC)
        params(rowItem.descriptor)
        literals(7, 8)
    }

private val inboxRows = klass(INBOX_ROWS)

private val contactsCard =
    method("contactsCard") {
        inClass(inboxRows)
        accesses { name("CONTACTS") }
    }

private val postInboxRows =
    method("postInboxRows") {
        inClass(inboxRows)
        strings("postCombinedData before filter size = ")
    }

private val followerGuideRow = klass("followerGuideRow") { strings("follower_guide") }

private val followerGuide =
    method("followerGuideClosed") {
            inClass(inboxRows)
            strings("permanentOfflineGuide")
        }
        .field("followerGuide") { type(followerGuideRow.descriptor) }

private val followerGuideHelper =
    postInboxRows.field("followerGuideHelper") { type(followerGuide.owner) }

private val chatOptions =
    method("chatOptions") {
        name("<init>")
        accesses { name("showCameraIcon") }
    }

private val showCameraIcon = chatOptions.field { name("showCameraIcon") }

private val setShowCameraIcon = method("setShowCameraIcon") { name("setShowCameraIcon") }
