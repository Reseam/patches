// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.instagram.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.text
import app.reseam.patch.settings.toggle

object LinkSettings : SettingsGroup(InstagramStrings) {
    val openExternally by toggle(default = true, icon = Vector.lucide("external-link"))
    val cleanShareLinks by toggle(default = true, icon = Vector.lucide("link-2-off"))

    val shareLinkProvider by
        choice(
            default = "off",
            choices =
                listOf(
                    Choice("kkinstagram.com", InstagramStrings.shareLinkProviderKkinstagramCom),
                    Choice("vxinstagram.com", InstagramStrings.shareLinkProviderVxinstagramCom),
                    Choice("kirkstagram.com", InstagramStrings.shareLinkProviderKirkstagramCom),
                    Choice("eeinstagram.com", InstagramStrings.shareLinkProviderEeinstagramCom),
                    Choice("custom", InstagramStrings.shareLinkProviderCustom),
                    Choice("off", InstagramStrings.shareLinkProviderOff),
                ),
            icon = Vector.lucide("share-2"),
        )
    val customShareLinkHost by text(default = "", icon = Vector.lucide("globe"))
}
