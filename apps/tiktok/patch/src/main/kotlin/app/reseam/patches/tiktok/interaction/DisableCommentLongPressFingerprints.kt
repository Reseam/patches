// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.interaction

import app.reseam.patch.Type
import app.reseam.patch.klass
import app.reseam.patch.method

private val videoCommentAssem =
    klass("com.ss.android.ugc.aweme.feed.assem.videocomment.VideoCommentAssem")

// Both the long-click listener and the timed touch listener TikTok uses instead call this to open
// the emoji options.
internal val commentLongPress =
    method("commentLongPress") {
        inClass(videoCommentAssem)
        strings("video_comment_button_long_click")
    }

internal val commentLongClick =
    method("commentLongClick") {
        name("onLongClick")
        calls(commentLongPress)
    }

// The feed skips its hold-to-speed-up while a touch is inside this area; the Like button's
// equivalent reports no area once its long press is off.
internal val commentLongPressArea =
    method("commentLongPressArea") {
        inClass(videoCommentAssem)
        params(Type.Float, Type.Float)
        returns(Type.Boolean)
    }
