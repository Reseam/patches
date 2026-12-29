// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.notifications

import app.reseam.facebook.settings.FacebookStrings
import app.reseam.facebook.settings.NotificationSettings
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FacebookSettingsPages
import app.reseam.patches.facebook.core.facebookSettings
import app.reseam.patches.facebook.core.signatureCheck

val markNotificationsRead = patch(FacebookPatchStrings.markNotificationsRead) {
    description(FacebookPatchStrings.markNotificationsReadDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck, notificationsTab)
    settings(facebookSettings, section(FacebookSettingsPages.Navigation, FacebookStrings.sectionNotifications, NotificationSettings.markAllAsRead))
}
