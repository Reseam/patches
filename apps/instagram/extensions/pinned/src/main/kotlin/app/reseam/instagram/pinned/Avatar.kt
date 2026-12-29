// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.instagram.pinned

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.ShapeDrawable
import android.graphics.drawable.shapes.OvalShape

/** A person's round picture over Instagram's own empty one, which stays visible when no picture loads. */
internal fun avatar(context: Context, url: String, size: Int, ring: Int): Drawable {
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    context.getDrawable(emptyPicture())?.run {
        setBounds(0, 0, size, size)
        draw(Canvas(bitmap))
    }
    val empty = ShapeDrawable(OvalShape()).apply {
        intrinsicWidth = size
        intrinsicHeight = size
        paint.shader = BitmapShader(bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
    }
    return LayerDrawable(arrayOf(empty, photo(url, size, ring)))
}
