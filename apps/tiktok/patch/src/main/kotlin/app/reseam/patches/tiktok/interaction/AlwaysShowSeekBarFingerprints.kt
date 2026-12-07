// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.interaction

import app.reseam.patch.Type
import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patches.tiktok.core.AWEME

private val videoControl = klass("com.ss.android.ugc.aweme.feed.model.VideoControl")

internal val feedVideoControl = klass(AWEME).method("getVideoControl")

// The feed seek bar shows only when the server marks a video both draggable and visible.
internal val seekBarVisibilityFlags =
    listOf("draftProgressBar", "showProgressBar").map(videoControl::field)

// Picks the bar's style while a video plays: visible from 30 seconds, otherwise transparent until
// touched. It is the controller's only boolean-to-int method.
internal val seekBarStyle =
    method("seekBarStyle") {
        inClass(
            klass("seekBarController") { strings("can not show seekbar, state: 2, can not drag") }
        )
        params(Type.Boolean)
        returns(Type.Int)
    }
