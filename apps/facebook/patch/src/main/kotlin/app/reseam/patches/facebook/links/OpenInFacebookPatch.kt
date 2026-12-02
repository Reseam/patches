// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.links

import app.reseam.facebook.links.bindings.OpenInFacebook
import app.reseam.patch.className
import app.reseam.patch.patch
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK

val openInFacebook = patch(FacebookPatchStrings.openInFacebook) {
    description(FacebookPatchStrings.openInFacebookDescription)
    compatibleWith(FACEBOOK)

    execute {
        val activity = className(OpenInFacebook.descriptor)
        // An empty affinity keeps it out of the task of the app sharing to it.
        manifest.addActivity(activity) {
            this["android:exported"] = "true"
            this["android:label"] = "Open in Facebook"
            this["android:theme"] = "@android:style/Theme.Translucent.NoTitleBar"
            this["android:taskAffinity"] = ""
            this["android:excludeFromRecents"] = "true"
        }
        manifest.addIntentFilter(activity, "android.intent.action.SEND", "android.intent.category.DEFAULT", "text/plain")
    }
}
