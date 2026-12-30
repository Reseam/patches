// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("DownloadAddress")

package app.reseam.tiktok.download

import app.reseam.runtime.Export
import com.ss.android.ugc.aweme.base.model.UrlModel
import com.ss.android.ugc.aweme.feed.model.Video

/** A post has no download address when its author turned downloads off; it still plays from one. */
@Export
fun orPlayAddress(address: UrlModel?, video: Video): UrlModel? =
    address ?: video.playAddrH264 ?: video.playAddr
