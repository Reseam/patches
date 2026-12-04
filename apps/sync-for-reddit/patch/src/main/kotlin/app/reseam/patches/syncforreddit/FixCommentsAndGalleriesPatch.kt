// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.syncforreddit

import app.reseam.patches.redditclient.answerThroughOkHttp
import app.reseam.patches.redditclient.fixCommentsAndGalleriesFor

val fixCommentsAndGalleries = fixCommentsAndGalleriesFor(SYNC_FOR_REDDIT, spoofClient) { answerThroughOkHttp() }
