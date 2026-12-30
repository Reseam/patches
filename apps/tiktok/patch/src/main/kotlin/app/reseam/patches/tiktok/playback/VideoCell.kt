// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.playback

import app.reseam.patch.klass
import app.reseam.patch.method

internal val videoCell = klass("com.ss.android.ugc.aweme.feed.adapter.VideoViewCell")

internal val videoSelected = videoCell.method("onPageSelected")

/** The cell's video, or null before TikTok has bound one. */
internal val videoOfCell = videoCell.method("getAweme")
