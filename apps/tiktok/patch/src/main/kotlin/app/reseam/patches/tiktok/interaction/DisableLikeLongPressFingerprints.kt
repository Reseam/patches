// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.interaction

import app.reseam.patch.Type
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.method

private val likeLongPress = method("likeLongPress") { strings("filter disable long press") }

// The long-press check has no strings; it is the only static no-argument boolean the handler calls.
internal val likeLongPressEnabled =
    method("likeLongPressEnabled") {
        calledBy(likeLongPress)
        flags(AccessFlags.STATIC)
        params()
        returns(Type.Boolean)
    }
