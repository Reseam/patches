// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.cast

import app.reseam.bundle.jsonObject
import app.reseam.runtime.ui.VectorImage
import org.json.JSONArray

internal object DeviceIcons {
    val tv =
        lucide(
            "M 17 2 L 12 7 L 7 2",
            "M 4 7 L 20 7 C 21.105 7 22 7.895 22 9 L 22 20 C 22 21.105 21.105 22 20 22 L 4 22 " +
                "C 2.895 22 2 21.105 2 20 L 2 9 C 2 7.895 2.895 7 4 7 Z",
        )
    val speaker =
        lucide(
            "M 6 2 L 18 2 C 19.105 2 20 2.895 20 4 L 20 20 C 20 21.105 19.105 22 18 22 L 6 22 " +
                "C 4.895 22 4 21.105 4 20 L 4 4 C 4 2.895 4.895 2 6 2 Z",
            "M 12 6 L 12.01 6",
            "M 16 14 C 16 16.209 14.209 18 12 18 C 9.791 18 8 16.209 8 14 C 8 11.791 9.791 10 12 10 C 14.209 10 16 11.791 16 14 Z",
            "M 12 14 L 12.01 14",
        )

    private fun lucide(vararg lines: String): VectorImage? {
        val stroke = jsonObject("width" to 2, "cap" to "round", "join" to "round")
        val paths = JSONArray(lines.map { jsonObject("data" to it, "stroke" to stroke) })
        return VectorImage.read(jsonObject("width" to 24, "height" to 24, "paths" to paths))
    }
}
