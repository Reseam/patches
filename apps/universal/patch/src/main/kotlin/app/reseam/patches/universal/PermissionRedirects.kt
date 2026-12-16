// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.universal

import app.reseam.patch.BytecodeScope
import app.reseam.patch.PatchRuntime
import app.reseam.patch.before
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.isSet
import app.reseam.patch.methods
import app.reseam.patch.points
import app.reseam.patches.bundle.redirectInstanceCalls
import app.reseam.universal.permissions.bindings.SpoofedAppOps
import app.reseam.universal.permissions.bindings.SpoofedPermissions
import app.reseam.universal.permissions.bindings.SpoofedRequests

private const val PACKAGE_MANAGER = "android.content.pm.PackageManager"
private const val PACKAGE_INFO = "android.content.pm.PackageInfo"
private const val APP_OPS = "android.app.AppOpsManager"

internal fun BytecodeScope.redirectPermissionChecks(): Int =
    with(SpoofedPermissions) {
        redirectInherited("checkSelfPermission", checkSelfPermission, ::isContext) +
            redirectInherited("checkPermission", checkPermission, ::isContext) +
            redirectInherited("checkCallingOrSelfPermission", checkCallingOrSelfPermission, ::isContext) +
            redirectInherited("shouldShowRequestPermissionRationale", shouldShowRequestPermissionRationale, ::isActivity) +
            redirectInherited("shouldShowRequestPermissionRationale", shouldShowFragmentRequestPermissionRationale, ::isFragment) +
            redirectCalls(PACKAGE_MANAGER, "checkPermission", checkPackagePermission)
    } + with(SpoofedRequests) {
        redirectInherited("requestPermissions", requestPermissions, ::isActivity) +
            redirectInherited("requestPermissions", requestFragmentPermissions, ::isFragment)
    } + with(SpoofedAppOps) {
        redirectInstanceCalls(
            checkOp, checkOpNoThrow, unsafeCheckOp, unsafeCheckOpNoThrow, unsafeCheckOpRaw,
            noteOp, noteOpNoThrow, noteProxyOp, noteProxyOpNoThrow, startOp, startOpNoThrow,
        ) +
            redirectCalls(APP_OPS, "noteOp", noteAttributedOp) +
            redirectCalls(APP_OPS, "noteOpNoThrow", noteAttributedOpNoThrow) +
            redirectCalls(APP_OPS, "noteProxyOp", noteAttributedProxyOp) +
            redirectCalls(APP_OPS, "noteProxyOpNoThrow", noteAttributedProxyOpNoThrow)
    }

/** The result handlers merge Android's answer for the real permissions with grants for the spoofed ones. */
internal fun PatchRuntime.redirectPermissionResults(): Int {
    val results = methods("permission results") {
        name("onRequestPermissionsResult")
        params("I", "[Ljava/lang/String;", "[I")
        returns("V")
        custom { !AccessFlags.ABSTRACT.isSet(info.accessFlags) }
    }
    results.forEach {
        before {
            param(2).assign(SpoofedRequests.resultGrants(param(0), param(1), param(2)))
            param(1).assign(SpoofedRequests.resultPermissions(param(0), param(1)))
        }
    }
    return results.all.size
}

/**
 * Lists the removed permissions in the app's own package info again, right before the app reads its requested
 * permissions. Hooking the reads rather than getPackageInfo leaves getPackageInfo to patches that redirect it, such
 * as Spoof signature, in either order. points {} because a field read has no declaration-level target.
 */
internal fun PatchRuntime.listRemovedPermissions(): Int {
    val reads = listOf("requestedPermissions", "requestedPermissionsFlags").flatMap { field ->
        methods("readers of PackageInfo.$field") {
            accesses {
                owner(PACKAGE_INFO)
                name(field)
            }
        }.points("PackageInfo.$field reads") {
            opcode(Opcode.IGET_OBJECT)
            field {
                owner(PACKAGE_INFO)
                name(field)
            }
        }.all
    }

    reads.forEach { read ->
        read.captureArgumentAs("info", 0).before { SpoofedPermissions.listRemovedPermissions(capture("info")) }
    }
    return reads.size
}
