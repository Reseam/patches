// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.reddit.swipes

import app.reseam.runtime.Export

/**
 * Takes a drag and moves nothing. It implements Reddit's own kotlin.jvm.functions.Function1, so this module stays off
 * the bundle's relocated stdlib.
 */
@Export
class IgnoredDrag : (Any?) -> Any? {
    override fun invoke(delta: Any?): Any? = null
}
