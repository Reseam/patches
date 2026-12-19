// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.navigation

import app.reseam.instagram.settings.AppearanceSettings
import app.reseam.instagram.settings.InstagramStrings
import app.reseam.patch.enumConstant
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.instagram.InstagramPatchStrings
import app.reseam.patches.instagram.core.INSTAGRAM
import app.reseam.patches.instagram.core.InstagramSettingsPages
import app.reseam.patches.instagram.core.instagramSettings
import app.reseam.patches.instagram.core.signatureCheck

private const val USE_CASE = 0
private const val CHILDREN = 3
private val COUNTS = 4..5

val hideActivityBadge = patch(InstagramPatchStrings.hideActivityBadge) {
    description(InstagramPatchStrings.hideActivityBadgeDescription)
    compatibleWith(INSTAGRAM)
    dependsOn(signatureCheck)
    settings(instagramSettings, section(InstagramSettingsPages.Appearance, InstagramStrings.sectionAppearance, AppearanceSettings.hideActivityBadge))

    execute {
        gate(AppearanceSettings.hideActivityBadge) {
            // The dot, the number and the bubble all come from this badge; its children are likes, follows and comments.
            badge.method("<init>").before {
                whenEqual(param(USE_CASE), staticField(activityFeed)) {
                    param(CHILDREN).assign(nullObject)
                    COUNTS.forEach { param(it).assign(int(0)) }
                }
            }
        }
    }
}

private val badge = klass("badge") { strings("Badge(useCase=") }

private val activityFeed = klass("badgeUseCases") {
    extends("java.lang.Enum")
    strings("ACTIVITY_FEED", "DIRECTS_E2EE")
}.enumConstant("ACTIVITY_FEED")
