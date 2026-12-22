// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.interaction

import app.reseam.patch.Type
import app.reseam.patch.addMethod
import app.reseam.patch.before
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.section
import app.reseam.patches.youtube.YouTubePatchStrings
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.youtube.misc.bindings.Pinch
import app.reseam.youtube.misc.bindings.ZoomedImages
import app.reseam.youtube.settings.AppearanceSettings
import app.reseam.youtube.settings.YouTubeStrings

// A pinch on an image zooms a copy of it above the app, which these move back when it ends. One belongs to the image
// view, which passes itself, and newer releases also have one that draws images without a view.
private val viewRelease = method("zoomed image release") {
    strings("scaleX", "scaleY", "translationX", "translationY")
    params(Type.View)
}
private val drawnRelease = methods("drawn zoomed image release") {
    strings("scaleX", "scaleY", "x", "y")
    params()
    returns(Type.Void)
}

val keepPostImagesZoomed = patch(YouTubePatchStrings.keepPostImagesZoomed) {
    description(YouTubePatchStrings.keepPostImagesZoomedDescription)
    compatibleWith(YOUTUBE)
    settings(youTubeSettings, section(YouTubeSettingsPages.Appearance, YouTubeStrings.sectionGeneral, AppearanceSettings.keepPostImagesZoomed))

    execute {
        (listOf(viewRelease) + drawnRelease.all).forEach { release ->
            val image = release.point("zoomed image") { invokeStatic { owner("android.animation.ObjectAnimator"); name("ofFloat") } }.writer(0).field()
            val takesPost = release.parameterTypes.isNotEmpty()
            val pinch = klass(release.owner)
            pinch.classDef.addInterface(Pinch.descriptor)
            pinch.addMethod("patch_release", "(Landroid/view/View;)V") {
                if (takesPost) thisObject.call(release, param(0)) else thisObject.call(release)
                returnVoid()
            }
            release.before {
                whenTrue(ZoomedImages.keep(thisObject, thisObject.field(image), if (takesPost) param(0) else nullObject)) { returnVoid() }
            }
        }
    }
}
