// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("SpoofedRecorder")
@file:Suppress("DEPRECATION", "unused")

package app.reseam.universal.permissions

import android.Manifest.permission.CAMERA
import android.Manifest.permission.RECORD_AUDIO
import android.media.CamcorderProfile
import android.media.MediaRecorder
import app.reseam.runtime.Export
import java.io.IOException
import java.util.Collections
import java.util.WeakHashMap

/**
 * Recorders that asked for a spoofed microphone or camera. Android would refuse the source and then every step
 * after it, so they skip each step, and `prepare` fails with the IOException apps handle for a busy device.
 */
private val refused: MutableSet<MediaRecorder> = Collections.synchronizedSet(Collections.newSetFromMap(WeakHashMap()))

private inline fun MediaRecorder.unlessRefused(step: MediaRecorder.() -> Unit) {
    if (this !in refused) step()
}

@Export
fun setAudioSource(recorder: MediaRecorder, source: Int) {
    if (usesStandIn(RECORD_AUDIO)) refused.add(recorder) else recorder.unlessRefused { setAudioSource(source) }
}

@Export
fun setVideoSource(recorder: MediaRecorder, source: Int) {
    val camera = source == MediaRecorder.VideoSource.CAMERA || source == MediaRecorder.VideoSource.DEFAULT
    if (camera && usesStandIn(CAMERA)) refused.add(recorder) else recorder.unlessRefused { setVideoSource(source) }
}

@Export
fun setOutputFormat(recorder: MediaRecorder, format: Int) = recorder.unlessRefused { setOutputFormat(format) }

@Export
fun setAudioEncoder(recorder: MediaRecorder, encoder: Int) = recorder.unlessRefused { setAudioEncoder(encoder) }

@Export
fun setVideoEncoder(recorder: MediaRecorder, encoder: Int) = recorder.unlessRefused { setVideoEncoder(encoder) }

@Export
fun setVideoSize(recorder: MediaRecorder, width: Int, height: Int) = recorder.unlessRefused { setVideoSize(width, height) }

@Export
fun setVideoFrameRate(recorder: MediaRecorder, rate: Int) = recorder.unlessRefused { setVideoFrameRate(rate) }

@Export
fun setProfile(recorder: MediaRecorder, profile: CamcorderProfile) = recorder.unlessRefused { setProfile(profile) }

@Export
@Throws(IOException::class)
fun prepare(recorder: MediaRecorder) {
    if (recorder in refused) throw IOException("The microphone or camera is in use")
    recorder.prepare()
}

@Export
fun stop(recorder: MediaRecorder) = recorder.unlessRefused { stop() }

@Export
fun reset(recorder: MediaRecorder) {
    refused.remove(recorder)
    recorder.reset()
}
