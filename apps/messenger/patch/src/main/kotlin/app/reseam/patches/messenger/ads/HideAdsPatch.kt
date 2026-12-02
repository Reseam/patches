// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.ads

import app.reseam.messenger.settings.AdSettings
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.pluginGates
import app.reseam.patches.messenger.core.signatureCheck

private const val PROMOTIONS = "com.facebook.messaging.quickpromotion.plugins"

// Each promotion slot's banner plugin, by its implementation.
private val INBOX_PROMOTIONS = listOf(
    "$PROMOTIONS.threadlist.threadlistbanner.ThreadListBannerImplementation",
    "$PROMOTIONS.threadlistmsys.threadlistbanner.ThreadListQPMsysBannerImplementation",
)
private val CHAT_PROMOTIONS = listOf("$PROMOTIONS.threadview.banner.ThreadViewServerQpBanner", "$PROMOTIONS.threadviewmsys.banner.ThreadViewMsysQpBanner")
private val EVENT_PROMPTS = listOf(
    "com.facebook.messaging.events.plugins.qp.communitymessaging.CommunityEventBanner",
    "com.facebook.messaging.events.plugins.qp.publicchats.EventBanner",
)

val hideAds = patch(MessengerPatchStrings.hideAds) {
    description(MessengerPatchStrings.hideAdsDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck)
    settings(
        messengerSettings,
        section(
            MessengerSettingsPages.Ads,
            MessengerStrings.sectionAds,
            AdSettings.hideInboxPromotions,
            AdSettings.hideChatPromotions,
            AdSettings.hideBusinessAdBanners,
            AdSettings.hideEventPrompts,
        ),
    )

    execute {
        gate(AdSettings.hideInboxPromotions) { INBOX_PROMOTIONS.forEach { plugin -> pluginGates(plugin).forEach { alwaysReturn(false) } } }
        gate(AdSettings.hideChatPromotions) { CHAT_PROMOTIONS.forEach { plugin -> pluginGates(plugin).forEach { alwaysReturn(false) } } }
        // The ad context provider only serves the banner a chat started from an ad shows.
        gate(AdSettings.hideBusinessAdBanners) {
            pluginGates("com.facebook.messaging.nativepagereply.plugins.adscontextprovider.AdsContextProviderKillSwitch").forEach { alwaysReturn(false) }
        }
        gate(AdSettings.hideEventPrompts) { EVENT_PROMPTS.forEach { plugin -> pluginGates(plugin).forEach { alwaysReturn(false) } } }
    }
}
