// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.media

import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.appEntry
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.x.XPatchStrings
import app.reseam.patches.x.core.X
import app.reseam.patches.x.core.XSettingsPages
import app.reseam.patches.x.core.xSettings
import app.reseam.x.settings.VideoSettings
import app.reseam.x.settings.XStrings
import app.reseam.x.video.bindings.SystemBars

val hideSystemBars = patch(XPatchStrings.hideSystemBars) {
    description(XPatchStrings.hideSystemBarsDescription)
    compatibleWith(X)
    settings(xSettings, section(XSettingsPages.Media, XStrings.sectionVideo, VideoSettings.hideSystemBars))

    execute {
        appEntry { SystemBars.initSystemBars(application) }
        gate(VideoSettings.hideSystemBars) {
            overlaySetters.all.forEach { setter ->
                setter.after { whenTrue(paramOfType(Type.Boolean)) { SystemBars.show() } otherwise { SystemBars.hide() } }
            }
        }
        // X shows its own bars when the player closes, but not when a profile slides over it.
        appBars.after { whenTrue(paramOfType(Type.Boolean)) { SystemBars.show() } }
        playerEvents.before { whenInstanceOf(param(0), profileSwiped.descriptor) { SystemBars.show() } }
    }
}

private val overlayVisibility = method("videoOverlayVisibility") {
    name("setVisible")
    calledBy(overlayChanges)
}

private val overlaySetters = methods("videoOverlaySetters") {
    name("setVisible")
    custom { overlayVisibility.owner in classDef.interfaces }
}

private val appBars = method("appBars") {
    paramCount(2)
    param(1, Type.Boolean)
    returns(Type.Void)
    calls { name("setVisible") }
}

private val profileSwiped = klass("videoProfileSwiped") { strings("VideoProfileSwiped") }

private val playerEvents = method("videoPlayerEvents") {
    params(profileSwiped.classDef.interfaces.single())
}
