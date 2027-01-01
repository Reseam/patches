// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("Fonts")

package app.reseam.fonts

import android.app.Activity
import android.app.Application
import android.graphics.Paint
import android.graphics.Typeface
import android.widget.TextView
import app.reseam.fonts.settings.FontSettings
import app.reseam.runtime.Export
import java.io.File
import java.util.WeakHashMap

// AndroidX copies a font resource to such a file on Android 7.
private const val RESOURCE_COPY = ".font"

private lateinit var app: Application
private val dataDir by lazy { app.dataDir.canonicalPath + File.separator }

/** What replaces the app's font while the settings leave it alone. */
private var byDefault: () -> Replacement? = { null }

@Volatile private var replacement: Replacement? = null
@Volatile private var decided = false
private val replaced = WeakHashMap<Typeface, Typeface>()

@Export
fun init(application: Application) {
    app = application
}

@Export
fun useSystemFont(application: Application) {
    byDefault = ::systemFont
    init(application)
}

@Export
fun usePackedFont(application: Application, asset: String) {
    byDefault = { packedFont(application.assets, asset) }
    init(application)
}

@Export fun pickFont(activity: Activity) = FontRequest().start(activity)

@Export(name = "paintTypeface") fun setTypeface(paint: Paint, typeface: Typeface?): Typeface? = paint.setTypeface(typeface(typeface))

@Export(name = "viewTypeface") fun setTypeface(view: TextView, typeface: Typeface?) = view.setTypeface(typeface(typeface))

@Export(name = "viewTypefaceStyle") fun setTypeface(view: TextView, typeface: Typeface?, style: Int) = view.setTypeface(typeface(typeface), style)

/** The typeface to draw with instead of [typeface]: the chosen font at its weight and slant, for text fonts only. */
@Export
fun typeface(typeface: Typeface?): Typeface? {
    val replacement = replacement() ?: return typeface
    val original = typeface ?: Typeface.DEFAULT
    return synchronized(replaced) {
        replaced.getOrPut(original) {
            (if (isText(original)) replacement.like(original) else original)
                .also { replaced[it] = it }
        }
    }
}

internal fun fontFile(): File = File(app.filesDir, "reseam/font")

/** Fonts the app downloads into its storage style content, such as the text creators put on videos. */
internal fun isContentFont(file: File): Boolean = file.canonicalPath.startsWith(dataDir) && !file.name.startsWith(RESOURCE_COPY)

/** Drops what was resolved for the old font, so text created from now on uses the new one. */
internal fun fontChanged() {
    synchronized(replaced) {
        replaced.clear()
        decided = false
    }
}

private fun replacement(): Replacement? {
    if (decided) return replacement
    // Settings read as their defaults until the app starts, so nothing is decided before then.
    if (!::app.isInitialized) return null
    return synchronized(replaced) {
        if (!decided) {
            replacement = when (FontSettings.font.value) {
                "system" -> systemFont()
                "custom" -> fontFile().takeIf(File::exists)?.let(::fontFrom)
                else -> byDefault()
            }
            decided = true
        }
        replacement
    }
}
