// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:Suppress("unused")
@file:JvmName("KeepPaused")

package app.reseam.tiktok.playback

import app.reseam.runtime.Export

// TikTok resumes the current video whenever its page comes back, even after the user paused it.
// Tapping the video plays it through the same resume call, synchronously, so a tap that ends without
// one paused it.
private var userPaused = false
private var tapping = false

@Export
fun tapStarted() {
    tapping = true
}

@Export
fun tapEnded() {
    if (tapping) userPaused = true
    tapping = false
}

/** True when this resume would restart a video the user paused. */
@Export
fun skipResume(): Boolean {
    if (tapping) {
        tapping = false
        userPaused = false
        return false
    }
    return userPaused
}

@Export
fun newVideoStarted() {
    userPaused = false
}
