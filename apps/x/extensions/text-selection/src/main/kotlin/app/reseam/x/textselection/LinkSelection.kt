// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("LinkSelection")

package app.reseam.x.textselection

import app.reseam.runtime.Export

private var selecting = false

@Export
fun started() {
    selecting = true
}

@Export
fun ended() {
    selecting = false
}

@Export fun isSelecting(): Boolean = selecting
