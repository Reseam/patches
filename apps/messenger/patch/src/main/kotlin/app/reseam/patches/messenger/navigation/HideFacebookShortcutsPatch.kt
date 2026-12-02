// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.navigation

import app.reseam.messenger.settings.MessengerStrings
import app.reseam.messenger.settings.NavigationSettings
import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patch.settings.valueOf
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.pluginGates
import app.reseam.patches.messenger.core.signatureCheck

val hideFacebookShortcuts = patch(MessengerPatchStrings.hideFacebookShortcuts) {
    description(MessengerPatchStrings.hideFacebookShortcutsDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck)
    settings(messengerSettings, section(MessengerSettingsPages.Navigation, MessengerStrings.sectionNavigation, NavigationSettings.hideFacebookShortcuts, NavigationSettings.keepProfileButton))

    execute {
        gate(NavigationSettings.hideFacebookShortcuts) {
            listOf(
                "com.facebook.messaging.inbox.tab.plugins.core.tabtoolbarbutton.facebookbutton.facebooktoolbarbutton.FacebookButtonTabButtonImplementation",
                "com.facebook.messaging.navigation.plugins.drawerfoldersections.fbshortcutsfoldersection.FacebookShortcutsFolderSection",
                "com.facebook.messaging.navigation.plugins.drawerfoldersections.subscriptionsfoldersection.SubscriptionsFolderSection",
                "com.facebook.messaging.marketplace.plugins.folder.navbarmenuitem.NavBarMenuItemImplementation",
                "com.facebook.messaging.communitymessaging.plugins.channelinvite.sharetofacebookbutton.ShareToFacebookButtonImplementation",
                "com.facebook.messaging.publicchats.plugins.externalsharehscrollbuttons.sharetofacebook.ShareToFacebookHScrollButtonImplementation",
            ).forEach { plugin -> pluginGates(plugin).forEach { alwaysReturn(false) } }
            profileButtonGates.forEach { before { whenFalse(valueOf(NavigationSettings.keepProfileButton)) { returnFalse() } } }
        }
    }
}

private val profileButtonGates = methods("profileButtonGates") {
    returns(Type.Boolean)
    calls {
        owner("com.facebook.messaging.profile.plugins.core.threadsettingsactionbutton.facebookprofile.ThreadSettingsFacebookProfileActionButton")
        name("<init>")
    }
}
