// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("SpoofedForeground")
@file:Suppress("unused")

package app.reseam.universal.permissions

import android.Manifest.permission.ACCESS_COARSE_LOCATION
import android.Manifest.permission.ACCESS_FINE_LOCATION
import android.Manifest.permission.CAMERA
import android.Manifest.permission.RECORD_AUDIO
import android.app.Notification
import android.app.Service
import android.content.ComponentName
import android.content.pm.ServiceInfo
import android.os.Build
import app.reseam.runtime.Export

/** Foreground service types Android 14 and later only start while the app holds one of their permissions. */
private val GUARDED_TYPES = mapOf(
    ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION to arrayOf(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION),
    ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA to arrayOf(CAMERA),
    ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE to arrayOf(RECORD_AUDIO),
)

@Export
fun startForeground(service: Service, id: Int, notification: Notification) {
    try {
        service.startForeground(id, notification)
    } catch (refused: SecurityException) {
        service.startForeground(id, notification, standInType(declaredType(service)) ?: throw refused)
    }
}

@Export(name = "startForegroundAs")
fun startForeground(service: Service, id: Int, notification: Notification, type: Int) {
    try {
        service.startForeground(id, notification, type)
    } catch (refused: SecurityException) {
        val requested = if (type == ServiceInfo.FOREGROUND_SERVICE_TYPE_MANIFEST) declaredType(service) else type
        service.startForeground(id, notification, standInType(requested) ?: throw refused)
    }
}

private fun declaredType(service: Service): Int =
    service.packageManager.getServiceInfo(ComponentName(service, service.javaClass), 0).foregroundServiceType

/**
 * The type a service Android refused runs as instead: special use, which the patch declares on these services and
 * which needs no permission, in place of the types of spoofed permissions. Null when the refusal has another cause.
 */
private fun standInType(type: Int): Int? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return null

    val spoofedTypes = GUARDED_TYPES.filter { (guarded, permissions) -> type and guarded != 0 && usesStandIn(*permissions) }.keys
    if (spoofedTypes.isEmpty()) return null

    return spoofedTypes.fold(type) { remaining, spoofed -> remaining and spoofed.inv() } or ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
}
