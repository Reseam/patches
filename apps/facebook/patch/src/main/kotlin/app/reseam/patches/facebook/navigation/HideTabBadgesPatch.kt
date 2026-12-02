// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.navigation

import app.reseam.facebook.navigation.bindings.Tabs
import app.reseam.facebook.settings.FacebookStrings
import app.reseam.facebook.settings.NavigationSettings
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FacebookSettingsPages
import app.reseam.patches.facebook.core.facebookSettings
import app.reseam.patches.facebook.core.signatureCheck

private const val TAB_TAG = "com.facebook.navigation.tabbar.state.model.TabTag"

val hideTabBadges = patch(FacebookPatchStrings.hideTabBadges) {
    description(FacebookPatchStrings.hideTabBadgesDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck)
    settings(
        facebookSettings,
        section(
            FacebookSettingsPages.Navigation,
            FacebookStrings.sectionTabBadges,
            NavigationSettings.hideVideoBadge,
            NavigationSettings.hideNotificationsBadge,
            NavigationSettings.hideFriendsBadge,
            NavigationSettings.hideMarketplaceBadge,
            NavigationSettings.hideGroupsBadge,
            NavigationSettings.hideFeedsBadge,
            NavigationSettings.hideGamingBadge,
            NavigationSettings.hideProfileBadge,
            NavigationSettings.hideMenuBadge,
        ),
    )

    execute {
        tabBadgeCount.after {
            whenTrue(Tabs.hidesBadge(paramOfType(TAB_TAG))) { returnValue(int(0)) }
        }
    }
}

private val tabBadgeCount = method("tabBadgeCount") {
    inClass(klass("tabBadgeController") { strings("FbMainTabActivityJewelController.updateTabUnreadCount") })
    hasParam(TAB_TAG)
    returns(Type.Int)
}

