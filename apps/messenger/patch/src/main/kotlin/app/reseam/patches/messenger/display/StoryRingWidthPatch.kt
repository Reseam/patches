// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.display

import app.reseam.messenger.display.bindings.Avatars
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.messenger.settings.ThemeSettings
import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.signatureCheck

private const val PAINT = "android.graphics.Paint"

val storyRingWidth = patch(MessengerPatchStrings.storyRingWidth) {
    description(MessengerPatchStrings.storyRingWidthDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck)
    settings(messengerSettings, section(MessengerSettingsPages.Appearance, MessengerStrings.sectionTheme, ThemeSettings.storyRingWidth))

    execute { ringStroke.before { param(0).assign(Avatars.storyRingWidth(param(0))) } }
}

// The story ring drawable's stroke setter, the one place its width changes.
private val ringStroke = method("storyRingStroke") {
    params(Type.Float)
    returns(Type.Void)
    calls { owner(PAINT); name("setStrokeWidth") }
    calls { owner(PAINT); name("getStrokeWidth") }
    calls { name("invalidateSelf") }
}
