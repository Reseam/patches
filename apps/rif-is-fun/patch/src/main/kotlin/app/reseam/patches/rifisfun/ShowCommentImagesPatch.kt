// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.rifisfun

import app.reseam.patch.after
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.rifisfun.commentimages.bindings.CommentImages

private const val COMMENT = "com.andrewshu.android.reddit.things.objects.CommentThing"

val showCommentImages = patch(RifPatchStrings.showCommentImages) {
    description(RifPatchStrings.showCommentImagesDescription)
    compatibleWith(RIF_IS_FUN)

    execute {
        commentViews.forEach {
            point { invokeVirtual { owner(COMMENT); name("getBody") } }
                .next { invokeVirtual { owner("android.widget.TextView"); name("setText") } }
                .captureArgumentAs("body", 0)
                .after { CommentImages.show(capture("body")) }
        }
    }
}

// The comment list and the cards of a user's comments.
private val commentViews = methods("commentViews") {
    calls { owner(COMMENT); name("getBody") }
    hasParam(COMMENT)
    hasParam("androidx.fragment.app.Fragment")
}
