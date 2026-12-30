// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.interaction

import app.reseam.patch.PointMatch
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.points
import app.reseam.patch.settings.ToggleSetting
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.tiktok.TikTokPatchStrings
import app.reseam.patches.tiktok.core.TIKTOK
import app.reseam.patches.tiktok.core.TikTokSettingsPages
import app.reseam.patches.tiktok.core.hide
import app.reseam.patches.tiktok.core.tiktokSettings
import app.reseam.tiktok.settings.InterfaceSettings
import app.reseam.tiktok.settings.TikTokStrings

private const val FEED = "com.ss.android.ugc.aweme.feed"
private const val SOUND_DISC = "$FEED.assem.music.VideoMusicCoverAssem"

private val BUTTONS: Map<ToggleSetting, String> =
    mapOf(
        InterfaceSettings.hideAuthorPicture to "$FEED.assem.avatar.FeedAvatarAssemWrap",
        InterfaceSettings.hideCommentButton to COMMENT_BUTTON,
        InterfaceSettings.hideSaveButton to SAVE_BUTTON,
        InterfaceSettings.hideShareButton to "$FEED.assem.share.VideoShareAssem",
    )

val hideVideoButtons =
    patch(TikTokPatchStrings.hideVideoButtons) {
        description(TikTokPatchStrings.hideVideoButtonsDescription)
        compatibleWith(TIKTOK)
        settings(
            tiktokSettings,
            section(
                TikTokSettingsPages.Video,
                TikTokStrings.sectionVideoButtons,
                InterfaceSettings.hideLikeButton,
                *BUTTONS.keys.toTypedArray(),
                InterfaceSettings.hideSoundDisc,
            ),
        )

        execute {
            // Double-tap likes go through this button, so it stays in the column without its content.
            gate(InterfaceSettings.hideLikeButton) { likeButtonCreated.after { hide(param(0)) } }
            BUTTONS.forEach { (toggle, button) ->
                gate(toggle) { addsToColumn { newInstance(button) }.forEach { skip() } }
            }
            gate(InterfaceSettings.hideSoundDisc) {
                addsToColumn { resultOf(SOUND_DISC) }.forEach { skip() }
            }
        }
    }

private val likeButtonCreated = klass(LIKE_BUTTON).method("onViewCreated")

private val buildColumn =
    klass("com.ss.android.ugc.feed.platform.cell.interact.right.InteractRightAreaComponent")
        .method("onViewCreated")

private fun addsToColumn(button: PointMatch.() -> Unit) =
    buildColumn
        .points("addsToColumn") {
            invokeVirtual {
                owner("java.util.ArrayList")
                name("add")
            }
            argument(1, button)
        }
        .also { check(it.all.isNotEmpty()) { "A video button is not added to the column" } }
