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
import app.reseam.patches.tiktok.core.VIDEO_ITEM_PARAMS
import app.reseam.patches.tiktok.core.tiktokSettings
import app.reseam.tiktok.settings.InterfaceSettings
import app.reseam.tiktok.settings.TikTokStrings

private const val FEED_ENTRANCE = "com.ss.android.ugc.aweme.tako.otherpage.feed.mainentrance"

val hideTakoButton =
    patch(TikTokPatchStrings.hideTakoButton) {
        description(TikTokPatchStrings.hideTakoButtonDescription)
        compatibleWith(TIKTOK)
        settings(
            tiktokSettings,
            section(
                TikTokSettingsPages.Video,
                TikTokStrings.sectionVideoButtons,
                InterfaceSettings.hideTakoButton,
            ),
        )

        execute {
            gate(InterfaceSettings.hideTakoButton) {
                takoSlotShown.alwaysReturn(false)
                takoBottomEntrance.alwaysReturnNull()
            }
        }
    }

private val takoSlotShown =
    method("takoSlotShown") {
        inClass(klass("com.ss.android.ugc.aweme.feed.assem.tikbot.TakoTrigger"))
        params(VIDEO_ITEM_PARAMS)
        returns(Type.Boolean)
    }

private val takoBottomEntrance =
    method("takoBottomEntrance") {
        calls {
            owner("$FEED_ENTRANCE.ui.TakoRightBottomFixedEntrance")
            name("<init>")
        }
    }
