// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.fonts

import android.content.Context
import android.graphics.Typeface
import android.graphics.fonts.Font
import android.os.Build
import android.widget.Toast
import app.reseam.bundle.FileRequest
import app.reseam.bundle.showToast
import app.reseam.fonts.settings.FontSettings
import app.reseam.fonts.settings.FontStrings
import java.io.File
import java.io.IOException
import java.io.InputStream

// Pickers report font files under several types, and some only as generic binary data.
class FontRequest : FileRequest("font/*", "application/x-font-ttf", "application/x-font-otf", "application/font-sfnt", "application/octet-stream") {
    override fun read(context: Context, file: InputStream) = store(context, file)
}

private fun store(context: Context, file: InputStream) {
    val font = fontFile().also { it.parentFile!!.mkdirs() }
    val picked = File(font.parentFile, "font.picked")
    picked.outputStream().use(file::copyTo)
    if (!isFont(picked)) {
        picked.delete()
        context.showToast(FontStrings.fontFileUnreadable, Toast.LENGTH_SHORT)
        return
    }
    picked.renameTo(font)
    FontSettings.font.value = "custom"
    fontChanged()
}

private fun isFont(file: File): Boolean =
    try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) Font.Builder(file).build() else Typeface.createFromFile(file)
        FontData(map(file), 0)
        true
    } catch (_: IOException) {
        false
    } catch (_: RuntimeException) {
        false
    }
