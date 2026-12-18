// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.toggle

object LinkSettings : SettingsGroup(XStrings, X_KEYS) {
    val canonicalLinks by toggle(default = true, icon = Vector.lucide("link"))
    val customUrlHandling by toggle(default = true, icon = Vector.lucide("external-link"))
    val openPostLinks by toggle(default = true, icon = Vector.lucide("message-square-share"))
    val removeShareTracking by toggle(default = true, icon = Vector.lucide("link-2-off"))

    val shareLinkProvider by
        choice(
            default = "off",
            choices =
                listOf(
                    Choice("fixvx.com", XStrings.shareLinkProviderFixvxCom),
                    Choice("fxtwitter.com", XStrings.shareLinkProviderFxtwitterCom),
                    Choice("vxtwitter.com", XStrings.shareLinkProviderVxtwitterCom),
                    Choice("fixupx.com", XStrings.shareLinkProviderFixupxCom),
                    Choice("off", XStrings.shareLinkProviderOff),
                ),
            icon = Vector.lucide("share-2"),
        )
}
