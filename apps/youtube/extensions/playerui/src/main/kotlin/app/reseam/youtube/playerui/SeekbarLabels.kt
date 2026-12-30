// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("SeekbarLabels")

package app.reseam.youtube.playerui

import android.view.View
import app.reseam.runtime.Export

/** YouTube can show the [container] once more after filling it. */
@Export
fun hideLabel(container: View) {
    container.post { container.visibility = View.GONE }
}
