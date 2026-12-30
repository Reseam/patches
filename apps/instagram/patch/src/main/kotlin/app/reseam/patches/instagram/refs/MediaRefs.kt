// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.refs

import app.reseam.instagram.refs.bindings.Media
import app.reseam.patch.Type
import app.reseam.patch.patch
import app.reseam.patches.instagram.core.EXTENDED_IMAGE_URL
import app.reseam.patches.instagram.core.IMAGE_INFO
import app.reseam.patches.instagram.core.INSTAGRAM
import app.reseam.patches.instagram.core.VIDEO_VERSION_INTF
import app.reseam.patches.instagram.core.mediaField
import app.reseam.patches.instagram.core.signatureCheck
import app.reseam.patches.instagram.internal.InstagramMediaGraph

val mediaRefs = patch {
    compatibleWith(INSTAGRAM)
    dependsOn(signatureCheck)

    execute {
        Media.imageCandidates.implement {
            returnValue(InstagramMediaGraph.imageInfo.member("candidates", mediaField(param(0), "image_versions2").cast(IMAGE_INFO)))
        }
        Media.imageCandidateUrl.implement {
            returnValue(param(0).cast(EXTENDED_IMAGE_URL).callVirtual(EXTENDED_IMAGE_URL, "getUrl", "()Ljava/lang/String;"))
        }
        Media.videoVersions.implement { returnValue(mediaField(param(0), "video_versions").cast(Type.List)) }
        Media.videoVersionUrl.implement {
            returnValue(param(0).cast(VIDEO_VERSION_INTF).callInterface(VIDEO_VERSION_INTF, "getUrl", "()Ljava/lang/String;"))
        }
        Media.children.implement { returnValue(mediaField(param(0), "carousel_media").cast(Type.List)) }
        Media.mediaId.implement { returnValue(mediaField(param(0), "id").cast(Type.String)) }
    }
}
