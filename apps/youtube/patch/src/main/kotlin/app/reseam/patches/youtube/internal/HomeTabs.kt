// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.internal

import app.reseam.patch.patch
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.youtube.navbuttons.bindings.HomeTabs

val homeTabsHook = patch {
    compatibleWith(YOUTUBE)
    dependsOn(bottomBarHook, pageTabsHook)

    execute { registerPageTabsHook(HomeTabs.arrange) }
}
