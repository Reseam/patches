// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.layout

import app.reseam.patch.after
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.youtube.YouTubePatchStrings
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.youtube.misc.bindings.AppAnimations
import app.reseam.youtube.settings.AppearanceSettings
import app.reseam.youtube.settings.YouTubeStrings

val changeAppAnimations = patch(YouTubePatchStrings.changeAppAnimations) {
    description(YouTubePatchStrings.changeAppAnimationsDescription)
    compatibleWith(YOUTUBE)
    settings(youTubeSettings, section(YouTubeSettingsPages.Appearance, YouTubeStrings.sectionGeneral, AppearanceSettings.appAnimations))

    execute {
        animationDecision.after {
            result.assign(AppAnimations.decision(result).cast(animationDecision.returnType))
        }
    }
}

// The server tells the app, per kind of animation, whether to play it in full, throttled or not at all.
private val animationDecision = method("animation decision") {
    strings("ANIMATION_CATEGORY_ANIMATED_SUBSCRIBE_BUTTON")
}
