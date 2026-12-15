// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:Suppress("unused")

package app.reseam.patches.universal

import app.reseam.patch.BytecodeScope
import app.reseam.patch.OptionPreset
import app.reseam.patch.before
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.isSet
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.universal.permissions.bindings.SpoofedAccess
import app.reseam.universal.permissions.bindings.SpoofedContent
import app.reseam.universal.permissions.bindings.SpoofedHardware
import app.reseam.universal.permissions.bindings.SpoofedLocation
import app.reseam.universal.permissions.bindings.SpoofedPermissions
import app.reseam.universal.permissions.bindings.SpoofedTelephony

private const val EVERY_PERMISSION = "*"
private const val PACKAGE_MANAGER = "android.content.pm.PackageManager"

private fun permissions(vararg names: String) = names.map { "android.permission.$it" }

private val CONTACTS = permissions("READ_CONTACTS", "WRITE_CONTACTS")
private val CALL_LOG = permissions("READ_CALL_LOG", "WRITE_CALL_LOG")
private val SMS = permissions("READ_SMS", "SEND_SMS", "RECEIVE_SMS", "RECEIVE_MMS")
private val PHONE = permissions("READ_PHONE_STATE", "READ_PHONE_NUMBERS", "CALL_PHONE", "ANSWER_PHONE_CALLS")
private val LOCATION = permissions("ACCESS_FINE_LOCATION", "ACCESS_COARSE_LOCATION", "ACCESS_BACKGROUND_LOCATION")
private val CALENDAR = permissions("READ_CALENDAR", "WRITE_CALENDAR")
private val CAMERA = permissions("CAMERA")
private val MICROPHONE = permissions("RECORD_AUDIO")

/** The permissions whose data comes from content providers. */
private val PROVIDER_PERMISSIONS = buildList {
    addAll(CONTACTS)
    addAll(CALL_LOG)
    addAll(SMS)
    addAll(CALENDAR)
    addAll(permissions("WRITE_SMS", "READ_VOICEMAIL", "ADD_VOICEMAIL"))
}
private val TELEPHONY_PERMISSIONS = buildList {
    addAll(PHONE)
    addAll(LOCATION)
    addAll(permissions("READ_SMS", "SEND_SMS"))
}

val spoofPermissions = patch(UniversalPatchStrings.spoofPermissions) {
    description(UniversalPatchStrings.spoofPermissionsDescription)

    val permissionsOption = stringListOption(
        "permissions",
        title = UniversalPatchStrings.spoofPermissionsPermissions,
        description = UniversalPatchStrings.spoofPermissionsPermissionsDescription,
        required = true,
        presets = listOf(
            OptionPreset(UniversalPatchStrings.spoofPermissionsContacts, CONTACTS),
            OptionPreset(UniversalPatchStrings.spoofPermissionsCallLog, CALL_LOG),
            OptionPreset(UniversalPatchStrings.spoofPermissionsSms, SMS),
            OptionPreset(UniversalPatchStrings.spoofPermissionsPhone, PHONE),
            OptionPreset(UniversalPatchStrings.spoofPermissionsLocation, LOCATION),
            OptionPreset(UniversalPatchStrings.spoofPermissionsCameraAndMicrophone, CAMERA + MICROPHONE),
            OptionPreset(UniversalPatchStrings.spoofPermissionsEveryPermission, listOf(EVERY_PERMISSION)),
        ),
    )
    val contactsOption = stringListOption(
        "contacts",
        title = UniversalPatchStrings.spoofPermissionsDummyContacts,
        description = UniversalPatchStrings.spoofPermissionsDummyContactsDescription,
        default = emptyList(),
    )
    val callsOption = stringListOption(
        "calls",
        title = UniversalPatchStrings.spoofPermissionsDummyCalls,
        description = UniversalPatchStrings.spoofPermissionsDummyCallsDescription,
        default = emptyList(),
    )

    execute {
        val spoofed = options[permissionsOption].map(::permissionName).filter(String::isNotEmpty).toSet()
        if (spoofed.isEmpty()) error("Choose at least one permission to spoof")
        fun spoofsAny(group: List<String>) = EVERY_PERMISSION in spoofed || group.any(spoofed::contains)

        SpoofedPermissions.spoofedPermissions.implement { returnValue(string(spoofed.joinToString("\n"))) }
        SpoofedContent.dummyContacts.implement { returnValue(string(options[contactsOption].joinToString("\n"))) }
        SpoofedContent.dummyCalls.implement { returnValue(string(options[callsOption].joinToString("\n"))) }
        log.info("Permissions: the app sees ${spoofed.joinToString()} as granted.")

        log.info("Permissions: ${bytecode.redirectPermissionChecks()} permission checks and requests report spoofed permissions granted.")
        log.info("Permissions: ${bytecode.redirectSpecialAccess()} special access checks report spoofed access granted.")

        // The result hooks merge Android's answer for the real permissions with grants for the spoofed ones.
        val results = methods("permission results") {
            name("onRequestPermissionsResult")
            params("I", "[Ljava/lang/String;", "[I")
            returns("V")
            custom { !AccessFlags.ABSTRACT.isSet(info.accessFlags) }
        }
        results.forEach {
            before {
                param(2).assign(SpoofedPermissions.resultGrants(param(0), param(1), param(2)))
                param(1).assign(SpoofedPermissions.resultPermissions(param(0), param(1)))
            }
        }
        log.info("Permissions: ${results.all.size} permission result handlers see spoofed permissions granted.")

        if (spoofsAny(PROVIDER_PERMISSIONS))
            log.info("Permissions: ${bytecode.redirectContent()} content provider calls use stand-in data for spoofed permissions.")
        if (spoofsAny(TELEPHONY_PERMISSIONS))
            log.info("Permissions: ${bytecode.redirectTelephony()} telephony calls use stand-in data for spoofed permissions.")
        if (spoofsAny(LOCATION))
            log.info("Permissions: ${bytecode.redirectLocation()} location calls get no location for spoofed permissions.")
        if (spoofsAny(CAMERA + MICROPHONE))
            log.info("Permissions: ${bytecode.redirectHardware()} camera and microphone calls stay closed for spoofed permissions.")
    }
}

