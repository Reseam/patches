// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("CustomEmojis")

package app.reseam.instagram.emoji

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.text.SpannableString
import android.text.Spanned
import app.reseam.bundle.Logger
import app.reseam.bundle.decodeImage
import app.reseam.bundle.pickedFolderFiles
import app.reseam.instagram.settings.InteractionSettings
import app.reseam.runtime.Export
import java.io.IOException
import java.util.concurrent.Executors

private const val MAX_EMOJIS = 200
private const val MAX_SIDE = 128
private const val MAX_WIDTH_PER_HEIGHT = 4

private class Emojis(val images: Map<String, Bitmap>) {
    val pattern = images.keys.joinToString("|", ":(", "):", transform = Regex::escape).toRegex(RegexOption.IGNORE_CASE)
}

private val loader = Executors.newSingleThreadExecutor()

@Volatile private var emojis: Emojis? = null

@Export
fun load(context: Context) {
    val app = context.applicationContext
    loader.execute {
        val files = app.pickedFolderFiles(InteractionSettings.emojiFolder.value).entries.sortedBy { it.key }
        val images = files.asSequence()
            .mapNotNull { (file, uri) -> decode(app, uri)?.let { file.substringBeforeLast('.').lowercase() to it } }
            .take(MAX_EMOJIS)
            .toMap()
        emojis = if (images.isEmpty()) null else Emojis(images)
    }
}

@Export
fun draw(message: CharSequence): CharSequence {
    val known = emojis ?: return message
    // Ignoring case can match letters that lowercase to something else, so a match may have no image.
    val found = known.pattern.findAll(message).mapNotNull { name -> known.images[name.groupValues[1].lowercase()]?.let { name.range to it } }.toList()
    if (found.isEmpty()) return message
    return SpannableString(message).apply {
        for ((range, image) in found) setSpan(EmojiSpan(image), range.first, range.last + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
    }
}

private fun decode(context: Context, uri: Uri): Bitmap? =
    try {
        // A picture wider than its message would push the text out of it.
        context.decodeImage(uri, MAX_SIDE).takeIf { it.width <= it.height * MAX_WIDTH_PER_HEIGHT }
    } catch (error: IOException) {
        Logger.warn(error) { "Skipped an emoji image" }
        null
    }
