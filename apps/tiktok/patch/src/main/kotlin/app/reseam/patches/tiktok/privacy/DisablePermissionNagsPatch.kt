// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.privacy

import app.reseam.patch.CodeScope
import app.reseam.patch.Type
import app.reseam.patch.ValueRef
import app.reseam.patch.before
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.enumConstant
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.proto
import app.reseam.patch.settings.section
import app.reseam.patches.tiktok.TikTokPatchStrings
import app.reseam.patches.tiktok.core.TIKTOK
import app.reseam.patches.tiktok.core.TikTokSettingsPages
import app.reseam.patches.tiktok.core.tiktokSettings
import app.reseam.tiktok.privacy.bindings.PermissionNags
import app.reseam.tiktok.settings.PermissionSettings
import app.reseam.tiktok.settings.TikTokStrings

private const val ARRAY_LIST = "java.util.ArrayList"
private const val OBJECTS = "[${Type.Object}"

val disablePermissionNags =
    patch(TikTokPatchStrings.disablePermissionNags) {
        description(TikTokPatchStrings.disablePermissionNagsDescription)
        compatibleWith(TIKTOK)
        settings(
            tiktokSettings,
            section(
                TikTokSettingsPages.Privacy,
                TikTokStrings.sectionPermissionRequests,
                PermissionSettings.stopNotificationRequests,
                PermissionSettings.stopContactsRequests,
                PermissionSettings.stopLocationRequests,
                PermissionSettings.stopMediaRequests,
                PermissionSettings.stopNearbyDevicesRequests,
                PermissionSettings.stopCameraRequests,
                PermissionSettings.stopMicrophoneRequests,
            ),
        )

        execute {
            PermissionNags.denial.implement {
                returnValue(
                    newInstance(
                        permissionResult.descriptor,
                        proto(Type.Void, Type.String, permissionVerdict.descriptor),
                        param(0),
                        staticField(deniedOnce),
                    )
                )
            }
            // Many screens ignore a canceled request and wait forever, so it is answered as denied.
            requestStart
                .point { checkCast("android.app.Activity") }
                .captureAs("activity")
                .next { newInstance(ARRAY_LIST) }
                .before {
                    val permissions =
                        thisObject.fieldOfType(requestConfig.descriptor).fieldOfType(ARRAY_LIST)
                    val denials = PermissionNags.denials(capture("activity"), permissions)
                    whenNotNull(denials) {
                        param(0).call(requestResults, resultArray(denials))
                        returnVoid()
                    }
                }
        }
    }

private fun CodeScope.resultArray(results: ValueRef): ValueRef {
    val type = "[${permissionResult.descriptor}"
    val array = newArray(type, int(0))
    return results.callInterface(Type.List, "toArray", proto(OBJECTS, OBJECTS), array).cast(type)
}

private val permissionVerdict =
    klass("permissionVerdict") {
        enumConstants("GRANTED", "DENIED_PERMANENT", "THIS_OPERATION_NOT_PERMITTED")
    }

// A permanent denial makes TikTok show a dialog that leads to Android's settings.
private val deniedOnce = permissionVerdict.enumConstant("THIS_OPERATION_NOT_PERMITTED")

private val permissionResult =
    klass("permissionResult") {
        hasInstanceField("java.lang.String")
        hasInstanceField(permissionVerdict.descriptor)
    }

private val requestResults =
    method("requestResults") {
        params("[${permissionResult.descriptor}")
        flags(AccessFlags.ABSTRACT)
    }

private val requestCanceled =
    method("requestCanceled") {
        inClass(klass(requestResults.owner))
        name("onCanceled")
    }

private val requestConfig =
    klass("requestConfig") {
        hasInstanceField(requestResults.owner)
        hasInstanceField("com.bytedance.bpea.basics.Cert")
    }

private val requestStart =
    method("requestStart") {
        params(requestResults.owner)
        calls(requestCanceled)
    }
