// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.compose

import app.reseam.runtime.Export

/** Takes the touches on a timeline's scrollbar. The patch emits the body. */
@Export
class ScrollbarTouch(@JvmField val list: Any?) : (Any?) -> Any? {
    @Export override external fun invoke(event: Any?): Any?
}
