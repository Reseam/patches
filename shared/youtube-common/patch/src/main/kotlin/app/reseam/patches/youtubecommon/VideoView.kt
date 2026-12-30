// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubecommon

import app.reseam.patch.Type
import app.reseam.patch.klass
import app.reseam.patch.method

/** The view that holds the video surface, sized to the video's aspect ratio inside the player. */
val videoViewLayout = method("video view layout") {
    inClass(klass("video view") { strings("Requested view is not supported.") })
    name("onLayout")
    params(Type.Boolean, Type.Int, Type.Int, Type.Int, Type.Int)
}
