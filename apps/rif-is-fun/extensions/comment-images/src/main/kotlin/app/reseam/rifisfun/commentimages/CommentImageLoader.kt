// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.rifisfun.commentimages

import android.content.Context
import android.graphics.ImageDecoder
import android.graphics.drawable.Drawable
import android.util.LruCache
import app.reseam.bundle.Logger
import app.reseam.bundle.dpToPx
import app.reseam.bundle.openHttp
import app.reseam.bundle.postToMainThread
import java.io.IOException
import java.nio.ByteBuffer
import java.util.concurrent.Executors
import kotlin.math.min

private const val MAX_HEIGHT_DP = 240

/** Loads comment images off the main thread and keeps the last ones for scrolling back. */
internal object CommentImageLoader {
    private val loaded = LruCache<String, Drawable>(40)
    private val downloads = Executors.newFixedThreadPool(3)

    /** Calls [show] on the main thread, at once for a kept image. A failed image keeps its link. */
    fun load(context: Context, address: String, show: (Drawable) -> Unit) {
        loaded[address]?.let { return show(it) }
        val screen = context.resources.displayMetrics
        val maxHeight = context.resources.dpToPx(MAX_HEIGHT_DP)
        downloads.execute {
            try {
                val image = decode(download(address), screen.widthPixels * 2 / 3, maxHeight)
                postToMainThread {
                    loaded.put(address, image)
                    show(image)
                }
            } catch (error: IOException) {
                Logger.warn(error) { "Comment image $address did not load" }
            }
        }
    }

    private fun download(address: String): ByteBuffer = openHttp(address) { ByteBuffer.wrap(inputStream.readBytes()) }

    private fun decode(bytes: ByteBuffer, maxWidth: Int, maxHeight: Int): Drawable {
        val image = ImageDecoder.decodeDrawable(ImageDecoder.createSource(bytes)) { decoder, info, _ ->
            val scale = min(maxWidth.toFloat() / info.size.width, maxHeight.toFloat() / info.size.height)
            decoder.setTargetSize((info.size.width * scale).toInt(), (info.size.height * scale).toInt())
        }
        image.setBounds(0, 0, image.intrinsicWidth, image.intrinsicHeight)
        return image
    }
}
