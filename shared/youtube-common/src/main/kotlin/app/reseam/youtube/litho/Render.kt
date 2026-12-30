// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.litho

import java.lang.ref.WeakReference
import java.util.concurrent.atomic.AtomicReference

/** What a thread renders. A [part] keeps what it rendered until it is told to drop it. Renders that share a [target] render together. */
internal class Render(val target: Any, val part: WeakReference<AtomicReference<Any?>>? = null, val again: () -> Unit) {
    fun arrived() {
        part?.get()?.set(null)
    }
}
