// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("SpoofedPermissions")
@file:Suppress("DEPRECATION", "unused")

package app.reseam.universal.permissions

import android.app.Activity
import android.app.Fragment
import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import app.reseam.runtime.Export

/** The permissions the app sees as granted, one per line, filled in while patching. */
@Export external fun spoofedPermissions(): String

/** The spoofed permissions the patch took out of the manifest, one per line, filled in while patching. */
@Export external fun removedPermissions(): String

private val removed: Set<String> by lazy { lines(removedPermissions()) }

@Export
fun checkSelfPermission(context: Context, permission: String): Int =
    if (isSpoofed(permission)) GRANTED else context.checkSelfPermission(permission)

@Export
fun checkPermission(context: Context, permission: String, pid: Int, uid: Int): Int =
    if (isSpoofed(permission) && isOwnUid(uid)) GRANTED else context.checkPermission(permission, pid, uid)

@Export
fun checkCallingOrSelfPermission(context: Context, permission: String): Int =
    if (isSpoofed(permission) && isOwnUid()) GRANTED else context.checkCallingOrSelfPermission(permission)

@Export(name = "checkPackagePermission")
fun checkPermission(manager: PackageManager, permission: String, packageName: String): Int =
    if (isSpoofed(permission) && isOwnPackage(packageName)) GRANTED else manager.checkPermission(permission, packageName)

@Export
fun shouldShowRequestPermissionRationale(activity: Activity, permission: String): Boolean =
    !isSpoofed(permission) && activity.shouldShowRequestPermissionRationale(permission)

@Export(name = "shouldShowFragmentRequestPermissionRationale")
fun shouldShowRequestPermissionRationale(fragment: Fragment, permission: String): Boolean =
    !isSpoofed(permission) && fragment.shouldShowRequestPermissionRationale(permission)

/**
 * Runs before the app reads which permissions a package requests. The app's own package lists the permissions the
 * patch removed again, as granted, for apps that only use a permission their manifest declares.
 */
@Export
fun listRemovedPermissions(info: PackageInfo?) {
    if (info == null || !isOwnPackage(info.packageName)) return
    val requested = info.requestedPermissions ?: return

    val missing = removed.filterNot(requested::contains)
    if (missing.isEmpty()) return

    val flags = info.requestedPermissionsFlags ?: IntArray(requested.size)
    info.requestedPermissions = requested + missing
    info.requestedPermissionsFlags = flags + IntArray(missing.size) { PackageInfo.REQUESTED_PERMISSION_GRANTED }
}
