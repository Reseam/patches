// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("PermissionNags")

package app.reseam.tiktok.privacy

import android.Manifest.permission
import android.app.Activity
import android.content.pm.PackageManager
import app.reseam.runtime.Export
import app.reseam.tiktok.settings.PermissionSettings

// WRITE_EXTERNAL_STORAGE is left out, since TikTok asks for it to save a post up to Android 12.
private val STOPPABLE =
    mapOf(
        PermissionSettings.stopNotificationRequests to setOf(permission.POST_NOTIFICATIONS),
        PermissionSettings.stopContactsRequests to
            setOf(
                permission.READ_CONTACTS,
                permission.WRITE_CONTACTS,
                permission.GET_ACCOUNTS,
            ),
        PermissionSettings.stopLocationRequests to
            setOf(
                permission.ACCESS_FINE_LOCATION,
                permission.ACCESS_COARSE_LOCATION,
                permission.ACCESS_BACKGROUND_LOCATION,
            ),
        PermissionSettings.stopMediaRequests to
            setOf(
                permission.READ_MEDIA_IMAGES,
                permission.READ_MEDIA_VIDEO,
                permission.READ_MEDIA_AUDIO,
                permission.READ_MEDIA_VISUAL_USER_SELECTED,
                permission.ACCESS_MEDIA_LOCATION,
                permission.READ_EXTERNAL_STORAGE,
            ),
        PermissionSettings.stopNearbyDevicesRequests to
            setOf(
                permission.BLUETOOTH_SCAN,
                permission.BLUETOOTH_CONNECT,
                permission.BLUETOOTH_ADVERTISE,
                permission.NEARBY_WIFI_DEVICES,
                "android.permission.ACCESS_LOCAL_NETWORK",
            ),
        PermissionSettings.stopCameraRequests to setOf(permission.CAMERA),
        PermissionSettings.stopMicrophoneRequests to setOf(permission.RECORD_AUDIO),
    )

/**
 * Drops stopped permissions from a request, except those the user has granted. Returns a denial for
 * each when that leaves nothing to ask for.
 */
@Export
fun denials(activity: Activity, permissions: ArrayList<String>): List<Any>? {
    val stopped = STOPPABLE.filterKeys { it.value }.values.flatten()
    val denied =
        permissions.filter {
            it in stopped && activity.checkSelfPermission(it) == PackageManager.PERMISSION_DENIED
        }
    permissions.removeAll(denied)
    return if (denied.isNotEmpty() && permissions.isEmpty()) denied.map { denial(it) } else null
}

@Export external fun denial(permission: String): Any
