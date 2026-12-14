// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.syncforreddit

import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patches.redditclient.okHttpClientBuild
import app.reseam.redditclient.bindings.Thumbnails
import app.reseam.syncforreddit.thumbnails.bindings.ThumbnailProxy

val fixThumbnails = patch(SyncForRedditPatchStrings.fixThumbnails) {
    description(SyncForRedditPatchStrings.fixThumbnailsDescription)
    compatibleWith(SYNC_FOR_REDDIT)

    execute {
        okHttpClientBuild.before { ThumbnailProxy.install(thisObject) }
        postThumbnail.after { whenNotNull(result) { returnValue(Thumbnails.unescaped(result)) } }
    }
}

private val postThumbnail = method("postThumbnail") {
    strings("thumbs.redditmedia.com")
    params("org.json.JSONObject")
    returns(Type.String)
}
