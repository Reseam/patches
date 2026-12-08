// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.savetodevice

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.system.ErrnoException
import android.system.OsConstants
import app.reseam.bundle.ProgressNotifications
import app.reseam.savetodevice.settings.SaveToDeviceStrings
import java.io.FileNotFoundException
import java.io.IOException

class UnsupportedFormatException(message: String) : IOException(message)

fun saveNotifications(context: Context) =
    ProgressNotifications(context, "reseam_save_to_device", SaveToDeviceStrings.notificationChannel)

fun ProgressNotifications.saved(id: Int, title: String, document: Uri, mimeType: String?) =
    finished(id, SaveToDeviceStrings.saved(title), Intent(Intent.ACTION_VIEW).setDataAndType(document, mimeType), SaveToDeviceStrings.open)

fun ProgressNotifications.saveFailed(id: Int, title: String, reason: String?) = failed(id, SaveToDeviceStrings.saveFailed(title), reason)

/** What a failed save tells the user, or null when the cause is unexpected. */
fun failureReason(exception: Exception): String? =
    when {
        exception is UnsupportedFormatException -> SaveToDeviceStrings.saveFailedUnsupported
        exception is SecurityException || exception is FileNotFoundException -> SaveToDeviceStrings.saveFailedFolder
        generateSequence<Throwable>(exception) { it.cause }.any { (it as? ErrnoException)?.errno == OsConstants.ENOSPC } ->
            SaveToDeviceStrings.saveFailedSpace
        else -> null
    }
