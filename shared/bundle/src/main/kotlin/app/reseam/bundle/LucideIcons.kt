// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.bundle

import app.reseam.runtime.ui.VectorImage
import org.json.JSONArray

/** A Lucide icon the runtime does not bring along, from the path data of its [lines]. */
fun lucideIcon(vararg lines: String): VectorImage? {
    val stroke = jsonObject("width" to 2, "cap" to "round", "join" to "round")
    val paths = JSONArray(lines.map { jsonObject("data" to it, "stroke" to stroke) })
    return VectorImage.read(jsonObject("width" to 24, "height" to 24, "paths" to paths))
}
