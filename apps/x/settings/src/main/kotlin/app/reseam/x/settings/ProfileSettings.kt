// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.text
import app.reseam.patch.settings.toggle

object ProfileSettings : SettingsGroup(XStrings, X_KEYS) {
    val hideRepliesTab by toggle(default = false, icon = Vector.lucide("message-circle-off"))
    val hideHighlightsTab by toggle(default = false, icon = Vector.lucide("star-off"))
    val hideArticlesTab by toggle(default = false, icon = Vector.lucide("newspaper"))
    val hideMediaTab by toggle(default = false, icon = Vector.lucide("image-off"))
    val hideRepostsTab by toggle(default = false, icon = Vector.lucide("repeat-2"))
    val hideAffiliatesTab by toggle(default = false, icon = Vector.lucide("building"))
    val hideSubscriptionsTab by toggle(default = false, icon = Vector.lucide("hand-coins"))
    val hideExtraFollowerTabs by toggle(default = false, icon = Vector.lucide("users"))
    val allPostsTab by toggle(default = false, icon = Vector.lucide("layers"))
    val openOnAllPosts by toggle(default = false, icon = Vector.lucide("layers-2"))
    val showLikesCount by toggle(default = false, icon = Vector.lucide("heart"))
    val hideLikesTab by toggle(default = false, icon = Vector.lucide("heart-off"))
    val bookmarkFolders by toggle(default = false, icon = Vector.lucide("folder"))
    val savedBookmarkFolders by text(default = "")

    val allMediaTab by toggle(default = true, icon = Vector.lucide("images"))
    val fullSizeVideos by toggle(default = true, icon = Vector.lucide("maximize-2"))
    val hideMediaReplies by toggle(default = false, icon = Vector.lucide("message-circle-off"))
    val hideOwnMediaReplies by toggle(default = false, icon = Vector.lucide("messages-square"))
    val hideMediaGifs by toggle(default = false, icon = Vector.lucide("image-off"))
    val playProfileVideos by toggle(default = true, icon = Vector.lucide("list-video"))
    val mediaFilterButtons by toggle(default = true, icon = Vector.lucide("ellipsis"))
    val hideProfileTopBar by toggle(default = false, icon = Vector.lucide("panel-top-close"))
    val hideProfileTabs by toggle(default = false, icon = Vector.lucide("panel-top"))
    val selectBioText by toggle(default = false, icon = Vector.lucide("text-cursor-input"))

    val defaultMediaTab by
        choice(
            default = "off",
            choices =
                listOf(
                    Choice("photos", XStrings.defaultMediaTabPhotos),
                    Choice("videos", XStrings.defaultMediaTabVideos),
                    Choice("off", XStrings.defaultMediaTabOff),
                ),
            icon = Vector.lucide("images"),
        )
}
