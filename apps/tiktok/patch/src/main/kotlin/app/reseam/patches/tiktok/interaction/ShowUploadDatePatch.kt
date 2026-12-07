// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:Suppress("unused")

package app.reseam.patches.tiktok.interaction

import app.reseam.patch.Type
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.tiktok.TikTokPatchStrings
import app.reseam.patches.tiktok.core.TIKTOK
import app.reseam.patches.tiktok.core.TikTokSettingsPages
import app.reseam.patches.tiktok.core.VIDEO_ITEM_PARAMS
import app.reseam.patches.tiktok.core.tiktokSettings
import app.reseam.tiktok.interaction.bindings.UploadDate
import app.reseam.tiktok.settings.InterfaceSettings
import app.reseam.tiktok.settings.TikTokStrings

val showUploadDate =
    patch(TikTokPatchStrings.showUploadDate) {
        description(TikTokPatchStrings.showUploadDateDescription)
        compatibleWith(TIKTOK)
        settings(
            tiktokSettings,
            section(
                TikTokSettingsPages.Video,
                TikTokStrings.sectionOverlay,
                InterfaceSettings.showUploadDate,
            ),
        )

        execute {
            // postTimeText is the state's last String; argument 0 is the receiver.
            val postTime = authorInfoStateConstructor.parameterTypes.lastIndexOf(Type.String) + 1
            gate(InterfaceSettings.showUploadDate) {
                // TikTok's own time, where it shows one, would repeat the date.
                authorInfoTime.alwaysReturn("")
                log.info("Upload date: ${authorInfoTime.descriptor} blanks TikTok's post time.")
                check(authorInfoStateBuilds.all.isNotEmpty()) { "No author info states built" }
                authorInfoStateBuilds.forEach {
                    captureArgumentAs("postTime", postTime).before {
                        val aweme = paramOfType(VIDEO_ITEM_PARAMS).call(videoItemAweme)
                        capture("postTime")
                            .assign(call(UploadDate.postTime, capture("postTime"), aweme))
                    }
                }
                log.info(
                    "Upload date: ${authorInfoUpdate.descriptor} shows the upload date in ${authorInfoStateBuilds.all.size} author info states."
                )
            }
        }
    }
