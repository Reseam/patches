// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.instagram.callbacks

class LithoClick(private val action: Runnable) : (Any?) -> Any? {
    override fun invoke(event: Any?): Any? {
        action.run()
        return null
    }
}
