// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.compose

import app.reseam.runtime.Export

/** Toggles a [button] of a profile's menu. The patch emits the body. */
@Export
class MediaFilterClick(@JvmField val button: Any?) : () -> Unit? {
    @Export override external fun invoke(): Unit?
}
