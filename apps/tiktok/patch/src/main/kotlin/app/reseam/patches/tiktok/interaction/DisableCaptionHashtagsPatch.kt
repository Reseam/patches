// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.interaction

import app.reseam.patch.Type
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.tiktok.TikTokPatchStrings
import app.reseam.patches.tiktok.core.TIKTOK
import app.reseam.patches.tiktok.core.TikTokSettingsPages
import app.reseam.patches.tiktok.core.tiktokSettings
import app.reseam.tiktok.settings.InterfaceSettings
import app.reseam.tiktok.settings.TikTokStrings

val disableCaptionHashtags =
    patch(TikTokPatchStrings.disableCaptionHashtags) {
        description(TikTokPatchStrings.disableCaptionHashtagsDescription)
        compatibleWith(TIKTOK)
        settings(
            tiktokSettings,
            section(
                TikTokSettingsPages.Video,
                TikTokStrings.sectionCaptions,
                InterfaceSettings.disableCaptionHashtags,
            ),
        )

        execute {
            gate(InterfaceSettings.disableCaptionHashtags) {
                captionLinkTaps.all
                    .also {
                        check(it.size == 2) { "Expected two caption handlers, found ${it.size}" }
                    }
                    .forEach {
                        it.before {
                            val type = param(0).callVirtual(CAPTION_LINK, "getType", "()I")
                            whenEqual(type, int(HASHTAG)) { returnVoid() }
                        }
                    }
            }
        }
    }

private const val CAPTION_LINK = "com.ss.android.ugc.aweme.model.TextExtraStruct"
private const val HASHTAG = 1

// One for captions on videos, one for captions in comments and search results.
private val captionLinkTaps =
    methods("captionLinkTaps") {
        strings("hashtag_removal_video_tag_click")
        param(0, CAPTION_LINK)
        returns(Type.Void)
    }
