// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("HdrVideo")

package app.reseam.instagram.hdr

import android.os.Build
import android.view.SurfaceView
import android.view.View
import app.reseam.runtime.Export

private const val NO_EXTRA_BRIGHTNESS = 1f

@Export
fun limitBrightness(video: View?) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
        (video as? SurfaceView)?.setDesiredHdrHeadroom(NO_EXTRA_BRIGHTNESS)
    }
}
