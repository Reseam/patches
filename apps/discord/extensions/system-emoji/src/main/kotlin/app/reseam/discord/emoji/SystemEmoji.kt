// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("SystemEmoji")

package app.reseam.discord.emoji

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.icu.lang.UCharacter
import android.icu.lang.UProperty
import app.reseam.discord.settings.DiscordSettings
import app.reseam.runtime.Export
import java.io.ByteArrayOutputStream
import java.io.InputStream

private val EMOJI_IMAGE = Regex("""emoji-([0-9a-f-]+)\.png""")
private const val SIZE = 96
private const val EMOJI_STYLE = 0xFE0F

@Export
fun open(assets: AssetManager, name: String): InputStream = systemEmoji(name) ?: assets.open(name)

@Export
fun openWithMode(assets: AssetManager, name: String, mode: Int): InputStream = systemEmoji(name) ?: assets.open(name, mode)

/** The phone's own image of the emoji in Discord's image [name], or null when its font has none. */
private fun systemEmoji(name: String): InputStream? {
    if (!DiscordSettings.systemEmoji.value) return null
    val codePoints = EMOJI_IMAGE.matchEntire(name)?.run { groupValues[1].split('-').map { it.toInt(16) } } ?: return null
    val emoji = emojiStyled(codePoints)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    return if (paint.hasGlyph(emoji)) paint.image(emoji) else null
}

// Discord's names leave out some of the selectors without which a symbol such as a heart is drawn as text.
private fun emojiStyled(codePoints: List<Int>) = buildString {
    codePoints.forEachIndexed { index, codePoint ->
        appendCodePoint(codePoint)
        val next = codePoints.getOrNull(index + 1)
        val styled = next != null && (next == EMOJI_STYLE || UCharacter.hasBinaryProperty(next, UProperty.EMOJI_MODIFIER))
        if (codePoint.isTextByDefault && !styled) appendCodePoint(EMOJI_STYLE)
    }
}

private val Int.isTextByDefault
    get() = UCharacter.hasBinaryProperty(this, UProperty.EMOJI) && !UCharacter.hasBinaryProperty(this, UProperty.EMOJI_PRESENTATION)

private fun Paint.image(emoji: String): InputStream {
    textSize = SIZE.toFloat()
    val drawn = bounds(emoji)
    textSize *= SIZE.toFloat() / maxOf(drawn.width(), drawn.height())
    val fitted = bounds(emoji)
    val image = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
    Canvas(image).drawText(emoji, SIZE / 2f - fitted.exactCenterX(), SIZE / 2f - fitted.exactCenterY(), this)
    return ByteArrayOutputStream().also { image.compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray().inputStream()
}

private fun Paint.bounds(text: String) = Rect().also { getTextBounds(text, 0, text.length, it) }
