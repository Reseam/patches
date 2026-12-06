// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.navigation

import app.reseam.messenger.settings.MessengerStrings
import app.reseam.messenger.settings.NavigationSettings
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.enablePlugin
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.pluginOverrides
import app.reseam.patches.messenger.core.signatureCheck

val customizeNavigationBar = patch(MessengerPatchStrings.customizeNavigationBar) {
    description(MessengerPatchStrings.customizeNavigationBarDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck, bottomTabs, pluginOverrides)
    settings(
        messengerSettings,
        section(
            MessengerSettingsPages.Navigation,
            MessengerStrings.sectionNavigation,
            NavigationSettings.hidePeopleTab,
            NavigationSettings.hideStoriesTab,
            NavigationSettings.hideNotificationsTab,
            NavigationSettings.showPeopleTab,
            NavigationSettings.showMenuTab,
            NavigationSettings.showSettingsTab,
            NavigationSettings.showInstantsTab,
        ),
    )

    execute {
        hideTab("PEOPLE", NavigationSettings.hidePeopleTab)
        hideTab("MONTAGE", NavigationSettings.hideStoriesTab)
        hideTab("JEWEL", NavigationSettings.hideNotificationsTab)
        showTab("PEOPLE", "INBOX", NavigationSettings.showPeopleTab)
        showTab("CREATION", "", NavigationSettings.showInstantsTab)
        showTab("MORE", null, NavigationSettings.showMenuTab)
        showTab("ME_SETTING", null, NavigationSettings.showSettingsTab)
        // A tab the account doesn't get also needs its content plugin.
        mapOf(
            NavigationSettings.showPeopleTab to "com.facebook.messaging.peopletab.plugins.tab.tabcontent.PeopleTabContentImplementation",
            NavigationSettings.showMenuTab to "com.facebook.messaging.moretab.plugins.core.tabcontent.MoreTabContentImplementation",
            NavigationSettings.showSettingsTab to "com.facebook.messaging.settings.mesettings.plugins.core.tabcontent.MeSettingTabContentImplementation",
            NavigationSettings.showInstantsTab to
                "com.facebook.messaging.socialmessenger.creation.plugins.tab.tabcontent.SocialMessengerCreationTabContentImplementation",
        ).forEach { (setting, content) -> enablePlugin(content, setting) }
        // Accounts without the Menu tab get a side menu instead; the check decides between the two everywhere.
        gate(NavigationSettings.showMenuTab) { menuTabCheck.alwaysReturn(true) }
    }
}

private val menuTabCheck = method("menuTabCheck") { literals(0x101010e00001612L) }
