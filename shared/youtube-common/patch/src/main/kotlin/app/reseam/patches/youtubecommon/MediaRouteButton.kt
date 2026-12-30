// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubecommon

import app.reseam.patch.klass

// androidx MediaRouteButton, which names itself in its log tag.
val mediaRouteButton = klass("media route button") {
    strings("MediaRouteButton")
    extends("android.view.View")
}
