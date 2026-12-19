// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.media.download

import app.reseam.instagram.comments.bindings.DownloadCommentClick
import app.reseam.instagram.download.bindings.CommentDownloads
import app.reseam.instagram.download.bindings.CommentMedia
import app.reseam.instagram.refs.bindings.User
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.appEntry
import app.reseam.patch.dex.Opcode
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patches.instagram.InstagramPatchStrings
import app.reseam.patches.instagram.comments.addCommentMenuItem
import app.reseam.patches.instagram.comments.commentMenu
import app.reseam.patches.instagram.comments.commentModel
import app.reseam.patches.instagram.comments.menuAction
import app.reseam.patches.instagram.core.INSTAGRAM
import app.reseam.patches.instagram.core.mediaModel
import app.reseam.patches.instagram.core.userModel
import app.reseam.patches.instagram.refs.mediaRefs
import app.reseam.patches.instagram.refs.userRefs

val downloadCommentMedia = patch(InstagramPatchStrings.downloadCommentMedia) {
    description(InstagramPatchStrings.downloadCommentMediaDescription)
    compatibleWith(INSTAGRAM)
    dependsOn(mediaRefs, userRefs, downloadMedia)

    execute {
        val save = menuAction("instagram_download_outline_24")

        appEntry { CommentDownloads.init(application) }
        DownloadCommentClick.invoke.implement {
            CommentDownloads.download(thisObject.fieldOfType(Type.Object))
            returnNull()
        }
        commentMenu.after {
            val comment = capture("comment")
            whenTrue(CommentDownloads.hasMedia(comment)) {
                addCommentMenuItem(save, newInstance(DownloadCommentClick.descriptor, "(${Type.Object})V", comment))
            }
        }
        CommentMedia.photo.implement {
            val photo = param(0).cast(commentModel).fieldOfType(commentPhoto.owner)
            whenNotNull(photo) { returnValue(photo.fieldOfType(mediaModel.descriptor)) }
            returnNull()
        }
        CommentMedia.gifUrl.implement {
            val gif = param(0).cast(commentModel).fieldOfType(commentGifUrl.owner)
            whenNotNull(gif) { returnValue(gif.field(commentGifUrl)) }
            returnNull()
        }
        CommentMedia.author.implement {
            returnValue(User.username(param(0).cast(commentModel).fieldOfType(userModel.descriptor)))
        }
    }
}

private val commentMapper = method("commentMapper") { strings("photo_comment_child_missing_overlay_info") }

private val commentPhoto = commentMapper
    .point { invokeDirect { name("<init>"); hasParam("com.instagram.common.gallery.Medium") } }
    .callee("commentPhoto")

// The URL is stored right after the width and height.
private val commentGifUrl = method("commentGifMapper") { calledBy(commentMapper); literals("gif_media_id".hashCode().toLong()) }
    .point {
        opcode(Opcode.IPUT)
        then { opcode(Opcode.IPUT) }
        then { opcode(Opcode.IPUT_OBJECT) }
    }
    .field("commentGifUrl")
