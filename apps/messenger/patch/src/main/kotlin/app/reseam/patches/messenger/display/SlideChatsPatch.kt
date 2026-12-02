// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.display

import app.reseam.messenger.display.bindings.Motion
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.messenger.settings.ThemeSettings
import app.reseam.patch.after
import app.reseam.patch.className
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.FRAGMENT
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.chatFragment
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.signatureCheck

val slideChats = patch(MessengerPatchStrings.slideChats) {
    description(MessengerPatchStrings.slideChatsDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck)
    settings(messengerSettings, section(MessengerSettingsPages.Appearance, MessengerStrings.sectionTheme, ThemeSettings.slideChats))

    execute {
        val chatScreen = className(chatFragment.descriptor)
        fragmentAnimation.after {
            whenNull(result) { returnValue(Motion.chatAnimation(thisObject, param(1), string(chatScreen))) }
        }
    }
}

private val fragmentAnimation = klass(FRAGMENT).method("onCreateAnimation")
