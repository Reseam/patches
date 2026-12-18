// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.compose

import app.reseam.runtime.Export

// The factory and update functions X's AndroidView calls for the account location. The patch emits the bodies.

@Export
class LocationFactory : (Any?) -> Any? {
    @Export override external fun invoke(context: Any?): Any?
}

@Export
class LocationUpdate(@JvmField val post: Any?) : (Any?) -> Unit? {
    @Export override external fun invoke(view: Any?): Unit?
}
