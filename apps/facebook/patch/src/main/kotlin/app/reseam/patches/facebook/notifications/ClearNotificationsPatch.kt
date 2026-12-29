// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.notifications

import app.reseam.facebook.settings.FacebookStrings
import app.reseam.facebook.settings.NotificationSettings
import app.reseam.patch.Type
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FacebookSettingsPages
import app.reseam.patches.facebook.core.facebookSettings
import app.reseam.patches.facebook.core.signatureCheck

val clearNotifications = patch(FacebookPatchStrings.clearNotifications) {
    description(FacebookPatchStrings.clearNotificationsDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck, notificationsTab)
    settings(facebookSettings, section(FacebookSettingsPages.Navigation, FacebookStrings.sectionNotifications, NotificationSettings.clearAllNotifications))

    execute {
        // The newer tab Facebook tests keeps its notifications in a list that can't lose single rows.
        gate(NotificationSettings.clearAllNotifications) { newerTab.alwaysReturn(false) }
    }
}

// Decides the tab and its list together.
private val newerTab = klass("com.facebook.notifications.fragmentfactory.NotificationsFragmentFactory").method("inject")
    .point { invokeStatic { params(Type.Context); returns(Type.Boolean) } }
    .callee("newerTab")
