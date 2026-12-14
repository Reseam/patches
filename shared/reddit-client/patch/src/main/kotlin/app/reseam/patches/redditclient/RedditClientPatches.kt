// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.redditclient

import app.reseam.patch.CompatiblePackage
import app.reseam.patch.PatchRuntime
import app.reseam.patch.ReseamPatch
import app.reseam.patch.patch
import app.reseam.patch.settings.StringRef
import app.reseam.patches.redditclient.RedditClientPatchStrings as Strings

fun fixCommentsAndGalleriesFor(app: CompatiblePackage, spoofClient: ReseamPatch, hooks: PatchRuntime.() -> Unit) =
    clientPatch(Strings.fixCommentsAndGalleries, Strings.fixCommentsAndGalleriesDescription, app, hooks, spoofClient)

fun fixShareLinksFor(app: CompatiblePackage, spoofClient: ReseamPatch, hooks: PatchRuntime.() -> Unit) =
    clientPatch(Strings.fixShareLinks, Strings.fixShareLinksDescription, app, hooks, spoofClient)

fun fixRedgifsFor(app: CompatiblePackage, hooks: PatchRuntime.() -> Unit) =
    clientPatch(Strings.fixRedgifs, Strings.fixRedgifsDescription, app, hooks)

fun fixImgurFor(app: CompatiblePackage, hooks: PatchRuntime.() -> Unit) =
    clientPatch(Strings.fixImgur, Strings.fixImgurDescription, app, hooks)

fun fixThumbnailsFor(app: CompatiblePackage, hooks: PatchRuntime.() -> Unit) =
    clientPatch(Strings.fixThumbnails, Strings.fixThumbnailsDescription, app, hooks)

fun fixVideoDownloadsFor(app: CompatiblePackage, hooks: PatchRuntime.() -> Unit) =
    clientPatch(Strings.fixVideoDownloads, Strings.fixVideoDownloadsDescription, app, hooks)

fun hideShutdownNoticeFor(app: CompatiblePackage, hooks: PatchRuntime.() -> Unit) =
    clientPatch(Strings.hideShutdownNotice, Strings.hideShutdownNoticeDescription, app, hooks)

fun hideAdsFor(app: CompatiblePackage, hooks: PatchRuntime.() -> Unit) =
    clientPatch(Strings.hideAds, Strings.hideAdsDescription, app, hooks)

fun hideRandomFeedsFor(app: CompatiblePackage, hooks: PatchRuntime.() -> Unit) =
    clientPatch(Strings.hideRandomFeeds, Strings.hideRandomFeedsDescription, app, hooks)

private fun clientPatch(
    name: StringRef,
    description: StringRef,
    app: CompatiblePackage,
    hooks: PatchRuntime.() -> Unit,
    vararg dependencies: ReseamPatch,
): ReseamPatch =
    patch(name) {
        description(description)
        compatibleWith(app)
        dependsOn(*dependencies)
        execute(hooks)
    }
