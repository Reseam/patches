// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.syncforreddit

import app.reseam.patch.Type
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.point
import app.reseam.patches.redditclient.fixShareLinksFor
import app.reseam.patches.redditclient.openLinksThrough

val fixShareLinks = fixShareLinksFor(SYNC_FOR_REDDIT, spoofClient) { openLinksThrough(openLink) }

private val openLink = klass("com.laurencedawson.reddit_sync.ui.activities.IntentActivity")
    .method("onCreate")
    .point { invokeStatic { params(Type.Context, Type.String); returns(Type.Boolean) } }
    .callee()
