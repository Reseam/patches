// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.syncforreddit

import app.reseam.patch.Type
import app.reseam.patch.method
import app.reseam.patch.point
import app.reseam.patch.redirectTo
import app.reseam.patches.redditclient.fixImgurFor
import app.reseam.redditclient.bindings.Imgur

val fixImgur = fixImgurFor(SYNC_FOR_REDDIT) {
    imgurId.point { string(DASH) }.next { arrayRead() }.redirectTo(Imgur.idPart)
}

private const val DASH = "\\-"

private val imgurId = method("imgurId") {
    strings("_d", DASH, "`")
    params(Type.String)
    returns(Type.String)
}
