// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.media.download

import app.reseam.instagram.download.bindings.InstantDownloader
import app.reseam.instagram.download.bindings.InstantMedia
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.returnType
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patches.instagram.InstagramPatchStrings
import app.reseam.patches.instagram.core.INSTAGRAM
import app.reseam.patches.instagram.core.USER_SESSION
import app.reseam.patches.instagram.core.mediaModel
import app.reseam.patches.instagram.core.userModel
import app.reseam.patches.instagram.refs.mediaRefs

private const val INSTANTS_VIEWER_PLUGIN = "com.instagram.quicksnap.unified.QuickSnapViewerQPPlugin"
private const val INSTANTS_CAMERA_MODEL = "com.instagram.quicksnap.camera.domain.QuickSnapCameraViewModel"

private val instantViewer = klass("instantViewer") {
    hasInstanceField(INSTANTS_VIEWER_PLUGIN)
    hasInstanceField(INSTANTS_CAMERA_MODEL)
}

private val instantItem = klass("instantItem") {
    hasInstanceField(mediaModel.descriptor)
    hasInstanceField(userModel.descriptor)
    hasInstanceField(Type.List)
    // Items number themselves from a shared counter; Reels and live models with the same fields don't.
    custom {
        staticFields.any { it.fieldType == "Ljava/util/concurrent/atomic/AtomicLong;" } &&
            methods.any { it.returnType == "Lcom/instagram/common/typedurl/ImageUrl;" && it.parameterTypes.isEmpty() }
    }
}

private val instantScreen = klass("instantScreen") {
    implements("kotlin.jvm.functions.Function2")
    hasInstanceField(instantItem.descriptor)
    hasInstanceField(USER_SESSION)
    hasInstanceField("androidx.compose.runtime.MutableState")
    hasInstanceField("kotlin.jvm.functions.Function0")
}

private val viewerCreated = method("instantViewerCreated") {
    inClass(instantViewer)
    name("onViewCreated")
    returns(Type.Void)
    params(Type.View, "android.os.Bundle")
}

private val viewerDestroyed = method("instantViewerDestroyed") {
    inClass(instantViewer)
    name("onDestroyView")
    returns(Type.Void)
}

private val renderInstant = method("renderInstant") {
    inClass(instantScreen)
    name("invoke")
    returns(Type.Object)
    params(Type.Object, Type.Object)
}

val downloadInstants = patch(InstagramPatchStrings.downloadInstants) {
    description(InstagramPatchStrings.downloadInstantsDescription)
    compatibleWith(INSTAGRAM)
    dependsOn(mediaRefs, downloadMedia)

    execute {
        viewerCreated.after {
            InstantDownloader.attach(thisObject, param(0))
        }
        renderInstant.before {
            val item = thisObject.fieldOfType(instantItem.descriptor)
            InstantDownloader.showItem(item)
        }
        viewerDestroyed.before {
            InstantDownloader.detach(thisObject)
        }
        InstantMedia.media.implement {
            whenNotNull(param(0)) {
                returnValue(param(0).cast(instantItem.descriptor).fieldOfType(mediaModel.descriptor))
            }
            returnNull()
        }
    }
}
