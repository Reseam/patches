// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.compose

import app.reseam.runtime.Export

/** Closes a post's options sheet through its [onEvent] and opens the translation of the post. The patch emits the body. */
@Export
class TranslateClick(@JvmField val onEvent: (Any?) -> Any?, @JvmField val options: Any?) : () -> Unit? {
    @Export override external fun invoke(): Unit?
}
