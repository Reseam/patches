// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.links

import app.reseam.patch.Type
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.method
import app.reseam.patch.point

private const val SHARE_PACKAGE = "com.ss.android.ugc.aweme.share.base.model.BaseSharePackage"
private const val SHARE_SERVICE = "com.ss.android.ugc.aweme.share.ShareExtService"

// Of the two methods with the share link builder's signature, only the builder itself asks the
// share service for the link.
internal val shareLink =
    method("shareLink") {
        params(Type.String, Type.String, Type.String, Type.Int, SHARE_PACKAGE)
        calls { owner(SHARE_SERVICE) }
    }

// Returns a cached short link from an earlier share, otherwise the builder's link.
internal val cachedShareLink =
    method("cachedShareLink") {
        params(Type.String, Type.String, Type.String, Type.Int, SHARE_PACKAGE)
        calls(shareLink)
    }

// Adds the tracking parameters to a share link; the share link builder and its task both call it.
private val trackedShareLink =
    method("trackedShareLink") {
        strings("utm_campaign", "client_share", "share_link_id")
    }

// Of the static methods that add the tracking parameters, the share link builder returns the link,
// and only its task variant returns a task that delivers it.
internal val shareLinkTask =
    method("shareLinkTask") {
        flags(AccessFlags.STATIC)
        calls(trackedShareLink)
        custom { returnType != Type.String }
    }

// The task is a static default-arguments bridge: its receiver comes first, then the tracking
// builder's arguments in their order, the link second.
internal const val SHARE_LINK_TASK_LINK = 2

// The task's first check delivers the link as given, before parameters and shortening. Its plain
// path wraps the link in an obfuscated app task that nothing else creates, so this call's result is
// changed instead of the task's return value. The check reads a flag that much other code shares.
internal val shareLinkTaskPlainCheck =
    shareLinkTask
        .point {
            invokeStatic {
                params()
                returns(Type.Boolean)
            }
        }.next { resultOf(Type.Boolean) }
