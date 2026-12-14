// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.download

import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point
import app.reseam.patches.tiktok.core.AWEME

// Picks a post's no-watermark address as the download source.
internal val cleanSource = method("cleanSource") { strings("tag_no_water") }

// The downloader's other source picker, which takes the watermarked address.
internal val watermarkedSource =
    method("watermarkedSource") {
        inClass(klass(cleanSource.owner))
        params(AWEME)
    }

// The API has no name-pattern query; the add...ToImage steps are the service's image watermarks.
internal val imageWatermarks =
    klass("com.ss.android.ugc.aweme.watermark.WaterMarkServiceImpl").methods("imageWatermarks") {
        custom { name.startsWith("add") && name.endsWith("ToImage") }
    }

internal val downloadPermission =
    klass("com.ss.android.ugc.aweme.feed.model.AwemeACLShare").method("getDownloadGeneral")

internal val preventDownload = klass(AWEME).method("isPreventDownload")

private val video = klass("com.ss.android.ugc.aweme.feed.model.Video")

// Both are missing when the author turned downloads off.
internal val downloadAddress = video.method("getDownloadAddr")

internal val noWatermarkAddress = video.method("getDownloadNoWatermarkAddr")

// Saving a comment's photo stamps the TikTok logo and the commenter's name, rendered into their own
// bitmap, onto a copy of the photo with its only drawBitmap call. The logo's placeholder names the
// method. The stamp has no method of its own, so skipping that one call is the narrowest change.
internal val commentPhotoSaved = method("commentPhotoSaved") { strings("[tiktok_logo]") }

internal val commentPhotoWatermark =
    commentPhotoSaved.point {
        invokeVirtual {
            owner("android.graphics.Canvas")
            name("drawBitmap")
        }
    }
