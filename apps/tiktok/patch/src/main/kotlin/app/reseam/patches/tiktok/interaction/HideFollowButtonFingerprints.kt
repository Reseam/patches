// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.interaction

import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patches.tiktok.core.FEED_AVATAR

// The avatar assem's only method taking a ViewGroup sets the follow button's visibility.
internal val followButtonVisibility =
    method("followButtonVisibility") {
        inClass(klass("$FEED_AVATAR.FeedAvatarDefaultAssem"))
        hasParam("android.view.ViewGroup")
    }
