// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubecommon

import app.reseam.patch.ExtMethod
import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.ref
import app.reseam.patch.dex.returnType
import app.reseam.patch.field
import app.reseam.patch.fieldTarget
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.youtube.colors.bindings.LikeAnimation

private const val THROWABLE = "Ljava/lang/Throwable;"
private const val OBJECT = "Ljava/lang/Object;"

private val composition = method("animation toString") { name("toString"); strings("LottieComposition:\n") }

/** Passes each view that shows the like button's animation to [hook], a static `(View, Object) -> void`. */
fun PatchRuntime.hookLikeAnimation(hook: ExtMethod) {
    val loadFromText = method("animation from its text") {
        inClass(klass("animation factory") { strings("Lottie only supports bodymovin >= 4.4.0") })
        flags(AccessFlags.STATIC)
        params(Type.String, Type.String)
        // The other loader returns a task.
        custom { bytecode.findClass(returnType)?.instanceFields.orEmpty().any { it.fieldType == THROWABLE } }
    }
    val loaded = fieldTarget("loaded animation") { klass(loadFromText.returnType).classDef.instanceFields.single { it.fieldType == OBJECT }.ref }
    loadFromText.after { LikeAnimation.loaded(param(0), result.field(loaded)) }

    val download = method("animation download") { name("call"); params(); strings("LottieFetchResult close failed ") }
    val address = fieldTarget("animation address") { klass(download.owner).classDef.instanceFields.first { it.fieldType == Type.String }.ref }
    download.after { LikeAnimation.loaded(thisObject.field(address), result.cast(loadFromText.returnType).field(loaded)) }

    method("show animation") { inClass(klass("com.airbnb.lottie.LottieAnimationView")); params(composition.owner); returns(Type.Void) }
        .after { call(hook, thisObject, param(0)) }
}
