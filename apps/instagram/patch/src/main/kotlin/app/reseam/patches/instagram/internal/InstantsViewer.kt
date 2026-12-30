// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.internal

import app.reseam.patch.CodeScope
import app.reseam.patch.Type
import app.reseam.patch.ValueRef
import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.proto

private const val INSTANTS_VIEWER_PLUGIN = "com.instagram.quicksnap.unified.QuickSnapViewerQPPlugin"
private const val MUTABLE_STATE = "androidx.compose.runtime.MutableState"
internal const val INSTANTS_CAMERA_MODEL = "com.instagram.quicksnap.camera.domain.QuickSnapCameraViewModel"

internal val instantViewer = klass("instantViewer") {
    hasInstanceField(INSTANTS_VIEWER_PLUGIN)
    hasInstanceField(INSTANTS_CAMERA_MODEL)
}

internal val instantsOpened = method("instantViewerCreated") {
    inClass(instantViewer)
    name("onViewCreated")
    returns(Type.Void)
    params(Type.View, "android.os.Bundle")
}

internal val instantsClosed = method("instantViewerDestroyed") {
    inClass(instantViewer)
    name("onDestroyView")
    returns(Type.Void)
}

private val instantsPage = klass("instantsPage") {
    extends("java.lang.Enum")
    strings("CAMERA", "CONSUMPTION")
}

internal val instantsPageShown = method("instantsPageShown") {
    inClass(instantViewer)
    returns(Type.Void)
    params(instantViewer.descriptor, instantsPage.descriptor)
}

private val instantsPageState = instantsPageShown.field("instantsPageState") { type(MUTABLE_STATE) }

/** The page [viewer] is on, which it opens without a call to [instantsPageShown]. */
internal fun CodeScope.currentInstantsPage(viewer: ValueRef): ValueRef =
    viewer.field(instantsPageState).callInterface(MUTABLE_STATE, "getValue", proto(Type.Object)).cast(instantsPage.descriptor)
