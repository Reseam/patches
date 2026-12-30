// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("InstantsGallery")

package app.reseam.instagram.instants

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.media.ThumbnailUtils
import android.net.Uri
import android.view.View
import app.reseam.bundle.Logger
import app.reseam.bundle.decodeImage
import app.reseam.bundle.dpToPx
import app.reseam.bundle.postToMainThread
import app.reseam.bundle.showToast
import app.reseam.instagram.settings.InstagramStrings
import app.reseam.runtime.Export
import app.reseam.runtime.Reseam
import java.io.IOException
import kotlin.concurrent.thread

private const val MAX_SIDE = 2048
private const val PREVIEW_DP = 96

private val button = InstantsButton<Bitmap> { photo, onCamera ->
    val side = resources.dpToPx(PREVIEW_DP)
    val preview = photo?.let { BitmapDrawable(resources, ThumbnailUtils.extractThumbnail(it, side, side)).apply { setBounds(0, 0, side, side) } }
    visibility = if (onCamera) View.VISIBLE else View.GONE
    text = if (photo == null) InstagramStrings.instantsChoosePhoto else InstagramStrings.instantsRemovePhoto
    setCompoundDrawablesRelative(null, preview, null, null)
}

@Export
fun attach(screen: Any, root: View, page: Enum<*>, activity: Activity) =
    button.attach(screen, root, page) {
        compoundDrawablePadding = resources.dpToPx(6)
        setOnClickListener { if (button.content == null) pickPhoto(activity) else button.content = null }
    }

@Export fun showPage(page: Enum<*>) = button.showPage(page)

@Export fun detach(screen: Any?) = button.detach(screen)

/** The picked photo in the shape of [captured], once. Null sends what the camera saw. */
@Export
fun take(captured: Bitmap): Bitmap? =
    button.content?.let { picked ->
        button.content = null
        ThumbnailUtils.extractThumbnail(picked, captured.width, captured.height)
    }

private fun pickPhoto(activity: Activity) = Reseam.openFile(activity, listOf("image/*")) { load(activity.applicationContext, it) }

private fun load(context: Context, uri: Uri) {
    val screen = button.screen
    thread {
        val picked =
            try {
                context.decodeImage(uri, MAX_SIDE)
            } catch (error: IOException) {
                Logger.error(error) { "Could not read the picked photo" }
                context.showToast(InstagramStrings.instantsPhotoUnreadable)
                return@thread
            }
        postToMainThread { if (screen === button.screen) button.content = picked }
    }
}
