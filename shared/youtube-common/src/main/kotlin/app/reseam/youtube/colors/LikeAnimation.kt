// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.colors

import android.graphics.ColorFilter
import android.graphics.LightingColorFilter
import android.graphics.Paint
import android.view.View
import app.reseam.runtime.Export
import java.util.Collections
import java.util.WeakHashMap

private const val WHITE = 0xFFFFFF
private const val BLACK = 0
private const val ADDRESS = "animated_like_icon"
private val NAMES = listOf("LKE_", "Like-Watch", "LikeAnimation")

/** The like button is an animation that brings its own colors, one for each theme. */
object LikeAnimation {
    private enum class Outline(val inColor: (Int) -> ColorFilter) {
        WHITE_LINES({ LightingColorFilter(it, BLACK) }),
        BLACK_LINES({ LightingColorFilter(WHITE, it) }),
    }

    private val outlines = Collections.synchronizedMap(WeakHashMap<Any, Outline>())
    private val colored = Collections.newSetFromMap(WeakHashMap<View, Boolean>())

    /** [source] is the address of the [animation], or its text, which starts with its name. */
    @Export
    @JvmStatic
    fun loaded(source: String?, animation: Any?) {
        if (source == null || animation == null) return
        val name = if (source.startsWith("{")) source.substringAfter("\"nm\":\"").substringBefore('"') else source
        if (ADDRESS !in name && NAMES.none(name::startsWith)) return
        outlines[animation] = if (name.contains("dark", ignoreCase = true)) Outline.WHITE_LINES else Outline.BLACK_LINES
    }

    /** Draws [view] in [color] while the [animation] it shows is the like button's. */
    fun color(view: View, animation: Any, color: Int) {
        val outline = outlines[animation]
        if (outline != null) {
            colored += view
            view.setLayerType(View.LAYER_TYPE_HARDWARE, Paint().apply { colorFilter = outline.inColor(color) })
        } else if (colored.remove(view)) view.setLayerType(View.LAYER_TYPE_NONE, null)
    }
}
