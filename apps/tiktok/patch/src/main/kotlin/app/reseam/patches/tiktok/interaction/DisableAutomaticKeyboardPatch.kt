// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.interaction

import app.reseam.patch.Type
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.tiktok.TikTokPatchStrings
import app.reseam.patches.tiktok.core.TIKTOK
import app.reseam.patches.tiktok.core.TikTokSettingsPages
import app.reseam.patches.tiktok.core.tiktokSettings
import app.reseam.tiktok.settings.InterfaceSettings
import app.reseam.tiktok.settings.TikTokStrings

val disableAutomaticKeyboard =
    patch(TikTokPatchStrings.disableAutomaticKeyboard) {
        description(TikTokPatchStrings.disableAutomaticKeyboardDescription)
        compatibleWith(TIKTOK)
        settings(
            tiktokSettings,
            section(
                TikTokSettingsPages.Video,
                TikTokStrings.sectionComments,
                InterfaceSettings.disableAutomaticKeyboard,
            ),
        )

        execute {
            gate(InterfaceSettings.disableAutomaticKeyboard) {
                keyboardStaysClosed.after {
                    whenFalse(thisObject.call(keyboardRequested)) { returnTrue() }
                }
            }
        }
    }

private val keyboardStaysClosed =
    method("keyboardStaysClosed") {
        name("isForceHideKeyboard")
        params()
        returns(Type.Boolean)
    }

private val keyboardRequested =
    method("keyboardRequested") {
        inClass(klass(keyboardStaysClosed.owner))
        name("isForceAutoOpenKeyboard")
    }
