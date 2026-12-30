// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.themes

import app.reseam.runtime.ui.VectorImage
import org.json.JSONArray
import org.json.JSONObject

private const val LEFT_HALF = "M 12 1 C 5.925 1 1 5.925 1 12 C 1 18.075 5.925 23 12 23 Z"
private const val RIGHT_HALF = "M 12 1 C 18.075 1 23 5.925 23 12 C 23 18.075 18.075 23 12 23 Z"
private const val CIRCLE = "M 12 1 C 5.925 1 1 5.925 1 12 C 1 18.075 5.925 23 12 23 C 18.075 23 23 18.075 23 12 C 23 5.925 18.075 1 12 1 Z"

internal val MORE: VectorImage = image(line("M 12 5 L 12 5.01 M 12 12 L 12 12.01 M 12 19 L 12 19.01", 3))

internal fun swatch(left: Int, right: Int): VectorImage =
    image(fill(LEFT_HALF, left), fill(RIGHT_HALF, right), line(CIRCLE, 1))

private fun image(vararg paths: JSONObject): VectorImage =
    VectorImage.read(JSONObject().put("width", 24).put("height", 24).put("paths", JSONArray(paths)))!!

private fun fill(data: String, color: Int) =
    JSONObject().put("data", data).put("fill", JSONObject().put("paint", formatColor(color)).put("evenOdd", false))

private fun line(data: String, width: Int) =
    JSONObject().put("data", data).put("stroke", JSONObject().put("width", width).put("cap", "round").put("join", "round"))
