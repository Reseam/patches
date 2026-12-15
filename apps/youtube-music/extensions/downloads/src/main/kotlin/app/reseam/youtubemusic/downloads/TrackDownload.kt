// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtubemusic.downloads

import app.reseam.youtube.core.Proto

private const val ACTION_TYPE = 1
private const val ACTION_TARGET = 2
private const val ACTION_OPTIONS = 3
private const val TYPE_UPDATE = 4L

private const val OPTIONS_PRIORITY = 1
private const val OPTIONS_TRACK = 369956688
private const val PRIORITY_MANUAL = -5L

private const val TRACK_ADDED = 6
private const val TRACK_REMOVED = 7

// The entity key of PPSV, the list the app keeps single downloaded songs in.
private const val SINGLE_TRACKS = "EgRQUFNWIBgoAQ%3D%3D"

internal fun trackDownload(videoId: String): ByteArray = singleTracksUpdate(Proto.Writer().string(TRACK_ADDED, videoId))

internal fun trackRemoval(videoId: String): ByteArray = singleTracksUpdate(Proto.Writer().string(TRACK_REMOVED, videoId))

private fun singleTracksUpdate(track: Proto.Writer): ByteArray =
    Proto.Writer()
        .number(ACTION_TYPE, TYPE_UPDATE)
        .string(ACTION_TARGET, SINGLE_TRACKS)
        .message(ACTION_OPTIONS, Proto.Writer().number(OPTIONS_PRIORITY, PRIORITY_MANUAL).message(OPTIONS_TRACK, track))
        .toByteArray()
