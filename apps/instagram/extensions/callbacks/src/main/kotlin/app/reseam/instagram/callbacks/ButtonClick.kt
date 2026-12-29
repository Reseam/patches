// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.instagram.callbacks

// Instagram calls its own kotlin.jvm.functions, so this module stays off the bundle's relocated stdlib.
class ButtonClick(private val action: Runnable) : () -> Any? {
    override fun invoke(): Any? {
        action.run()
        return null
    }
}
