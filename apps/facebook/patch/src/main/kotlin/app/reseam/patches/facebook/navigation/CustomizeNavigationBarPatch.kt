// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.navigation

import app.reseam.facebook.settings.FacebookStrings
import app.reseam.facebook.settings.NavigationSettings
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FacebookSettingsPages
import app.reseam.patches.facebook.core.facebookSettings
import app.reseam.patches.facebook.core.signatureCheck

val customizeNavigationBar = patch(FacebookPatchStrings.customizeNavigationBar) {
    description(FacebookPatchStrings.customizeNavigationBarDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck, tabBar)
    settings(
        facebookSettings,
        section(
            FacebookSettingsPages.Navigation,
            FacebookStrings.sectionTabs,
            NavigationSettings.hideVideoTab,
            NavigationSettings.hideMarketplaceTab,
            NavigationSettings.hideFriendsTab,
            NavigationSettings.hideNotificationsTab,
            NavigationSettings.hideGroupsTab,
            NavigationSettings.hideProfileTab,
            NavigationSettings.hideFeedsTab,
            NavigationSettings.hideSearchTab,
            NavigationSettings.hideSavedTab,
            NavigationSettings.hideEventsTab,
            NavigationSettings.hideGamingTab,
            NavigationSettings.hideDatingTab,
            NavigationSettings.hideJobsTab,
            NavigationSettings.hideProfessionalTab,
            NavigationSettings.hideCreatorTab,
            NavigationSettings.hideAdCenterTab,
            NavigationSettings.hideDiscoverTab,
        ),
        section(
            FacebookSettingsPages.Navigation,
            FacebookStrings.sectionTabOrder,
            NavigationSettings.firstTab,
            NavigationSettings.secondTab,
            NavigationSettings.thirdTab,
            NavigationSettings.fourthTab,
            NavigationSettings.fifthTab,
            NavigationSettings.sixthTab,
        ),
    )
}
