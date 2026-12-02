// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("Hdr")

package app.reseam.facebook.media

import android.content.pm.ActivityInfo
import android.view.Display
import android.view.Window
import app.reseam.facebook.settings.PlaybackSettings
import app.reseam.runtime.Export

@Export
fun setColorMode(window: Window, mode: Int) {
    val off = PlaybackSettings.disableHdr.value && mode == ActivityInfo.COLOR_MODE_HDR
    window.colorMode = if (off) ActivityInfo.COLOR_MODE_DEFAULT else mode
}

@Export
fun isHdr(display: Display): Boolean = !PlaybackSettings.disableHdr.value && display.isHdr

@Export
fun hdrCapabilities(display: Display): Display.HdrCapabilities? =
    if (PlaybackSettings.disableHdr.value) null else display.hdrCapabilities
