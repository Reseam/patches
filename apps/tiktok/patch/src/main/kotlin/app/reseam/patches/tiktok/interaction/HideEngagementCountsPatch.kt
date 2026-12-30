// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.interaction

import app.reseam.patch.MethodRefMatch
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.points
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.tiktok.TikTokPatchStrings
import app.reseam.patches.tiktok.core.TIKTOK
import app.reseam.patches.tiktok.core.TikTokSettingsPages
import app.reseam.patches.tiktok.core.tiktokSettings
import app.reseam.tiktok.settings.InterfaceSettings
import app.reseam.tiktok.settings.TikTokStrings

val hideEngagementCounts =
    patch(TikTokPatchStrings.hideEngagementCounts) {
        description(TikTokPatchStrings.hideEngagementCountsDescription)
        compatibleWith(TIKTOK)
        settings(
            tiktokSettings,
            section(
                TikTokSettingsPages.Video,
                TikTokStrings.sectionVideoButtons,
                InterfaceSettings.hideEngagementCounts,
            ),
        )

        execute {
            gate(InterfaceSettings.hideEngagementCounts) {
                listOf(likeCount, commentCount, saveCount, shareCount).forEach { label ->
                    label
                        .points("countText") { invokeVirtual { setsText() } }
                        .forEach {
                            captureArgumentAs("count", 1).before {
                                capture("count").assign(string(""))
                            }
                        }
                }
            }
        }
    }

private val likeCount =
    method("likeCount") {
        strings("digg_assem")
        calls { setsText() }
    }

private val commentCount =
    method("commentCount") {
        strings("comment_assem")
        calls { setsText() }
    }

private val saveCount =
    method("saveCount") {
        inClass(klass(SAVE_BUTTON))
        calls { setsText() }
    }

private val shareCount =
    method("shareCount") {
        strings("share", "adjustLongTextSize")
        calls { setsText() }
    }

private fun MethodRefMatch.setsText() {
    owner("android.widget.TextView")
    name("setText")
}