/** `READ_CONTACTS` is short for `android.permission.READ_CONTACTS`; other names stay as they are. */
private fun permissionName(entry: String): String {
    val name = entry.trim()
    return if (name.isEmpty() || name == EVERY_PERMISSION || '.' in name) name else "android.permission.$name"
}

private fun BytecodeScope.redirectPermissionChecks(): Int =
    with(SpoofedPermissions) {
        redirectInherited("checkSelfPermission", checkSelfPermission, ::isContext) +
            redirectInherited("checkPermission", checkPermission, ::isContext) +
            redirectInherited("checkCallingOrSelfPermission", checkCallingOrSelfPermission, ::isContext) +
            redirectInherited("requestPermissions", requestPermissions, ::isActivity) +
            redirectInherited("shouldShowRequestPermissionRationale", shouldShowRequestPermissionRationale, ::isActivity) +
            redirectInherited("requestPermissions", requestFragmentPermissions, ::isFragment) +
            redirectInherited("shouldShowRequestPermissionRationale", shouldShowFragmentRequestPermissionRationale, ::isFragment) +
            redirectOn(PACKAGE_MANAGER, "checkPermission" to checkPackagePermission) +
            redirectOn(PACKAGE_MANAGER, "getPackageInfo" to getPackageInfo, "getPackageInfo" to getPackageInfoWithFlags) +
            redirectOn(
                "android.app.AppOpsManager",
                "checkOp" to checkOp,
                "checkOpNoThrow" to checkOpNoThrow,
                "unsafeCheckOp" to unsafeCheckOp,
                "unsafeCheckOpNoThrow" to unsafeCheckOpNoThrow,
                "unsafeCheckOpRaw" to unsafeCheckOpRaw,
                "noteOp" to noteOp,
                "noteOpNoThrow" to noteOpNoThrow,
                "noteOp" to noteAttributedOp,
                "noteOpNoThrow" to noteAttributedOpNoThrow,
                "noteProxyOp" to noteProxyOp,
                "noteProxyOpNoThrow" to noteProxyOpNoThrow,
                "noteProxyOp" to noteAttributedProxyOp,
                "noteProxyOpNoThrow" to noteAttributedProxyOpNoThrow,
                "startOp" to startOp,
                "startOpNoThrow" to startOpNoThrow,
            )
    }

private fun BytecodeScope.redirectSpecialAccess(): Int =
    with(SpoofedAccess) {
        redirectCalls("android.provider.Settings", "canDrawOverlays", canDrawOverlays) +
            redirectCalls($$"android.provider.Settings$System", "canWrite", canWrite) +
            redirectCalls("android.os.Environment", "isExternalStorageManager", isExternalStorageManager) +
            redirectCalls("android.os.Environment", "isExternalStorageManager", isExternalStorageManagerOf) +
            redirectCalls("android.net.VpnService", "prepare", prepareVpn) +
            redirectCalls($$"android.provider.Settings$Secure", "getString", getSecureString) +
            redirectCalls($$"android.provider.Settings$Secure", "getInt", getSecureInt) +
            redirectCalls($$"android.provider.Settings$Secure", "getInt", getSecureIntOr) +
            redirectOn(PACKAGE_MANAGER, "canRequestPackageInstalls" to canRequestPackageInstalls) +
            redirectOn("android.os.PowerManager", "isIgnoringBatteryOptimizations" to isIgnoringBatteryOptimizations) +
            redirectOn(
                "android.app.NotificationManager",
                "areNotificationsEnabled" to areNotificationsEnabled,
                "isNotificationPolicyAccessGranted" to isNotificationPolicyAccessGranted,
                "isNotificationListenerAccessGranted" to isNotificationListenerAccessGranted,
            ) +
            redirectOn("android.app.admin.DevicePolicyManager", "isAdminActive" to isAdminActive) +
            redirectOn(
                "android.app.AlarmManager",
                "canScheduleExactAlarms" to canScheduleExactAlarms,
                "setExact" to setExact,
                "setExactAndAllowWhileIdle" to setExactAndAllowWhileIdle,
                "setAlarmClock" to setAlarmClock,
            ) +
            listOf("android.view.ViewManager", "android.view.WindowManager").sumOf { windows ->
                redirectOn(windows, "addView" to addView, "updateViewLayout" to updateViewLayout, "removeView" to removeView)
            } +
            redirectOn("android.view.WindowManager", "removeViewImmediate" to removeViewImmediate) +
            redirectOn(
                "android.view.accessibility.AccessibilityManager",
                "getEnabledAccessibilityServiceList" to getEnabledAccessibilityServiceList,
            ) +
            redirectOn("android.view.inputmethod.InputMethodManager", "getEnabledInputMethodList" to getEnabledInputMethodList)
    }

