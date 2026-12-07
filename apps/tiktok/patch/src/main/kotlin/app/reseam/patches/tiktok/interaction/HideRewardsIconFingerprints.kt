// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.interaction

import app.reseam.patch.klass
import app.reseam.patch.method

private const val PENDANT = "com.bytedance.touchpoint.core.pendant"

// The floating icons attach to the feed through these; without a container none shows.
internal val pendantAttaches =
    listOf("BaseTouchPointManager", "manager.BasePendantManager").map { manager ->
        method("pendantAttach$manager") {
            inClass(klass("$PENDANT.$manager"))
            params("android.view.ViewGroup", "androidx.lifecycle.LifecycleOwner")
        }
    }
