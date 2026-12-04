// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.redditclient

import app.reseam.patch.CodeScope
import app.reseam.patch.MethodTarget
import app.reseam.patch.PatchRuntime
import app.reseam.patch.ValueRef
import app.reseam.patch.before
import app.reseam.redditclient.bindings.ShareLinks

/** For an app whose [opener] takes a context and a link first: share links are resolved before it opens them. */
fun PatchRuntime.openLinksThrough(opener: MethodTarget, vararg moreArguments: CodeScope.() -> ValueRef) {
    ShareLinks.openLink.implement {
        call(opener, param(0), param(1), *moreArguments.map { it() }.toTypedArray())
        returnVoid()
    }
    opener.before {
        whenTrue(ShareLinks.isShareLink(param(1))) {
            ShareLinks.openResolved(param(0), param(1))
            returnTrue()
        }
    }
}

fun PatchRuntime.openLinksIn(activity: String) {
    ShareLinks.openLink.implement {
        ShareLinks.openActivity(param(0), param(1), string(activity))
        returnVoid()
    }
}
