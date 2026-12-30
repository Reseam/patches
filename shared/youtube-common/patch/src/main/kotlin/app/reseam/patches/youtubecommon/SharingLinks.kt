// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-FileCopyrightText: 2026 ReVanced contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package app.reseam.patches.youtubecommon

import app.reseam.patch.ExtMethod
import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.points
import app.reseam.patch.settings.ToggleSetting
import app.reseam.patch.settings.gate
import app.reseam.youtube.links.bindings.SharingLinks

fun PatchRuntime.sanitizeSharedLinks(setting: ToggleSetting) =
    rewriteSharedLinks(setting, SharingLinks.sanitize, SharingLinks.sanitizeExtra)

fun PatchRuntime.turnSharedLinksIntoYouTubeLinks(setting: ToggleSetting) =
    rewriteSharedLinks(setting, SharingLinks.toYouTube, SharingLinks.extraToYouTube)

private fun PatchRuntime.rewriteSharedLinks(setting: ToggleSetting, rewrite: ExtMethod, rewriteExtra: ExtMethod) {
    val copies = shareSheetCopies.all
    check(copies.isNotEmpty()) { "No share copy text" }
    copies.forEach {
        gate(setting) {
            it.captureArgumentAs("shareUrl", 1, Type.CharSequence)
                .before {
                    capture("shareUrl").assign(rewrite(capture("shareUrl").cast(Type.String)))
                }
        }
    }
    val extras = shareToAppExtras.all + shareChooserExtras.all
    check(extras.isNotEmpty()) { "No share intent extras" }
    extras.forEach {
        gate(setting) {
            it.captureArgumentAs("key", 1, Type.String).captureArgumentAs("value", 2, Type.String)
                .before {
                    capture("value").assign(rewriteExtra(capture("key"), capture("value")))
                }
        }
    }
}

// The command dispatcher that copies text, including the share link, to the clipboard.
private val shareSheetCopyLink = method("shareSheetCopyLink") {
    strings("text/plain")
    returns(Type.Void)
    calls { name("newPlainText") }
}

// Two copy commands write the clipboard here, and share surfaces use either. ClipData's second
// argument is the copied text; non-YouTube text passes through the sanitizer unchanged.
private val shareSheetCopies = shareSheetCopyLink.points("share copy text") {
    invokeStatic { owner("android.content.ClipData"); name("newPlainText") }
}

private const val INTENT = "android.content.Intent"

// Sharing to an app copies the extras the share command lists into the outgoing intent; the link is
// the text extra. The share sheet's own app targets address the app by class name, and the system
// chooser path logs the share with its endpoint.
private val shareToAppExtras = methods("share to app extras") {
    paramCount(2)
    param(1, "java.util.Map")
    returns(Type.Void)
    calls { owner(INTENT); name("setClassName") }
    calls { owner(INTENT); name("putExtra"); params(Type.String, Type.String) }
}.points("share text extra") {
    invokeVirtual { owner(INTENT); name("putExtra"); params(Type.String, Type.String) }
}

private val shareChooserExtras = methods("share chooser extras") {
    strings("YTShare_Logging_Share_Intent_Endpoint_Byte_Array")
    calls { owner(INTENT); name("putExtra"); params(Type.String, Type.String) }
}.points("share text extra") {
    invokeVirtual { owner(INTENT); name("putExtra"); params(Type.String, Type.String) }
}
