// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.navigation

import app.reseam.instagram.navigation.bindings.EdgeToEdge
import app.reseam.instagram.navigation.bindings.GlassBar
import app.reseam.instagram.navigation.bindings.NavigationBar
import app.reseam.instagram.settings.InstagramStrings
import app.reseam.instagram.settings.NavigationSettings
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.onShown
import app.reseam.patch.settings.section
import app.reseam.patches.instagram.InstagramPatchStrings
import app.reseam.patches.instagram.core.DRAWABLE
import app.reseam.patches.instagram.core.INSTAGRAM
import app.reseam.patches.instagram.core.InstagramSettingsPages
import app.reseam.patches.instagram.core.USER_SESSION
import app.reseam.patches.instagram.core.instagramSettings
import app.reseam.patches.instagram.core.signatureCheck
import app.reseam.patches.instagram.internal.applyBarStyle

private const val INSET_DRAWABLE = "android.graphics.drawable.InsetDrawable"

val navigationBarStyle = patch(InstagramPatchStrings.navigationBarStyle) {
    description(InstagramPatchStrings.navigationBarStyleDescription)
    compatibleWith(INSTAGRAM)
    dependsOn(signatureCheck)
    settings(instagramSettings, section(InstagramSettingsPages.Appearance, InstagramStrings.sectionNavigation, NavigationSettings.barStyle))

    execute {
        onShown(NavigationSettings.barStyle) { returnValue(EdgeToEdge.drawsEdgeToEdge()) }
        floatingBarEnabled.after { returnValue(NavigationBar.floats(result)) }
        floatingBarBackground.before { capture("background").assign(GlassBar.overGlass(capture("background"), param(1))) }
    }
}

private val floatingBarBackground = method("floatingBarBackground") {
    inClass(klass(applyBarStyle.owner))
    calls { owner(INSET_DRAWABLE); name("<init>") }
    param(1, Type.View)
}.point { invokeDirect { owner(INSET_DRAWABLE); name("<init>") } }
    .next { invokeStatic { params(DRAWABLE, Type.View, Type.Int) } }
    .captureArgumentAs("background", 0, INSET_DRAWABLE)

private val barStyle get() = klass(applyBarStyle.parameterTypes.last())

private val floatingBarEnabled = method("barStyleOnCreate") {
    inClass(klass("com.instagram.mainactivity.InstagramMainActivity"))
    calls(applyBarStyle)
    hasParam("java.lang.Class")
}.point { field { type(barStyle.descriptor) } }
    .previous { invokeStatic { params(USER_SESSION); returns(Type.Boolean) } }
    .callee("floatingBarEnabled")
