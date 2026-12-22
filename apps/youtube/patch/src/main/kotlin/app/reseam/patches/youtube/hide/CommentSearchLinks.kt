// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.hide

import app.reseam.patch.PatchRuntime
import app.reseam.patch.after
import app.reseam.patch.method
import app.reseam.patch.settings.gate
import app.reseam.youtube.hidelayout.bindings.CommentSearchLinks
import app.reseam.youtube.settings.CommentsSettings

// Comments arrive beside the page as entities, which the app stores and its templates read.
internal fun PatchRuntime.removeCommentSearchLinks() {
    gate(CommentsSettings.removeCommentsSearchLinks) {
        entityPayload.after { returnValue(CommentSearchLinks.withoutSearchLinks(result)) }
    }
}

private val entityPayload = method("entity payload") {
    strings("There can be only one field in EntityMutationPayload")
    returns("[B")
}
