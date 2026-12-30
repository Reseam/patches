// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("PhotoText")

package app.reseam.x.postfilters

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import app.reseam.bundle.openHttp
import app.reseam.runtime.Export
import app.reseam.x.api.RemoteLookup
import app.reseam.x.api.eachAlone

private const val PHOTO_SIZE = "medium"
private const val TIMEOUT_MS = 8_000

private lateinit var appContext: Context

private val recognizer by lazy { newRecognizer(appContext) }

private val texts = RemoteLookup("Photo text", ::eachAlone) { photos: List<String> -> photos.associateWith(::read) }

/** The text recognizer of X's photo editor. */
@Export external fun newRecognizer(context: Context): Any

@Export external fun readText(recognizer: Any, photo: Bitmap): String

internal fun initPhotoText(context: Context) {
    appContext = context
}

internal fun textIn(photoUrls: Set<String>, waitMs: Long): Map<String, String> = texts.get(photoUrls, waitMs)

private fun read(photoUrl: String): String {
    val photo = openHttp("$photoUrl?name=$PHOTO_SIZE") {
        connectTimeout = TIMEOUT_MS
        readTimeout = TIMEOUT_MS
        inputStream.use(BitmapFactory::decodeStream)
    }
    return try {
        readText(recognizer, checkNotNull(photo) { "$photoUrl is not a photo" })
    } finally {
        photo?.recycle()
    }
}
