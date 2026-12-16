// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("SpoofedAppOps")
@file:Suppress("DEPRECATION", "unused")

package app.reseam.universal.permissions

import android.app.AppOpsManager
import app.reseam.runtime.Export

private val spoofedOps: Set<String> by lazy {
    spoofedPermissionSet().mapNotNullTo(HashSet()) { runCatching { AppOpsManager.permissionToOp(it) }.getOrNull() }
}

private inline fun opMode(op: String?, own: Boolean, real: () -> Int): Int =
    if (own && op in spoofedOps) AppOpsManager.MODE_ALLOWED else real()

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
