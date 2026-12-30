// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.profile

import app.reseam.instagram.settings.AppearanceSettings
import app.reseam.instagram.settings.InstagramStrings
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.points
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.instagram.InstagramPatchStrings
import app.reseam.patches.instagram.core.BOOLEAN
import app.reseam.patches.instagram.core.INSTAGRAM
import app.reseam.patches.instagram.core.InstagramSettingsPages
import app.reseam.patches.instagram.core.USER_SESSION
import app.reseam.patches.instagram.core.instagramSettings
import app.reseam.patches.instagram.core.signatureCheck
import app.reseam.patches.instagram.internal.profileActionBar

private val SHOW_BADGE_KEY = "show_text_post_app_badge".hashCode().toLong()

val hideThreadsBadge = patch(InstagramPatchStrings.hideThreadsBadge) {
    description(InstagramPatchStrings.hideThreadsBadgeDescription)
    compatibleWith(INSTAGRAM)
    dependsOn(signatureCheck)
    settings(
        instagramSettings,
        section(
            InstagramSettingsPages.Appearance,
            InstagramStrings.sectionAppearance,
            AppearanceSettings.hideThreadsBadge,
            AppearanceSettings.hideThreadsIcon,
        ),
    )

    execute {
        gate(AppearanceSettings.hideThreadsBadge) {
            badgeReads.forEach {
                captureAs("showBadge", BOOLEAN).after { capture("showBadge").assign(nullObject) }
            }
            threadsProfileBanner.alwaysReturn()
        }
        gate(AppearanceSettings.hideThreadsIcon) { ownProfileThreadsIcon.alwaysReturn(false) }
    }
}

private val badgeReads = methods("threadsBadgeReaders") { literals(SHOW_BADGE_KEY) }
    .points("threadsBadgeReads") {
        literal(SHOW_BADGE_KEY)
        then { invokeInterface { params(Type.Int); returns(BOOLEAN) } }
        then { resultOf(BOOLEAN) }
    }

private val threadsBannerEligible = method("threadsBannerEligible") {
    literals(SHOW_BADGE_KEY, "text_post_app_badge_label".hashCode().toLong())
    returns(Type.Boolean)
}

// Returns without adding its chip for users without Threads, so skipping it leaves no gap.
private val threadsProfileBanner = method("threadsProfileBanner") {
    calls(threadsBannerEligible)
    literals("text_post_new_post_count".hashCode().toLong())
}

private val ownProfileThreadsIcon = method("ownProfileThreadsIcon") {
    calledBy(profileActionBar)
    params(USER_SESSION, Type.Boolean, Type.Boolean)
    returns(Type.Boolean)
}
