// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.playback

import app.reseam.patch.MethodTarget
import app.reseam.patch.Type
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.point

private val playerRefreshRate =
    method("playerRefreshRate") {
        inClass(klass("com.ss.android.ugc.aweme.feed.controller.PlayerController"))
        accesses { name("preferredRefreshRate") }
    }

private val startupRefreshRate =
    method("startupRefreshRate") { strings("setRefreshRateIfNeeded preferredRefreshRate:") }

// The rate each method writes into the window attributes. A field-write point: the player's write
// sits in its first-frame handler, and the rate comes from the video's frame rate, which other
// checks read too. Not the Window.setAttributes call, which Allow screenshots rewrites.
private fun MethodTarget.preferredRateWrite() =
    point {
            field {
                owner($$"android.view.WindowManager$LayoutParams")
                name("preferredRefreshRate")
            }
        }
        .captureArgumentAs("rate", 1, Type.Float)

internal val playerRateWrite = playerRefreshRate.preferredRateWrite()

internal val startupRateWrite = startupRefreshRate.preferredRateWrite()
