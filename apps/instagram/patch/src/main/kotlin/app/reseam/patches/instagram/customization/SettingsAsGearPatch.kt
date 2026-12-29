// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.customization

import app.reseam.instagram.settings.AppearanceSettings
import app.reseam.instagram.settings.InstagramStrings
import app.reseam.instagram.settings.bindings.ProfileSettingsGear
import app.reseam.patch.Type
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.instagram.InstagramPatchStrings
import app.reseam.patches.instagram.core.INSTAGRAM
import app.reseam.patches.instagram.core.InstagramSettingsPages
import app.reseam.patches.instagram.core.USER_SESSION
import app.reseam.patches.instagram.core.instagramSettings
import app.reseam.patches.instagram.core.resourceId
import app.reseam.patches.instagram.core.settingsEntry

val settingsAsGear = patch(InstagramPatchStrings.settingsAsGear) {
    description(InstagramPatchStrings.settingsAsGearDescription)
    compatibleWith(INSTAGRAM)
    dependsOn(settingsEntry)
    settings(instagramSettings, section(InstagramSettingsPages.Appearance, InstagramStrings.sectionAppearance, AppearanceSettings.settingsAsGear))

    execute {
        val menuIcon = resourceId("drawable", "instagram_menu_outline_24")
        val createButton = resourceId("id", "profile_header_create_button")
        // Accounts without ProfileActionBar get the app's general top bar, filled here.
        val generalBarMenu = method("generalProfileBar") {
            literals(menuIcon, createButton)
            returns(Type.Void)
        }.point { literal(menuIcon) }
            .next { resultOf(Type.View) }
            .captureAs("menu")
        gate(AppearanceSettings.settingsAsGear) {
            profileBarFilled.after { ProfileSettingsGear.addToFilledBar(param(3), param(4)) }
            generalBarMenu.after { ProfileSettingsGear.addBeside(capture("menu")) }
        }
    }
}

private val profileBar = method("profileBar") {
    inClass(klass("com.instagram.profile.actionbar.ProfileActionBar"))
    hasParam(USER_SESSION)
    returns(Type.Void)
}

private val profileBarFilled = method("profileBarFilled") {
    calledBy(profileBar)
    hasParam(Type.List)
    returns(Type.Void)
}
