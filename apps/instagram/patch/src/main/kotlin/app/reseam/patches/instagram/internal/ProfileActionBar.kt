// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.internal

import app.reseam.patch.method
import app.reseam.patches.instagram.core.USER_SESSION
import app.reseam.patches.instagram.core.userModel

internal val profileActionBar = method("profileActionBar") {
    literals("is_muse_banner_on_profile".hashCode().toLong(), "show_blue_badge_on_main_profile".hashCode().toLong())
    hasParam(USER_SESSION)
}

internal val signedInUser = method("signedInUser") {
    calledBy(profileActionBar)
    params(USER_SESSION)
    returns(userModel.descriptor)
}
