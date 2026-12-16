// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.universal

import app.reseam.patch.PatchRuntime
import app.reseam.universal.permissions.bindings.SpoofedForeground

private const val SPECIAL_USE = 0x40000000
private const val SPECIAL_USE_PERMISSION = "android.permission.FOREGROUND_SERVICE_SPECIAL_USE"

/** Foreground service types Android 14 and later only start while the app holds one of these permissions. */
private val GUARDED_TYPES = mapOf(
    0x08 to LOCATION_PERMISSIONS,
    0x40 to CAMERA_PERMISSIONS,
    0x80 to MICROPHONE_PERMISSIONS,
)

/**
 * Android refuses to start a location, camera or microphone foreground service without its permission, which the
 * app believes it holds. Such services may also run as special use, which needs no permission, and Android's refusal
 * restarts them that way. Returns how many services and calls changed.
 */
internal fun PatchRuntime.allowSpecialUseServices(spoofed: Set<String>): Int {
    val guarded = GUARDED_TYPES.filterValues { it.any(spoofed::contains) }.keys.fold(0, Int::or)
    if (guarded == 0) return 0

    val services = manifest.edit {
        findByTag("service").count { service ->
            val type = service["android:foregroundServiceType"]?.let(::serviceType) ?: return@count false
            if (type and guarded == 0) return@count false
            service["android:foregroundServiceType"] = "0x%x".format(type or SPECIAL_USE)
            true
        }
    }
    if (services == 0) return 0

    if (requestedPermissions().none { it == SPECIAL_USE_PERMISSION }) manifest.addPermission(SPECIAL_USE_PERMISSION)

    val calls = with(SpoofedForeground) {
        bytecode.redirectInherited("startForeground", startForeground, ::isService) +
            bytecode.redirectInherited("startForeground", startForegroundAs, ::isService)
    }
    return services + calls
}

/** A foreground service type as the manifest gives it: flags, written in hex or decimal. */
private fun serviceType(text: String): Int =
    runCatching { java.lang.Long.decode(text).toInt() }.getOrElse { error("Unreadable foreground service type $text") }
