// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("SpoofedPermissions")
@file:Suppress("DEPRECATION", "unused")

package app.reseam.universal.permissions

import android.app.Activity
import android.app.AppOpsManager
import android.app.Application
import android.app.Fragment
import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Binder
import android.os.Handler
import android.os.Looper
import android.os.Process
import app.reseam.runtime.Export
import java.util.concurrent.ConcurrentHashMap

private const val EVERY_PERMISSION = "*"
private const val GRANTED = PackageManager.PERMISSION_GRANTED
private const val DENIED = PackageManager.PERMISSION_DENIED

/** The permissions the app sees as granted, one per line, filled in while patching. `*` stands for every permission. */
@Export external fun spoofedPermissions(): String

private val spoofed: Set<String> by lazy {
    spoofedPermissions().lines().map(String::trim).filterTo(HashSet(), String::isNotEmpty)
}

private val spoofedOps: Set<String> by lazy {
    spoofed.mapNotNullTo(HashSet()) { runCatching { AppOpsManager.permissionToOp(it) }.getOrNull() }
}

/** Whether the app sees [permission] as granted. */
internal fun isSpoofed(permission: String?): Boolean =
    permission != null && (EVERY_PERMISSION in spoofed || permission in spoofed)

/**
 * Whether the app gets stand-in data instead of what any of [permissions] guards: one of them is spoofed, and none
 * that isn't spoofed is really granted. A spoofed permission never reaches real data, even when Android granted it.
 */
internal fun usesStandIn(vararg permissions: String): Boolean =
    permissions.any(::isSpoofed) && permissions.none { !isSpoofed(it) && isReallyGranted(it) }

private fun isReallyGranted(permission: String): Boolean =
    application()?.checkPermission(permission, Process.myPid(), Process.myUid()) == GRANTED

/** A check the app makes about itself. Checks for the callers of its own services stay real. */
private fun isOwnUid(uid: Int = Binder.getCallingUid()) = uid == Process.myUid()

private var ownPackages: Set<String>? = null

internal fun isOwnPackage(packageName: String?): Boolean {
    if (packageName == null) return false

    val known = ownPackages ?: application()?.let { app ->
        (app.packageManager.getPackagesForUid(Process.myUid())?.toSet() ?: setOf(app.packageName)).also { ownPackages = it }
    }

    return known?.contains(packageName) == true
}

/** The app's [Application], once it exists. Extensions run in apps that may not declare one, so no hook provides it. */
internal fun application(): Application? =
    currentApplication ?: runCatching {
        Class.forName("android.app.ActivityThread").getMethod("currentApplication").invoke(null) as Application?
    }.getOrNull()?.also { currentApplication = it }

private var currentApplication: Application? = null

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

/** A request Android only saw part of: the app [asked] for more than was [sent]. */
private class Request(val asked: Array<String>, val sent: Array<String>)

private val requests = ConcurrentHashMap<Int, Request>()

@Export
fun requestPermissions(activity: Activity, permissions: Array<String>, requestCode: Int) =
    request(permissions, requestCode, { activity.requestPermissions(it, requestCode) }) {
        activity.onRequestPermissionsResult(requestCode, permissions, it)
    }

@Export(name = "requestFragmentPermissions")
fun requestPermissions(fragment: Fragment, permissions: Array<String>, requestCode: Int) =
    request(permissions, requestCode, { fragment.requestPermissions(it, requestCode) }) {
        fragment.onRequestPermissionsResult(requestCode, permissions, it)
    }

/** Asks Android only for the permissions that aren't spoofed; [resultGrants] reports the spoofed ones granted. */
private fun request(permissions: Array<String>, requestCode: Int, ask: (Array<String>) -> Unit, answer: (IntArray) -> Unit) {
    val real = permissions.filterNot(::isSpoofed).toTypedArray()

    requests.remove(requestCode)

    if (real.size == permissions.size) return ask(permissions)
    if (real.isEmpty()) {
        Handler(Looper.getMainLooper()).post { answer(IntArray(permissions.size) { GRANTED }) }
        return
    }

    requests[requestCode] = Request(permissions, real)
    ask(real)
}

/** The permissions a result reports: all the app asked for, when Android only saw the ones that aren't spoofed. */
@Export
fun resultPermissions(requestCode: Int, permissions: Array<String>?): Array<String>? =
    requests[requestCode]?.takeIf { it.sent.contentEquals(permissions) }?.asked ?: permissions

/** The grants for [resultPermissions]: granted for each spoofed permission, Android's answer for the others. */
@Export
fun resultGrants(requestCode: Int, permissions: Array<String>?, grantResults: IntArray?): IntArray? {
    if (permissions == null || grantResults == null) return grantResults

    val asked = resultPermissions(requestCode, permissions) ?: return grantResults
    return IntArray(asked.size) { index ->
        val permission = asked[index]
        if (isSpoofed(permission)) return@IntArray GRANTED
        grantResults.getOrNull(permissions.indexOf(permission)) ?: DENIED
    }
}

