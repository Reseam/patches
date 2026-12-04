// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.baconreader

import app.reseam.patch.alwaysReturn
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patches.redditclient.fixImgurFor

// RapidAPI no longer takes BaconReader's key; imgur takes its client ID directly.
val fixImgur = fixImgurFor(BACONREADER) {
    imgurApi.alwaysReturn("https://api.imgur.com/3/")
}

private val imgurApi = klass("com.onelouder.baconreader.imageutils.ImgurV3Constants").method("getBaseURL")
