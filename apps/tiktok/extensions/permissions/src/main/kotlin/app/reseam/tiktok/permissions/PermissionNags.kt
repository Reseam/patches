// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:Suppress("unused")
@file:JvmName("PermissionNags")

package app.reseam.tiktok.permissions

import app.reseam.runtime.Export
import app.reseam.tiktok.settings.PermissionSettings

private val notifications = setOf("android.permission.POST_NOTIFICATIONS")

private val contacts =
    setOf(
        "android.permission.READ_CONTACTS",
        "android.permission.WRITE_CONTACTS",
        "android.permission.GET_ACCOUNTS",
    )

private val location =
    setOf(
        "android.permission.ACCESS_FINE_LOCATION",
        "android.permission.ACCESS_COARSE_LOCATION",
        "android.permission.ACCESS_BACKGROUND_LOCATION",
    )

private val media =
    setOf(
        "android.permission.READ_MEDIA_IMAGES",
        "android.permission.READ_MEDIA_VIDEO",
        "android.permission.READ_MEDIA_AUDIO",
        "android.permission.READ_MEDIA_VISUAL_USER_SELECTED",
        "android.permission.ACCESS_MEDIA_LOCATION",
        "android.permission.READ_EXTERNAL_STORAGE",
        "android.permission.WRITE_EXTERNAL_STORAGE",
    )

private val nearbyDevices =
    setOf(
        "android.permission.BLUETOOTH_SCAN",
        "android.permission.BLUETOOTH_CONNECT",
        "android.permission.BLUETOOTH_ADVERTISE",
        "android.permission.NEARBY_WIFI_DEVICES",
        "android.permission.ACCESS_LOCAL_NETWORK",
    )

private val camera = setOf("android.permission.CAMERA")

private val microphone = setOf("android.permission.RECORD_AUDIO")

private fun stopped(permission: String): Boolean =
    when (permission) {
        in notifications -> PermissionSettings.stopNotificationRequests.value
        in contacts -> PermissionSettings.stopContactsRequests.value
        in location -> PermissionSettings.stopLocationRequests.value
        in media -> PermissionSettings.stopMediaRequests.value
        in nearbyDevices -> PermissionSettings.stopNearbyDevicesRequests.value
        in camera -> PermissionSettings.stopCameraRequests.value
        in microphone -> PermissionSettings.stopMicrophoneRequests.value
        else -> false
    }

/**
 * Drops the permissions TikTok should stop asking for from a request; true when none are left, so
 * the request is canceled as if dismissed.
 */
@Export
fun skipRequest(permissions: ArrayList<String>?): Boolean {
    if (permissions.isNullOrEmpty()) return false
    permissions.removeAll(::stopped)
    return permissions.isEmpty()
}
