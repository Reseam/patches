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
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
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

/**
 * A recorder Android can't set up without the microphone. The builder refuses one, but the constructor returns it
 * uninitialized, which apps check for, so the app gets that instead of a crash.
 */
@Export
fun build(builder: AudioRecord.Builder): AudioRecord =
    try {
        builder.build()
    } catch (refused: UnsupportedOperationException) {
        if (!usesStandIn(RECORD_AUDIO)) throw refused
        unavailableRecorder()
    }

private fun unavailableRecorder(): AudioRecord {
    val rate = 16_000
    val channel = AudioFormat.CHANNEL_IN_MONO
    val encoding = AudioFormat.ENCODING_PCM_16BIT
    return AudioRecord(MediaRecorder.AudioSource.MIC, rate, channel, encoding, AudioRecord.getMinBufferSize(rate, channel, encoding))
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

@Export
fun stop(recorder: AudioRecord) {
    if (recorder.state == AudioRecord.STATE_INITIALIZED || !usesStandIn(RECORD_AUDIO)) recorder.stop()
}
