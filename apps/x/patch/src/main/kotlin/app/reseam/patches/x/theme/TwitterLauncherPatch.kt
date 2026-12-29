// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.theme

import app.reseam.patch.XmlElement
import app.reseam.patch.after
import app.reseam.patch.patch
import app.reseam.patches.bundle.LauncherAlias
import app.reseam.patches.bundle.addLauncherAliases
import app.reseam.patches.bundle.isLauncherFilter
import app.reseam.patches.x.XPatchStrings
import app.reseam.patches.x.core.MAIN_ACTIVITY
import app.reseam.patches.x.core.X
import app.reseam.patches.x.core.mainActivityOnCreate
import app.reseam.x.theme.bindings.XTheme

// Apart from the themes, which a mounted build then keeps: it can't change the manifest.
val twitterLauncher = patch(XPatchStrings.twitterLauncher) {
    description(XPatchStrings.twitterLauncherDescription)
    compatibleWith(X)
    dependsOn(themes)

    execute {
        // Only the launcher filter moves: the deep-link filters stay on the activity alone.
        addLauncherAliases(
            MAIN_ACTIVITY,
            MAIN_ACTIVITY,
            listOf(
                LauncherAlias(".reseam_x", label = "@string/APP_NAME", icon = "@mipmap/ic_launcher", enabled = true),
                LauncherAlias(".reseam_twitter", label = "@string/$TWITTER_NAME", icon = "@mipmap/$LAUNCHER_ICON", enabled = false),
            ),
            movesFilter = XmlElement::isLauncherFilter,
        )
        mainActivityOnCreate.after { XTheme.applyLauncherBranding(thisObject) }
    }
}
