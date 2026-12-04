// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.twitch.notifications

import app.reseam.patch.patch
import app.reseam.patches.bundle.sendOriginalFirebaseIdentity
import app.reseam.patches.twitch.TwitchPatchStrings
import app.reseam.patches.twitch.core.TWITCH
import app.reseam.patches.twitch.core.TWITCH_PACKAGE
import app.reseam.patches.twitch.core.TWITCH_SIGNATURE

val fixPushNotifications = patch(TwitchPatchStrings.fixPushNotifications) {
    description(TwitchPatchStrings.fixPushNotificationsDescription)
    compatibleWith(TWITCH)

    execute {
        sendOriginalFirebaseIdentity(TWITCH_PACKAGE, TWITCH_SIGNATURE)
    }
}
