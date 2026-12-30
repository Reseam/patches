// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.interaction

import app.reseam.instagram.feed.bindings.LikeAnimations
import app.reseam.instagram.settings.InstagramStrings
import app.reseam.instagram.settings.InteractionSettings
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.ref
import app.reseam.patch.fieldTarget
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.section
import app.reseam.patches.instagram.InstagramPatchStrings
import app.reseam.patches.instagram.core.INSTAGRAM
import app.reseam.patches.instagram.core.InstagramSettingsPages
import app.reseam.patches.instagram.core.USER_SESSION
import app.reseam.patches.instagram.core.instagramSettings
import app.reseam.patches.instagram.core.signatureCheck

val likeAnimation = patch(InstagramPatchStrings.likeAnimation) {
    description(InstagramPatchStrings.likeAnimationDescription)
    compatibleWith(INSTAGRAM)
    dependsOn(signatureCheck)
    settings(instagramSettings, section(InstagramSettingsPages.Social, InstagramStrings.sectionSocial, InteractionSettings.likeAnimation))

    execute {
        postDesign.after { returnValue(LikeAnimations.choose(staticField(designs), result).cast(design.descriptor)) }
        designsAllowed.before { whenTrue(LikeAnimations.isChosen()) { returnTrue() } }
    }
}

private val likeView = klass("com.instagram.ui.mediaactions.LikeActionView")

private val showDesign = likeView.method("setUpCustomLikesAnimation")

private val design get() = klass(showDesign.parameterTypes.single())

private val designs = fieldTarget("likeDesigns") {
    design.classDef.staticFields.single { it.fieldType == "[${design.descriptor}" }.ref
}

private val designDrawable = showDesign.point { invokeStatic { hasParam(design.descriptor) } }.callee("likeDesignDrawable")

private val postDesign = method("postLikeDesign") {
    inClass(klass(designDrawable.owner))
    paramCount(1)
    returns(design.descriptor)
}

private val designsAllowed = method("likeDesignSetup") {
    inClass(likeView)
    params(USER_SESSION, design.descriptor)
}.point { invokeStatic { params(USER_SESSION); returns(Type.Boolean) } }.callee("likeDesignsAllowed")
