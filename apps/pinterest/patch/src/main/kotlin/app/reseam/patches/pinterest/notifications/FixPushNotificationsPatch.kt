// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.pinterest.notifications

import app.reseam.patch.patch
import app.reseam.patches.bundle.sendOriginalFirebaseIdentity
import app.reseam.patches.pinterest.PinterestPatchStrings
import app.reseam.patches.pinterest.core.PINTEREST
import app.reseam.patches.pinterest.core.PINTEREST_PACKAGE
import app.reseam.patches.pinterest.core.PINTEREST_SIGNATURE

val fixPushNotifications = patch(PinterestPatchStrings.fixPushNotifications) {
    description(PinterestPatchStrings.fixPushNotificationsDescription)
    compatibleWith(PINTEREST)

    execute {
        sendOriginalFirebaseIdentity(PINTEREST_PACKAGE, PINTEREST_SIGNATURE)
    }
}
