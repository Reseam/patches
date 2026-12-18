// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.navigation

import app.reseam.patch.after
import app.reseam.patch.patch
import app.reseam.patch.settings.onAction
import app.reseam.patch.settings.section
import app.reseam.patch.settings.stored
import app.reseam.patches.x.XPatchStrings
import app.reseam.patches.x.core.X
import app.reseam.patches.x.core.XSettingsPages
import app.reseam.patches.x.core.drawerItems
import app.reseam.patches.x.core.xSettings
import app.reseam.x.navigation.bindings.Drawer
import app.reseam.x.navigation.bindings.DrawerItemList
import app.reseam.x.settings.DrawerSettings
import app.reseam.x.settings.XStrings

val hideDrawerItems = patch(XPatchStrings.hideDrawerItems) {
    description(XPatchStrings.hideDrawerItemsDescription)
    compatibleWith(X)
    settings(
        xSettings,
        section(
            XSettingsPages.Navigation,
            XStrings.sectionDrawer,
            DrawerSettings.hideDrawerPremium,
            DrawerSettings.hideDrawerProfile,
            DrawerSettings.hideDrawerMoney,
            DrawerSettings.hideDrawerCalls,
            DrawerSettings.hideDrawerCommunities,
            DrawerSettings.hideDrawerSports,
            DrawerSettings.hideDrawerBookmarks,
            DrawerSettings.hideDrawerArticles,
            DrawerSettings.hideDrawerCommunityNotes,
            DrawerSettings.hideDrawerOffline,
            DrawerSettings.hideDrawerLists,
            DrawerSettings.hideDrawerBoost,
            DrawerSettings.hideDrawerSpaces,
            DrawerSettings.hideDrawerMonetization,
            DrawerSettings.hideDrawerCreatorStudio,
            DrawerSettings.hideDrawerAnalytics,
            DrawerSettings.hideDrawerHelpCenter,
            DrawerSettings.hideDrawerFeedback,
            DrawerSettings.hideDrawerAccounts,
            DrawerSettings.hideDrawerFollowRequests,
            DrawerSettings.otherDrawerItems,
        ),
        stored(DrawerSettings.hiddenDrawerItems),
        stored(DrawerSettings.seenDrawerItems),
    )

    execute {
        drawerItems.after { returnValue(Drawer.visible(result)) }
        onAction(DrawerSettings.otherDrawerItems) { DrawerItemList.open(activity) }
    }
}
