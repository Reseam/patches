// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.hidelayout

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Outline
import android.util.LruCache
import android.view.View
import android.view.ViewOutlineProvider
import android.widget.ImageView
import app.reseam.bundle.Logger
import app.reseam.bundle.openHttp
import app.reseam.bundle.postToMainThread
import java.io.IOException
import java.util.concurrent.Executors

private const val TIMEOUT_MILLISECONDS = 10_000
private const val KEPT_PICTURES = 100

private val downloads = Executors.newFixedThreadPool(4)
private val pictures = LruCache<String, Bitmap>(KEPT_PICTURES)

internal class ChannelPicture(context: Context, url: String, emptyColor: Int) : ImageView(context) {
    init {
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        setBackgroundColor(emptyColor)
        clipToOutline = true
        outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) = outline.setOval(0, 0, view.width, view.height)
        }
        val known = pictures[url]
        if (known != null) setImageBitmap(known) else if (url.isNotEmpty()) downloads.execute { load(url) }
    }

    private fun load(url: String) {
        try {
            val picture = openHttp(url) {
                connectTimeout = TIMEOUT_MILLISECONDS
                readTimeout = TIMEOUT_MILLISECONDS
                inputStream.use(BitmapFactory::decodeStream)
            } ?: return
            pictures.put(url, picture)
            postToMainThread { setImageBitmap(picture) }
        } catch (error: IOException) {
            Logger.warn(error) { "Channel picture did not load" }
        }
    }
}
