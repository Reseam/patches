// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("PictureInPicture")

package app.reseam.facebook.media

import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import app.reseam.runtime.Export

// Android's limits for a picture-in-picture window, in thousandths of width over height.
private const val NARROWEST = 419
private const val WIDEST = 2390

@Export
fun supported(activity: Activity): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        activity.packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)

@Export
fun shapeFits(thousandths: Int): Boolean = thousandths in NARROWEST..WIDEST
