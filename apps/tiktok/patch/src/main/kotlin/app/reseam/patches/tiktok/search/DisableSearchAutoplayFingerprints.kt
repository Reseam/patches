// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.search

import app.reseam.patch.klass
import app.reseam.patch.method

// FragmentLifecycleStatus inherits isEnable from the base class every enable status shares.
internal val autoplayEnabled =
    klass(
            "com.ss.android.ugc.aweme.search.pages.result.autoplay.core.model.enablestatus.FragmentLifecycleStatus"
        )
        .method("isEnable", inherited = true)
