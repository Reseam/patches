// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.playback

import app.reseam.patch.MethodTarget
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

// A call redirect needs the call site itself: the one Window.setAttributes call applying the rate.
private fun MethodTarget.windowAttributesUpdate() = point {
    invokeVirtual {
        owner("android.view.Window")
        name("setAttributes")
    }
}

internal val playerWindowAttributes = playerRefreshRate.windowAttributesUpdate()

internal val startupWindowAttributes = startupRefreshRate.windowAttributesUpdate()
