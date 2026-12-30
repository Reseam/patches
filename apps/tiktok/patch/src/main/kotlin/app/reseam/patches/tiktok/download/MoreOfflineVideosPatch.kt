// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.download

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
import app.reseam.tiktok.download.bindings.OfflineVideos
import app.reseam.tiktok.settings.DownloadSettings
import app.reseam.tiktok.settings.TikTokStrings

val moreOfflineVideos =
    patch(TikTokPatchStrings.moreOfflineVideos) {
        description(TikTokPatchStrings.moreOfflineVideosDescription)
        compatibleWith(TIKTOK)
        settings(
            tiktokSettings,
            section(
                TikTokSettingsPages.Downloads,
                TikTokStrings.sectionDownloads,
                DownloadSettings.moreOfflineVideos,
            ),
        )

        execute {
            gate(DownloadSettings.moreOfflineVideos) {
                offlineChoices.after { returnValue(OfflineVideos.withMore(result)) }
            }
        }
    }

private val offlineChoices =
    klass("com.ss.android.ugc.aweme.offlinemode.ui.sheet.OfflineModeSheetPageAssem")
        .method("onAssemPostCreate")
        .point {
            invokeStatic {
                params()
                returns(Type.List)
            }
        }
        .callee("offlineChoices")
