// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.core

/** Field numbers of the navigation endpoint extensions that patches read and write. */
object Endpoints {
    /** The command of an element, which holds one of the others. */
    const val COMMAND = 169495254
    const val BROWSE = 48687626
    const val BROWSE_ID = 2
    const val BROWSE_PARAMS = 3
    const val WATCH = 48687757
    const val WATCH_VIDEO_ID = 1
    const val WATCH_PLAYLIST_ID = 2
    const val WATCH_START_SECONDS = 7
    const val WATCH_END_SECONDS = 8
    const val WATCH_PARAMS = 9
    const val REEL_WATCH = 139608561
    const val PLAYLIST_EDIT = 60666189
    const val LIKE = 63158558
    const val SIGN_IN = 49706687
    const val SAVE_IMAGE = 254834803
    const val SAVE_IMAGE_URL = 1
    const val SYSTEM_SHARE = 106983893
}
