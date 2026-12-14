// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.baconreader

import app.reseam.patch.before
import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patches.redditclient.fixThumbnailsFor
import app.reseam.redditclient.bindings.Thumbnails

// The list, the post header and both widgets ask this before they show a post's thumbnail.
val fixThumbnails = fixThumbnailsFor(BACONREADER) {
    canShowThumbnail.before {
        param(0).set(linkThumbnail, Thumbnails.unescaped(param(0).field(linkThumbnail)))
    }
}

private val link = klass("com.onelouder.baconreader.reddit.Link")
private val linkThumbnail = link.field("thumbnail")
private val canShowThumbnail = klass("com.onelouder.baconreader.utils.Utils").method("canShowThumbnail")