private fun BytecodeScope.redirectContent(): Int =
    with(SpoofedContent) {
        redirectOn(
            "android.content.ContentResolver",
            "query" to query,
            "query" to queryCancellable,
            "query" to queryWithArgs,
            "insert" to insert,
            "bulkInsert" to bulkInsert,
            "update" to update,
            "delete" to delete,
            "applyBatch" to applyBatch,
            "registerContentObserver" to registerContentObserver,
            "openInputStream" to openInputStream,
        ) + redirectOn("android.content.ContentProviderClient", "query" to queryClient, "query" to queryClientCancellable)
    }

private fun BytecodeScope.redirectTelephony(): Int =
    with(SpoofedTelephony) {
        redirectOn(
            "android.telephony.TelephonyManager",
            "getDeviceId" to getDeviceId,
            "getDeviceId" to getDeviceIdOf,
            "getImei" to getImei,
            "getImei" to getImeiOf,
            "getMeid" to getMeid,
            "getSubscriberId" to getSubscriberId,
            "getSimSerialNumber" to getSimSerialNumber,
            "getVoiceMailNumber" to getVoiceMailNumber,
            "getLine1Number" to getLine1Number,
            "getCallState" to getCallState,
            "getNetworkType" to getNetworkType,
            "getDataNetworkType" to getDataNetworkType,
            "getVoiceNetworkType" to getVoiceNetworkType,
            "getServiceState" to getServiceState,
            "getAllCellInfo" to getAllCellInfo,
            "getCellLocation" to getCellLocation,
            "listen" to listen,
            "registerTelephonyCallback" to registerTelephonyCallback,
        ) +
            redirectOn(
                "android.telephony.SubscriptionManager",
                "getActiveSubscriptionInfoList" to getActiveSubscriptionInfoList,
                "getActiveSubscriptionInfoCount" to getActiveSubscriptionInfoCount,
                "getActiveSubscriptionInfo" to getActiveSubscriptionInfo,
                "getActiveSubscriptionInfoForSimSlotIndex" to getActiveSubscriptionInfoForSimSlotIndex,
                "getPhoneNumber" to getPhoneNumber,
            ) +
            redirectOn(
                "android.telephony.SmsManager",
                "sendTextMessage" to sendTextMessage,
                "sendMultipartTextMessage" to sendMultipartTextMessage,
                "sendDataMessage" to sendDataMessage,
            ) +
            redirectOn(
                "android.telecom.TelecomManager",
                "getCallCapablePhoneAccounts" to getCallCapablePhoneAccounts,
                "isInCall" to isInCall,
                "placeCall" to placeCall,
                "endCall" to endCall,
                "acceptRingingCall" to acceptRingingCall,
            )
    }

private fun BytecodeScope.redirectLocation(): Int =
    with(SpoofedLocation) {
        redirectOn(
            "android.location.LocationManager",
            "getLastKnownLocation" to getLastKnownLocation,
            "getCurrentLocation" to getCurrentLocation,
            "getCurrentLocation" to getCurrentLocationFor,
            "requestLocationUpdates" to requestLocationUpdates,
            "requestLocationUpdates" to requestLocationUpdatesOn,
            "requestLocationUpdates" to requestLocationUpdatesWith,
            "requestLocationUpdates" to requestLocationUpdatesTo,
            "requestLocationUpdates" to requestLocationUpdatesFor,
            "requestLocationUpdates" to requestLocationUpdatesForTo,
            "requestSingleUpdate" to requestSingleUpdate,
            "requestSingleUpdate" to requestSingleUpdateTo,
            "registerGnssStatusCallback" to registerGnssStatusCallback,
            "registerGnssStatusCallback" to registerGnssStatusCallbackWith,
            "addGpsStatusListener" to addGpsStatusListener,
        )
    }

private fun BytecodeScope.redirectHardware(): Int =
    with(SpoofedHardware) {
        redirectCalls("android.hardware.Camera", "open", openCamera) +
            redirectCalls("android.hardware.Camera", "open", openCameraOf) +
            redirectOn(
                "android.hardware.camera2.CameraManager",
                "openCamera" to openCameraDevice,
                "openCamera" to openCameraDeviceWith,
            ) +
            redirectOn("android.media.AudioRecord", "startRecording" to startRecording, "startRecording" to startRecordingAt)
    }
