// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.interaction

import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.youtube.YouTubePatchStrings
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.patches.youtube.internal.hookMainActivityTouch
import app.reseam.patches.youtube.internal.mainActivityInputHook
import app.reseam.patches.youtubecommon.RENDER_NEXT_PAINT_UNIT
import app.reseam.youtube.misc.bindings.SelectText
import app.reseam.youtube.settings.AppearanceSettings
import app.reseam.youtube.settings.YouTubeStrings

private val textDrawable = klass("Litho text drawable") {
    implements("com.facebook.litho.TextContent")
    extends("android.graphics.drawable.Drawable")
}

// A host asks each text it shows whether a touch is for it, such as a tap on a link in the text.
private val textTouched = method("Litho text touched") {
    inClass(textDrawable)
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params("android.view.MotionEvent")
    returns(Type.Boolean)
}

private val renderNextText = klass("RenderNext text") {
    implements("android.graphics.drawable.Drawable\$Callback")
    strings("TextPaintUnit")
}

private val renderNextTextTouched = method("RenderNext text touched") {
    inClass(renderNextText)
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params("android.view.MotionEvent", "android.view.View")
    returns(Type.Boolean)
}

private val paintUnitBounds = method("RenderNext paint unit bounds") {
    inClass(klass(RENDER_NEXT_PAINT_UNIT))
    params()
    returns("android.graphics.Rect")
}

val longPressToSelectText = patch(YouTubePatchStrings.longPressToSelectText) {
    description(YouTubePatchStrings.longPressToSelectTextDescription)
    compatibleWith(YOUTUBE)
    dependsOn(mainActivityInputHook)
    settings(youTubeSettings, section(YouTubeSettingsPages.Appearance, YouTubeStrings.sectionGeneral, AppearanceSettings.longPressToSelectText))

    execute {
        hookMainActivityTouch(SelectText.touch)
        textTouched.before { call(SelectText.textTouched, thisObject, param(0)) }
        hookRenderNextTexts()
    }
}

// Versions whose RenderNext texts have no content getter are sent no RenderNext elements.
private fun hookRenderNextTexts() {
    val content = renderNextText.methods("RenderNext text content") { params(); returns("java.lang.CharSequence") }.all.singleOrNull() ?: return
    renderNextTextTouched.before { call(SelectText.renderNextTextTouched, thisObject, param(0), param(1)) }
    SelectText.boundsOf.implement { returnValue(param(0).cast(RENDER_NEXT_PAINT_UNIT).call(paintUnitBounds)) }
    SelectText.contentOf.implement { returnValue(param(0).cast(renderNextText.descriptor).call(content)) }
}
