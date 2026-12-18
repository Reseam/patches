// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.notifications

import app.reseam.patch.Type
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.x.XPatchStrings
import app.reseam.patches.x.core.X
import app.reseam.patches.x.core.XSettingsPages
import app.reseam.patches.x.core.xSettings
import app.reseam.patches.x.featureswitches.disableFeatureSwitches
import app.reseam.patches.x.featureswitches.featureSwitchOverrides
import app.reseam.x.settings.AdsSettings
import app.reseam.x.settings.XStrings

private const val PROMPT_SWITCH = "x_lite_notifications_permission_prompt_enabled"

val hideNotificationPrompts = patch(XPatchStrings.hideNotificationPrompts) {
    description(XPatchStrings.hideNotificationPromptsDescription)
    compatibleWith(X)
    dependsOn(featureSwitchOverrides)
    settings(xSettings, section(XSettingsPages.Ads, XStrings.sectionNotifications, AdsSettings.hideNotificationPrompts))

    execute {
        disableFeatureSwitches(
            AdsSettings.hideNotificationPrompts,
            PROMPT_SWITCH,
            "x_lite_notifications_permission_banner_enabled",
            "x_lite_notifications_permission_immersive_page_enabled",
            "x_lite_notifications_permission_conversation_card_enabled",
        )
        // With its own prompt switched off, X asks Android for the permission at startup instead,
        // so this one read keeps reporting the switch as on.
        gate(AdsSettings.hideNotificationPrompts) {
            startupTasks.point { string(PROMPT_SWITCH) }
                .next { resultOf(Type.Boolean) }
                .captureAs("promptEnabled", Type.Boolean)
                .after { capture("promptEnabled").assign(bool(true)) }
        }
    }
}

// X's startup lambda. The only other reader is the prompt state getter, which returns a Boolean.
private val startupTasks = method("startupTasks") {
    strings(PROMPT_SWITCH)
    returns(Type.Object)
}
