// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.interaction

import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patches.tiktok.core.FEED_AVATAR
import app.reseam.patches.tiktok.core.VIDEO_ITEM_PARAMS

internal val storyRingBind =
    method("storyRingBind") {
        inClass(klass("$FEED_AVATAR.FeedAvatarSocialPublishAssem"))
        params(VIDEO_ITEM_PARAMS)
    }
