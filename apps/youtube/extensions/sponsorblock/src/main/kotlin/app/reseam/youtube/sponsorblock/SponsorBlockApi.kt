// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-FileCopyrightText: 2026 ReVanced contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package app.reseam.youtube.sponsorblock

import app.reseam.youtube.settings.VideoSettings
import java.util.UUID

private val userIdLock = Any()

/** The user's own ID, or one made on first use. */
internal fun sponsorBlockUserId(): String =
    synchronized(userIdLock) {
        VideoSettings.sbPrivateUserId.value.trim().ifEmpty {
            "${UUID.randomUUID()}${UUID.randomUUID()}".replace("-", "").also { VideoSettings.sbPrivateUserId.value = it }
        }
    }
