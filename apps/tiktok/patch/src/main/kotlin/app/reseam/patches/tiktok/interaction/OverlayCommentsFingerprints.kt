// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.interaction

import app.reseam.patch.Type
import app.reseam.patch.klass
import app.reseam.patch.method

// Whether the video shrinks above the open comments, from the "video_shrink_by_comment"
// experiment. Feed cells add their shrink component and the comment sheet its height listener
// only when it is true. Both reach it through the CommentService interface, and the experiment
// value comes from a separate holder class, so its declaration is the clearest anchor: it is the
// service's only method taking two ints (the feed height and the screen orientation) and
// returning a boolean.
internal val videoShrinksForComments =
    method("videoShrinksForComments") {
        inClass(klass("com.ss.android.ugc.aweme.comment.service.CommentServiceImpl"))
        params(Type.Int, Type.Int)
        returns(Type.Boolean)
    }
