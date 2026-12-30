// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.inbox

import app.reseam.messenger.settings.ChatsSettings
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.patch.Type
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.USER_SESSION
import app.reseam.patches.messenger.core.disablePlugin
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.pluginOverrides
import app.reseam.patches.messenger.core.signatureCheck

private const val CONCURRENT_MAP = "java.util.concurrent.ConcurrentMap"

// Rows of active people, and prompts to turn on Active Status to see them.
private val ACTIVE_NOW_PLUGINS = listOf(
    "com.facebook.messaging.tray.plugins.loader.presence.TrayPresenceLoaderImpl",
    "com.facebook.messaging.tray.plugins.loader.groupswithactivemembers.TrayGroupsWithActiveMembersLoaderImpl",
    "com.facebook.messaging.highlightstab.activenow.plugins.buttons.entrypointstoriestab.ActiveNowButtonStoriesTab",
    "com.facebook.messaging.montage.viewer.activenowmidcard.plugins.storymidcard.ActiveNowStoryMidCardProviderImplementation",
    "com.facebook.messaging.inbox2.activenow.upsell.plugins.banner.impl.ActiveNowUpsellBannerImplementation",
    "com.facebook.messaging.inbox2.activenow.upsell.plugins.groupmembership.impl.ActiveNowUpsellGroupMembershipImplementation",
    "com.facebook.messaging.inbox2.activenow.upsell.plugins.inboxtray.impl.ActiveNowUpsellInboxTrayImplementation",
)

val hideOnlineStatus = patch(MessengerPatchStrings.hideOnlineStatus) {
    description(MessengerPatchStrings.hideOnlineStatusDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck, pluginOverrides)
    settings(messengerSettings, section(MessengerSettingsPages.Chats, MessengerStrings.sectionChats, ChatsSettings.hideOnlineStatus))

    execute {
        ACTIVE_NOW_PLUGINS.forEach { disablePlugin(it, ChatsSettings.hideOnlineStatus) }
        // Every screen asks one of these managers, and shows nothing about others when Active Status is off. Reporting
        // your own status reads the stored switch instead.
        gate(ChatsSettings.hideOnlineStatus) {
            presenceManagers.forEach { manager ->
                method("activeStatusOn") { inClass(manager); flags(AccessFlags.PUBLIC); params(); returns(Type.Boolean) }.alwaysReturn(false)
                method("mayReadPresence") { inClass(manager); params(USER_SESSION); returns(Type.Boolean) }.alwaysReturn(false)
                method("onlineUsers") { inClass(manager); params(); returns(Type.ArrayList) }.before { returnValue(newInstance(Type.ArrayList)) }
                method("presenceByUser") { inClass(manager); params(); returns(CONCURRENT_MAP) }
                    .before { returnValue(newInstance("java.util.concurrent.ConcurrentHashMap")) }
            }
        }
    }
}

// Messenger's config picks one of the two.
private val presenceManagers = listOf("DefaultPresenceManager", "PresenceManagerV2").map { klass("com.facebook.presence.$it") }