@Export
@Throws(PackageManager.NameNotFoundException::class)
fun getPackageInfo(manager: PackageManager, packageName: String, flags: Int): PackageInfo =
    manager.getPackageInfo(packageName, flags).also(::markSpoofedGranted)

@Export(name = "getPackageInfoWithFlags")
@Throws(PackageManager.NameNotFoundException::class)
fun getPackageInfo(manager: PackageManager, packageName: String, flags: PackageManager.PackageInfoFlags): PackageInfo =
    manager.getPackageInfo(packageName, flags).also(::markSpoofedGranted)

private fun markSpoofedGranted(info: PackageInfo) {
    if (!isOwnPackage(info.packageName)) return
    val requested = info.requestedPermissions ?: return
    val flags = info.requestedPermissionsFlags ?: return

    requested.forEachIndexed { index, permission ->
        if (isSpoofed(permission) && index < flags.size) flags[index] = flags[index] or PackageInfo.REQUESTED_PERMISSION_GRANTED
    }
}

private fun isSpoofedOp(op: String?) = op != null && (EVERY_PERMISSION in spoofed || op in spoofedOps)

private inline fun opMode(op: String?, own: Boolean, real: () -> Int): Int =
    if (own && isSpoofedOp(op)) AppOpsManager.MODE_ALLOWED else real()

@Export
fun checkOp(manager: AppOpsManager, op: String, uid: Int, packageName: String): Int =
    opMode(op, isOwnUid(uid)) { manager.checkOp(op, uid, packageName) }

@Export
fun checkOpNoThrow(manager: AppOpsManager, op: String, uid: Int, packageName: String): Int =
    opMode(op, isOwnUid(uid)) { manager.checkOpNoThrow(op, uid, packageName) }

@Export
fun unsafeCheckOp(manager: AppOpsManager, op: String, uid: Int, packageName: String): Int =
    opMode(op, isOwnUid(uid)) { manager.unsafeCheckOp(op, uid, packageName) }

@Export
fun unsafeCheckOpNoThrow(manager: AppOpsManager, op: String, uid: Int, packageName: String): Int =
    opMode(op, isOwnUid(uid)) { manager.unsafeCheckOpNoThrow(op, uid, packageName) }

@Export
fun unsafeCheckOpRaw(manager: AppOpsManager, op: String, uid: Int, packageName: String): Int =
    opMode(op, isOwnUid(uid)) { manager.unsafeCheckOpRaw(op, uid, packageName) }

@Export
fun noteOp(manager: AppOpsManager, op: String, uid: Int, packageName: String): Int =
    opMode(op, isOwnUid(uid)) { manager.noteOp(op, uid, packageName) }

@Export
fun noteOpNoThrow(manager: AppOpsManager, op: String, uid: Int, packageName: String): Int =
    opMode(op, isOwnUid(uid)) { manager.noteOpNoThrow(op, uid, packageName) }

@Export(name = "noteAttributedOp")
fun noteOp(manager: AppOpsManager, op: String, uid: Int, packageName: String?, tag: String?, message: String?): Int =
    opMode(op, isOwnUid(uid)) { manager.noteOp(op, uid, packageName, tag, message) }

@Export(name = "noteAttributedOpNoThrow")
fun noteOpNoThrow(manager: AppOpsManager, op: String, uid: Int, packageName: String, tag: String?, message: String?): Int =
    opMode(op, isOwnUid(uid)) { manager.noteOpNoThrow(op, uid, packageName, tag, message) }

@Export
fun noteProxyOp(manager: AppOpsManager, op: String, proxiedPackageName: String): Int =
    opMode(op, isOwnPackage(proxiedPackageName)) { manager.noteProxyOp(op, proxiedPackageName) }

@Export
fun noteProxyOpNoThrow(manager: AppOpsManager, op: String, proxiedPackageName: String): Int =
    opMode(op, isOwnPackage(proxiedPackageName)) { manager.noteProxyOpNoThrow(op, proxiedPackageName) }

@Export(name = "noteAttributedProxyOp")
fun noteProxyOp(manager: AppOpsManager, op: String, proxiedPackageName: String, proxiedUid: Int, tag: String?, message: String?): Int =
    opMode(op, isOwnUid(proxiedUid)) { manager.noteProxyOp(op, proxiedPackageName, proxiedUid, tag, message) }

@Export(name = "noteAttributedProxyOpNoThrow")
fun noteProxyOpNoThrow(manager: AppOpsManager, op: String, proxiedPackageName: String, proxiedUid: Int, tag: String?, message: String?): Int =
    opMode(op, isOwnUid(proxiedUid)) { manager.noteProxyOpNoThrow(op, proxiedPackageName, proxiedUid, tag, message) }

@Export
fun startOp(manager: AppOpsManager, op: String, uid: Int, packageName: String): Int =
    opMode(op, isOwnUid(uid)) { manager.startOp(op, uid, packageName) }

@Export
fun startOpNoThrow(manager: AppOpsManager, op: String, uid: Int, packageName: String): Int =
    opMode(op, isOwnUid(uid)) { manager.startOpNoThrow(op, uid, packageName) }
