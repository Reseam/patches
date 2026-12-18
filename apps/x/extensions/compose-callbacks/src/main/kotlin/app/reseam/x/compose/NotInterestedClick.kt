// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.compose

import app.reseam.runtime.Export

/** Tells the video player, through its [onEvent], that the user is not interested in the video. The patch emits the body. */
@Export
class NotInterestedClick(@JvmField val onEvent: Any?) : () -> Unit? {
    @Export override external fun invoke(): Unit?
}
