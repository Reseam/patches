// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("ComposerApps")

package app.reseam.messenger.media

import android.app.Activity
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import app.reseam.bundle.ReseamPatches
import app.reseam.bundle.findActivity
import app.reseam.messenger.settings.MediaSettings
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.runtime.Export
import java.lang.ref.WeakReference

// Messenger's own request for a photo picked in another app: its result opens the editor for this chat.
private const val GALLERY_PICK = 1112
// Fragments only take 16-bit request codes.
private const val CAMERA_CAPTURE = 0x7e01
private const val GALLERY_EVENT = "com.facebook.xapp.messaging.composer.gallery.event.ActivateGalleryEvent"

private var compose = WeakReference<Any>(null)
private var captured: Uri? = null

@Export
external fun startForResult(fragment: Any, intent: Intent, request: Int)

@Export
external fun contextOf(fragment: Any): Context?

/** Hands a picked or captured photo to Messenger as if its gallery returned it. */
@Export
external fun deliver(fragment: Any, picked: Intent)

@Export
fun composeShown(fragment: Any?) {
    compose = WeakReference(fragment)
}

internal fun composeOpen(): Any? = compose.get()

/** Opens the phone's gallery app instead of Messenger's gallery. */
@Export
fun opensGallery(event: Any?): Boolean {
    val fragment = compose.get() ?: return false
    if (!MediaSettings.useGalleryApp.value || event?.javaClass?.name != GALLERY_EVENT) return false
    startForResult(fragment, Intent(Intent.ACTION_PICK).setType("image/* video/*").putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("image/*", "video/*")), GALLERY_PICK)
    return true
}

/** Opens the phone's camera app instead of Messenger's camera; the photo then opens in Messenger's editor. */
@Export
fun opensCamera(): Boolean {
    val fragment = compose.get() ?: return false
    if (!MediaSettings.useCameraApp.value) return false
    val context = contextOf(fragment) ?: return false
    if (MediaSettings.askPhotoOrVideo.value) {
        val activity = context.findActivity() ?: return false
        ReseamPatches.bundle().ui(activity).dialog()
            .choices(arrayOf(MessengerStrings.cameraPhoto, MessengerStrings.cameraVideo), -1) { choice -> capture(fragment, context, choice == 1) }
            .dismissAction(MessengerStrings.cancel)
            .show()
    } else {
        capture(fragment, context, false)
    }
    return true
}

private fun capture(fragment: Any, context: Context, video: Boolean) {
    val collection = if (video) MediaStore.Video.Media.EXTERNAL_CONTENT_URI else MediaStore.Images.Media.EXTERNAL_CONTENT_URI
    val target = context.contentResolver.insert(collection, ContentValues()) ?: return
    captured = target
    val action = if (video) MediaStore.ACTION_VIDEO_CAPTURE else MediaStore.ACTION_IMAGE_CAPTURE
    startForResult(fragment, Intent(action).putExtra(MediaStore.EXTRA_OUTPUT, target).addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION), CAMERA_CAPTURE)
}

/** Turns the camera app's result into a gallery result; a cancelled capture leaves nothing behind. */
@Export
fun cameraResult(fragment: Any?, request: Int, result: Int): Boolean {
    if (request != CAMERA_CAPTURE || fragment == null) return false
    val photo = captured ?: return true
    captured = null
    if (result == Activity.RESULT_OK) deliver(fragment, Intent().setData(photo)) else contextOf(fragment)?.contentResolver?.delete(photo, null, null)
    return true
}
