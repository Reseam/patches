// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.timeline

import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.dex.ref
import app.reseam.patch.fieldTarget
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.point
import app.reseam.x.postfilters.bindings.PhotoText

internal fun PatchRuntime.implementPhotoText() {
    PhotoText.newRecognizer.implement {
        newInstance(mlKit.owner, "(${Type.Context})V", param(0)).call(mlKit)
        returnValue(call(textRecognizer, staticField(recognizerOptions)))
    }
    PhotoText.readText.implement {
        val reading = param(0).cast(textRecognizer.returnType).call(startReading, call(recognizerPhoto, param(1), int(0)))
        val text = callStatic(
            TASKS, awaitTask.name, awaitTask.proto,
            reading, long(READING_TIMEOUT_MS), enumValue("java.util.concurrent.TimeUnit", "MILLISECONDS"),
        )
        returnValue(text.cast(recognizedText.owner).field(recognizedText))
    }
}

private const val TASKS = "com.google.android.gms.tasks.Tasks"

private const val READING_TIMEOUT_MS = 10_000L

private val findPhotoText = method("findPhotoText") { strings("ML Kit could not create a text recognizer") }

private val startMlKit = findPhotoText.point { invokeVirtual { params(); returns(Type.Void) } }

private val mlKit = startMlKit.callee("mlKit")

private val textRecognizer = startMlKit.next { invokeStatic() }.callee("textRecognizer")

private val recognizerOptions = findPhotoText.point { field { type(textRecognizer.parameterTypes.single()) } }.field("recognizerOptions")

private val recognizerPhoto = findPhotoText.point { invokeStatic { params("android.graphics.Bitmap", Type.Int) } }.callee("recognizerPhoto")

private val startReading = findPhotoText.point { invokeVirtual { returns("com.google.android.gms.tasks.Task") } }.callee("startReading")

private val awaitTask = method("awaitTask") {
    inClass(klass(TASKS))
    params("com.google.android.gms.tasks.Task", Type.Long, "java.util.concurrent.TimeUnit")
}

private val textPlaces = findPhotoText.point { invokeStatic { paramCount(3); returns(Type.List) } }.callee("textPlaces")

private val recognizedText = fieldTarget("recognizedText") {
    klass(textPlaces.parameterTypes.first()).classDef.instanceFields.single { it.fieldType == Type.String }.ref
}
