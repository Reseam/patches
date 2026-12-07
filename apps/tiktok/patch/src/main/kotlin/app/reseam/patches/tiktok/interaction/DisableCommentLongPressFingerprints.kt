// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.interaction

import app.reseam.patch.klass
import app.reseam.patch.method

// Both the long-click listener and the timed touch listener TikTok uses instead call this to open
// the emoji options.
internal val commentLongPress =
    method("commentLongPress") {
        inClass(klass("com.ss.android.ugc.aweme.feed.assem.videocomment.VideoCommentAssem"))
        strings("video_comment_button_long_click")
    }
