// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.universal.permissions

import android.app.Application
import android.content.pm.PackageManager
import android.os.Binder
import android.os.Process

internal const val GRANTED = PackageManager.PERMISSION_GRANTED
internal const val DENIED = PackageManager.PERMISSION_DENIED

/** The entries of a list the patch fills in, one per line. */
internal fun lines(text: String): Set<String> = text.lines().map(String::trim).filterTo(HashSet(), String::isNotEmpty)

private val spoofed: Set<String> by lazy { lines(spoofedPermissions()) }

/**
 * Whether the app sees [permission] as granted. The patch takes every spoofed permission out of the manifest, so
 * Android never grants one, and the real data behind it stays out of reach.
 */
internal fun isSpoofed(permission: String?): Boolean = permission != null && permission in spoofed

internal fun spoofedPermissionSet(): Set<String> = spoofed

/**
 * Whether the app gets stand-in data instead of what any of [permissions] guards: one of them is spoofed, and none
 * that isn't spoofed is really granted.
 */
internal fun usesStandIn(vararg permissions: String): Boolean =
    permissions.any(::isSpoofed) && permissions.none { !isSpoofed(it) && isReallyGranted(it) }

private fun isReallyGranted(permission: String): Boolean =
    application()?.checkPermission(permission, Process.myPid(), Process.myUid()) == GRANTED

/** A check the app makes about itself. Checks for the callers of its own services stay real. */
internal fun isOwnUid(uid: Int = Binder.getCallingUid()) = uid == Process.myUid()

private var ownPackages: Set<String>? = null

internal fun isOwnPackage(packageName: String?): Boolean {
    if (packageName == null) return false

    val known = ownPackages ?: application()?.let { app ->
        (app.packageManager.getPackagesForUid(Process.myUid())?.toSet() ?: setOf(app.packageName)).also { ownPackages = it }
    }

    return known?.contains(packageName) == true
}

private var currentApplication: Application? = null

/** The app's [Application], once it exists. Extensions run in apps that may not declare one, so no hook provides it. */
internal fun application(): Application? =
    currentApplication ?: runCatching {
        Class.forName("android.app.ActivityThread").getMethod("currentApplication").invoke(null) as Application?
    }.getOrNull()?.also { currentApplication = it }
