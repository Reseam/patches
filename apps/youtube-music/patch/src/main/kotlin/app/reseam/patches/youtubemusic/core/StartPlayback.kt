// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubemusic.core

import app.reseam.patch.Type
import app.reseam.patch.method

// Starts playback of a song, album or playlist from the app.
val startPlayback = method("startPlayback") {
    strings("w_st")
    paramCount(2)
    returns(Type.Void)
}
