// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("SpoofedHardware")
@file:Suppress("DEPRECATION", "unused")

package app.reseam.universal.permissions

import android.Manifest.permission.CAMERA
import android.Manifest.permission.RECORD_AUDIO
import android.hardware.Camera
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.media.AudioRecord
import android.media.MediaSyncEvent
import android.os.Handler
import app.reseam.runtime.Export
import java.util.concurrent.Executor

/** The camera fails to open the way a camera another app holds does, which apps already handle. */
private fun cameraUnavailable(): Nothing = throw RuntimeException("Fail to connect to camera service")

@Export
fun openCamera(): Camera? = if (usesStandIn(CAMERA)) cameraUnavailable() else Camera.open()

@Export(name = "openCameraOf")
fun openCamera(cameraId: Int): Camera? = if (usesStandIn(CAMERA)) cameraUnavailable() else Camera.open(cameraId)

@Export(name = "openCameraDevice")
@Throws(CameraAccessException::class)
fun openCamera(manager: CameraManager, cameraId: String, callback: CameraDevice.StateCallback, handler: Handler?) {
    if (usesStandIn(CAMERA)) throw CameraAccessException(CameraAccessException.CAMERA_DISABLED)
    manager.openCamera(cameraId, callback, handler)
}

@Export(name = "openCameraDeviceWith")
@Throws(CameraAccessException::class)
fun openCamera(manager: CameraManager, cameraId: String, executor: Executor, callback: CameraDevice.StateCallback) {
    if (usesStandIn(CAMERA)) throw CameraAccessException(CameraAccessException.CAMERA_DISABLED)
    manager.openCamera(cameraId, executor, callback)
}

/** The recording never starts, so the app reads no audio. */
@Export
fun startRecording(recorder: AudioRecord) {
    if (!usesStandIn(RECORD_AUDIO)) recorder.startRecording()
}

@Export(name = "startRecordingAt")
fun startRecording(recorder: AudioRecord, syncEvent: MediaSyncEvent) {
    if (!usesStandIn(RECORD_AUDIO)) recorder.startRecording(syncEvent)
}
