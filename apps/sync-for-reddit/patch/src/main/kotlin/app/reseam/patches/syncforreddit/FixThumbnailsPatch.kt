// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.syncforreddit

import app.reseam.patch.before
import app.reseam.patch.patch
import app.reseam.patches.redditclient.okHttpClientBuild
import app.reseam.syncforreddit.thumbnails.bindings.ThumbnailProxy

val fixThumbnails = patch(SyncForRedditPatchStrings.fixThumbnails) {
    description(SyncForRedditPatchStrings.fixThumbnailsDescription)
    compatibleWith(SYNC_FOR_REDDIT)

    execute {
        okHttpClientBuild.before { ThumbnailProxy.install(thisObject) }
    }
}
