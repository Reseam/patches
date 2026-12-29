// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubecommon

import app.reseam.patch.PatchRuntime
import app.reseam.patch.before
import app.reseam.patch.method
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.skipWhen

private const val INTENT = "android.content.Intent"
private const val INSTAGRAM = "com.instagram.android"
private const val ADD_TO_STORY = "com.instagram.share.ADD_TO_STORY"

/** Shares to the story of any installed Instagram, whatever its package name. Android asks which one when there are several. */
fun PatchRuntime.shareStoriesToAnyInstagram() {
    manifest.edit {
        val shareToStory = createElement("intent").apply {
            appendChild(createElement("action").apply { this["android:name"] = ADD_TO_STORY })
            appendChild(createElement("data").apply { this["android:mimeType"] = "image/*" })
        }
        findByTag("queries").first().appendChild(shareToStory)
    }
    // Only newer versions name the package.
    pinnedPackage.forEach { skipWhen { bool(true) } }
    stickerAdded.before {
        val clip = callStatic(
            "android.content.ClipData",
            "newRawUri",
            "(Ljava/lang/CharSequence;Landroid/net/Uri;)Landroid/content/ClipData;",
            nullObject,
            capture("sticker").cast("android.net.Uri"),
        )
        capture("share").callVirtual(INTENT, "setClipData", "(Landroid/content/ClipData;)V", clip)
    }
    // The clip carries the permission to whichever Instagram opens.
    instagramGrant.skipWhen { bool(true) }
}

private val pinnedPackage = method("instagramStoryShare") { strings(ADD_TO_STORY); returns(INTENT) }
    .points("pinned Instagram package") { invokeVirtual { owner(INTENT); name("setPackage") } }

private val stickerStoryShare = method("instagramStickerStoryShare") { strings("interactive_asset_uri", INSTAGRAM) }

private val stickerAdded = stickerStoryShare
    .point("storySticker") { string("interactive_asset_uri") }
    .next { invokeVirtual { owner(INTENT); name("putExtra") } }
    .captureArgumentAs("share", 0)
    .captureArgumentAs("sticker", 2)

private val instagramGrant = stickerStoryShare.point("instagramGrant") { invokeVirtual { name("grantUriPermission") } }
