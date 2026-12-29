// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.compose

import app.reseam.runtime.Export

/** Draws the copy link button's icon with [modifier]. The patch emits the body. */
@Export
class CopyLinkIcon(@JvmField val modifier: Any?) : (Any?, Any?) -> Unit? {
    @Export override external fun invoke(composer: Any?, changed: Any?): Unit?
}
