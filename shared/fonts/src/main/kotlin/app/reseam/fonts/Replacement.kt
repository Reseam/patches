// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.fonts

import android.content.res.AssetManager
import android.graphics.Typeface
import android.os.Build
import java.io.File
import java.nio.ByteBuffer

/** A font at each weight and slant, built from [base], which may already carry the weight. */
internal class Replacement(private val base: (Int) -> Typeface) {
    constructor(font: Typeface) : this({ font })

    private val styles = HashMap<Int, Typeface>()

    fun like(original: Typeface): Typeface =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            styled(original.weight, original.isItalic) { Typeface.create(it, original.weight, original.isItalic) }
        } else {
            styled(if (original.isBold) BOLD else NORMAL, original.isItalic) { Typeface.create(it, original.style) }
        }

    private fun styled(weight: Int, italic: Boolean, style: (Typeface) -> Typeface): Typeface =
        synchronized(styles) { styles.getOrPut(weight * 2 + if (italic) 1 else 0) { style(base(weight)) } }
}

internal fun systemFont() = Replacement(Typeface.DEFAULT)

internal fun fontFrom(file: File): Replacement =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        builtFont(map(file)) { Typeface.Builder(file) }
    } else {
        Replacement(Typeface.createFromFile(file))
    }

internal fun packedFont(assets: AssetManager, path: String): Replacement =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        builtFont(ByteBuffer.wrap(assets.open(path).use { it.readBytes() })) { Typeface.Builder(assets, path) }
    } else {
        Replacement(Typeface.createFromAsset(assets, path))
    }

private fun builtFont(data: ByteBuffer, builder: () -> Typeface.Builder): Replacement =
    if (FontData(data, 0).weightAxis) {
        Replacement { weight -> builder().setFontVariationSettings("'wght' $weight").setWeight(weight).build() }
    } else {
        Replacement(builder().build())
    }

private const val NORMAL = 400
private const val BOLD = 700
