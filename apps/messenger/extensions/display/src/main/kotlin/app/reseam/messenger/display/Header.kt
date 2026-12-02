// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("Header")

package app.reseam.messenger.display

import android.content.res.Configuration
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import app.reseam.bundle.color
import app.reseam.bundle.pickedFolderFiles
import app.reseam.messenger.settings.HeaderSettings
import app.reseam.runtime.Export
import java.io.File

private const val HEADER_FILE = "header"
private val pictureTypes = listOf("png", "jpg", "jpeg", "webp")
private val fontTypes = listOf("ttf", "otf")

// Read once: the header is drawn often, and its files only change from settings.
private val files: Map<String, Uri> by lazy {
    app.pickedFolderFiles(HeaderSettings.headerFolder.value)
        .filterKeys { it.substringBeforeLast('.').equals(HEADER_FILE, ignoreCase = true) }
        .mapKeys { (name) -> name.substringAfterLast('.').lowercase() }
}
private val picture by lazy { pictureTypes.firstNotNullOfOrNull(files::get)?.let(::loadPicture) }
private val font by lazy { fontTypes.firstNotNullOfOrNull(files::get)?.let(::loadFont) }

/** Your picture or words in place of the Messenger wordmark, at the wordmark's height. */
@Export
fun logo(wordmark: Drawable?): Drawable? {
    if (wordmark == null || !attached) return wordmark
    picture?.let { return it }
    val words = HeaderSettings.headerWords.value.trim()
    if (words.isEmpty()) return wordmark
    return WordsDrawable(words, wordmark.intrinsicHeight, color(), font ?: Typeface.DEFAULT_BOLD)
}

private fun color(): Int = when (HeaderSettings.headerColor.value) {
    "white" -> Color.WHITE
    "custom" -> HeaderSettings.customHeaderColor.color
    else -> if (app.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES) Color.WHITE else Color.BLACK
}

private fun loadPicture(uri: Uri): Drawable? = runCatching {
    app.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }?.let { BitmapDrawable(app.resources, it) }
}.getOrNull()

// Typeface needs a file path, so the font is copied into the app's cache first.
private fun loadFont(uri: Uri): Typeface? = runCatching {
    val copy = File(app.cacheDir, "reseam_header_font")
    app.contentResolver.openInputStream(uri)?.use { input -> copy.outputStream().use { input.copyTo(it) } }
    Typeface.createFromFile(copy)
}.getOrNull()

private class WordsDrawable(private val words: String, private val height: Int, color: Int, typeface: Typeface) : Drawable() {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        this.typeface = typeface
        textSize = height * 0.8f
    }

    override fun draw(canvas: Canvas) {
        val baseline = bounds.exactCenterY() - (paint.descent() + paint.ascent()) / 2
        canvas.drawText(words, bounds.left.toFloat(), baseline, paint)
    }

    override fun getIntrinsicWidth() = paint.measureText(words).toInt()

    override fun getIntrinsicHeight() = height

    override fun setAlpha(alpha: Int) {
        paint.alpha = alpha
    }

    override fun setColorFilter(filter: ColorFilter?) {
        paint.colorFilter = filter
    }

    @Deprecated("Deprecated in Android")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}
