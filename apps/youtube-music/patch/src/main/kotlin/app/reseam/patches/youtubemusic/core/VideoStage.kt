// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubemusic.core

import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.klass
import app.reseam.patch.methods

// The player broadcasts this event at each stage of a video. The video-ID hook YouTube uses reads it
// on the watch screen, which is gone while only the playback service runs, such as after the app is
// closed or on Android Auto. Its first response and nonce are the video's, the second ones an ad's.
private val videoStageEvent = klass("videoStageEvent") { strings("VideoStageEvent{stage=") }

val videoStageEventConstructor = videoStageEvent.methods("videoStageEventConstructor") {
    flags(AccessFlags.CONSTRUCTOR)
    custom { !isStatic }
}.single { true }
