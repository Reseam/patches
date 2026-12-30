// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.messages

import app.reseam.patch.Type
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.tiktok.TikTokPatchStrings
import app.reseam.patches.tiktok.core.TIKTOK
import app.reseam.patches.tiktok.core.TikTokSettingsPages
import app.reseam.patches.tiktok.core.tiktokSettings
import app.reseam.tiktok.settings.MessageSettings
import app.reseam.tiktok.settings.TikTokStrings

val disableStreakAnimation =
    patch(TikTokPatchStrings.disableStreakAnimation) {
        description(TikTokPatchStrings.disableStreakAnimationDescription)
        compatibleWith(TIKTOK)
        settings(
            tiktokSettings,
            section(
                TikTokSettingsPages.Inbox,
                TikTokStrings.sectionMessages,
                MessageSettings.disableStreakAnimation,
            ),
        )

        execute {
            gate(MessageSettings.disableStreakAnimation) {
                animationEnabled.after { capture("enabled").assign(bool(false)) }
            }
        }
    }

private val animationEnabled =
    klass("com.ss.android.ugc.aweme.im.sdk.chat.ui.base.assems.alphavideo.StreakAlphaVideoAssem")
        .method("onViewCreated")
        .point { invokeStatic { returns(Type.Boolean) } }
        .next { resultOf(Type.Boolean) }
        .captureAs("enabled")
