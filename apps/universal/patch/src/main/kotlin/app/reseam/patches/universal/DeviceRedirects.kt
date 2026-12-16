// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.universal

import app.reseam.patch.BytecodeScope
import app.reseam.patches.bundle.redirectInstanceCalls
import app.reseam.universal.permissions.bindings.SpoofedHardware
import app.reseam.universal.permissions.bindings.SpoofedLocation
import app.reseam.universal.permissions.bindings.SpoofedRecorder
import app.reseam.universal.permissions.bindings.SpoofedTelecom
import app.reseam.universal.permissions.bindings.SpoofedTelephony

private const val TELEPHONY_MANAGER = "android.telephony.TelephonyManager"
private const val LOCATION_MANAGER = "android.location.LocationManager"
private const val CAMERA_MANAGER = "android.hardware.camera2.CameraManager"

internal fun BytecodeScope.redirectTelephony(): Int =
    with(SpoofedTelephony) {
        redirectInstanceCalls(
            getDeviceId, getImei, getMeid, getSubscriberId, getSimSerialNumber, getVoiceMailNumber, getLine1Number,
            getCallState, getNetworkType, getDataNetworkType, getVoiceNetworkType, getServiceState, getAllCellInfo,
            getCellLocation, listen, registerTelephonyCallback, requestCellInfoUpdate,
        ) +
            redirectCalls(TELEPHONY_MANAGER, "getDeviceId", getDeviceIdOf) +
            redirectCalls(TELEPHONY_MANAGER, "getImei", getImeiOf)
    }

/** SIM details, messages and calls. Without the phone permission a direct call can't start, so it opens the dialer. */
internal fun BytecodeScope.redirectTelecom(spoofed: Set<String>): Int {
    val dialer = if (permission("CALL_PHONE") in spoofed) replaceAllStrings("android.intent.action.CALL", "android.intent.action.DIAL") else 0

    return dialer + with(SpoofedTelecom) {
        redirectInstanceCalls(
            getActiveSubscriptionInfoList, getActiveSubscriptionInfoCount, getActiveSubscriptionInfo,
            getActiveSubscriptionInfoForSimSlotIndex, getPhoneNumber,
            sendTextMessage, sendMultipartTextMessage, sendDataMessage,
            getCallCapablePhoneAccounts, isInCall, placeCall, endCall, acceptRingingCall,
        )
    }
}

internal fun BytecodeScope.redirectLocation(): Int =
    with(SpoofedLocation) {
        redirectInstanceCalls(
            getLastKnownLocation, getCurrentLocation, requestLocationUpdates, requestSingleUpdate,
            registerGnssStatusCallback, addGpsStatusListener,
        ) +
            redirectCalls(LOCATION_MANAGER, "getCurrentLocation", getCurrentLocationFor) +
            listOf(requestLocationUpdatesOn, requestLocationUpdatesWith, requestLocationUpdatesTo, requestLocationUpdatesFor, requestLocationUpdatesForTo)
                .sumOf { redirectCalls(LOCATION_MANAGER, "requestLocationUpdates", it) } +
            redirectCalls(LOCATION_MANAGER, "requestSingleUpdate", requestSingleUpdateTo) +
            redirectCalls(LOCATION_MANAGER, "registerGnssStatusCallback", registerGnssStatusCallbackWith)
    }

internal fun BytecodeScope.redirectHardware(spoofed: Set<String>): Int {
    val camera = if (CAMERA_PERMISSIONS.any(spoofed::contains)) redirectCamera() else 0
    val microphone = if (MICROPHONE_PERMISSIONS.any(spoofed::contains)) redirectMicrophone() else 0

    val recorder = with(SpoofedRecorder) {
        redirectInstanceCalls(
            setAudioSource, setVideoSource, setOutputFormat, setAudioEncoder, setVideoEncoder, setVideoSize,
            setVideoFrameRate, setProfile, prepare, stop, reset,
        )
    }
    return camera + microphone + recorder
}

private fun BytecodeScope.redirectCamera(): Int =
    with(SpoofedHardware) {
        redirectCalls("android.hardware.Camera", "open", openCamera) +
            redirectCalls("android.hardware.Camera", "open", openCameraOf) +
            redirectCalls(CAMERA_MANAGER, "openCamera", openCameraDevice) +
            redirectCalls(CAMERA_MANAGER, "openCamera", openCameraDeviceWith)
    }

private fun BytecodeScope.redirectMicrophone(): Int =
    with(SpoofedHardware) {
        redirectInstanceCalls(build, startRecording, stop) + redirectCalls("android.media.AudioRecord", "startRecording", startRecordingAt)
    }
