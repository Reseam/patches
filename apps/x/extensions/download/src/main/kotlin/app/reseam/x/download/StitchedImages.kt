// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.download

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.net.Uri
import android.widget.Toast
import app.reseam.bundle.MediaKind
import app.reseam.bundle.openHttp
import app.reseam.bundle.saveMediaContent
import app.reseam.bundle.showToast
import app.reseam.x.settings.MediaSettings
import app.reseam.x.settings.XStrings
import java.io.OutputStream
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** Keeps the stitched bitmap within what a phone can hold and an image viewer opens. */
private const val MAX_PIXELS = 24_000_000.0
private const val MAX_SIDE = 16_384.0

internal enum class StitchDirection { LeftToRight, TopToBottom }

/** Saves the photos at [urls] as one image, stitched in [direction]. */
internal fun saveStitched(context: Context, urls: List<String>, direction: StitchDirection) {
    val png = urls.any { Uri.parse(it).getQueryParameter("format") == "png" }
    val (format, mime) = if (png) Bitmap.CompressFormat.PNG to "image/png" else Bitmap.CompressFormat.JPEG to "image/jpeg"
    val first = urls.first()
    val filename = postFileName(first, mime, "stitched") ?: "${mediaId(first)}_stitched.${if (png) "png" else "jpg"}"
    val started = context.saveMediaContent(MediaSettings.downloadFolder.value, filename, mime, MediaKind.IMAGE) { output ->
        stitch(urls.map(::fetchPhoto), direction, format, output)
        true
    }
    if (started) context.showToast(XStrings.downloadStarted, Toast.LENGTH_SHORT)
}

private fun fetchPhoto(url: String): ByteArray =
    openHttp(url) {
        connectTimeout = 15000
        readTimeout = 30000
        check(responseCode in 200..299) { "HTTP $responseCode fetching $url" }
        inputStream.use { it.readBytes() }
    }

/**
 * Draws [photos] as one image: side by side at the tallest one's height, or stacked at the widest
 * one's width, each scaled without cropping.
 */
private fun stitch(photos: List<ByteArray>, direction: StitchDirection, format: Bitmap.CompressFormat, output: OutputStream) {
    val across = direction == StitchDirection.LeftToRight
    val sizes = photos.map { bytes ->
        BitmapFactory.Options().apply { inJustDecodeBounds = true }.also { BitmapFactory.decodeByteArray(bytes, 0, bytes.size, it) }
    }
    val side = sizes.maxOf { if (across) it.outHeight else it.outWidth }.toDouble()
    val lengths = sizes.map { if (across) it.outWidth * side / it.outHeight else it.outHeight * side / it.outWidth }
    val total = lengths.sum()
    val scale = minOf(1.0, sqrt(MAX_PIXELS / (side * total)), MAX_SIDE / maxOf(side, total))
    val image = Bitmap.createBitmap(
        ((if (across) total else side) * scale).roundToInt(),
        ((if (across) side else total) * scale).roundToInt(),
        Bitmap.Config.ARGB_8888,
    )
    val canvas = Canvas(image)
    val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    var offset = 0f
    photos.forEachIndexed { index, bytes ->
        val length = (lengths[index] * scale).toFloat()
        val area = if (across) RectF(offset, 0f, offset + length, image.height.toFloat()) else RectF(0f, offset, image.width.toFloat(), offset + length)
        val shrink = min(sizes[index].outWidth / area.width(), sizes[index].outHeight / area.height()).toInt()
        val options = BitmapFactory.Options().apply { inSampleSize = Integer.highestOneBit(shrink.coerceAtLeast(1)) }
        val piece = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
        canvas.drawBitmap(piece, null, area, paint)
        piece.recycle()
        offset += length
    }
    image.compress(format, 95, output)
    image.recycle()
}
