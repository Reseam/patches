// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.profile

import app.reseam.patch.Type
import app.reseam.patch.klass
import app.reseam.patch.method

private const val AWEME_PAGER_VM =
    "com.ss.android.ugc.profile.platform.framework.aweme.profile.widget.awemepager.AwemePagerVM"

/** Builds the Latest and Popular menu of a profile's posts. */
internal val sortMenu =
    method("sortMenu") {
        returns("android.view.View")
        params("android.content.Context", AWEME_PAGER_VM)
    }

private val latestChosen =
    method("latestChosen") {
        strings("upload_date")
        calls { name("setState") }
    }

/** Creates the state update that carries the sort a menu entry picks. */
internal val sortChoice =
    method("sortChoice") {
        calledBy(latestChosen)
        name("<init>")
        params(Type.Int, Type.Int)
    }

/** Runs the requests of profile pages, the posts list among them. */
internal val profileRequest =
    klass("com.ss.android.ugc.aweme.services.ProfileDependentComponentImpl")
        .method("apiExecuteGetJSONObject") { hasParam(Type.Int) }
