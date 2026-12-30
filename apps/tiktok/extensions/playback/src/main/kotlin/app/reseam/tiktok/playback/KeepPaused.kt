// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("KeepPaused")

package app.reseam.tiktok.playback

import app.reseam.runtime.Export

private var pausedByUser = false

@Export
fun videoPaused() {
    pausedByUser = true
}

@Export
fun videoStarted() {
    pausedByUser = false
}

@Export fun isPaused(): Boolean = pausedByUser
