// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("FontFiles")

package app.reseam.fonts

import android.graphics.Typeface
import app.reseam.runtime.Export
import java.io.File
import java.util.WeakHashMap

private val builderFiles = WeakHashMap<Typeface.Builder, File>()
private val typefaceFiles = WeakHashMap<Typeface, File>()

internal fun fileOf(typeface: Typeface): File? = synchronized(typefaceFiles) { typefaceFiles[typeface] }

@Export(name = "createFromFile") fun createFromFile(file: File?): Typeface = Typeface.createFromFile(file).from(file)

@Export(name = "createFromPath") fun createFromFile(path: String?): Typeface = Typeface.createFromFile(path).from(path?.let(::File))

@Export
fun builderCreated(builder: Typeface.Builder, file: File) {
    synchronized(builderFiles) { builderFiles[builder] = file }
}

@Export fun build(builder: Typeface.Builder): Typeface? = builder.build()?.from(synchronized(builderFiles) { builderFiles[builder] })

@Export(name = "createStyle") fun create(family: Typeface?, style: Int): Typeface = Typeface.create(family, style).from(family?.let(::fileOf))

@Export(name = "createWeight")
fun create(family: Typeface?, weight: Int, italic: Boolean): Typeface = Typeface.create(family, weight, italic).from(family?.let(::fileOf))

private fun Typeface.from(file: File?): Typeface {
    if (file != null) synchronized(typefaceFiles) { typefaceFiles[this] = file }
    return this
}
