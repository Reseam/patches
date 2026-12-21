// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-FileCopyrightText: 2026 ReVanced contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package app.reseam.patches.youtube.layout

import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.methods
import app.reseam.patch.points
import app.reseam.patch.settings.section
import app.reseam.patches.youtube.YouTubePatchStrings
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.youtube.misc.bindings.StartPage
import app.reseam.youtube.settings.AppearanceSettings
import app.reseam.youtube.settings.YouTubeStrings

private val paneDescriptor = klass("paneDescriptor") { strings("PaneDescriptor for ") }

val changeStartPage = patch(YouTubePatchStrings.changeStartPage) {
    description(YouTubePatchStrings.changeStartPageDescription)
    compatibleWith(YOUTUBE)
    settings(
        youTubeSettings,
        section(YouTubeSettingsPages.Appearance, YouTubeStrings.sectionStartPage, AppearanceSettings.changeStartPage, AppearanceSettings.changeStartPageAlways),
    )

    execute {
        homeBrowseId.after { capture("browseId").assign(StartPage.overrideBrowseId(capture("browseId"))) }
        // Shorts and Search have no browse id of their own, so they are reached by intent action.
        launchIntent.before { StartPage.overrideIntentAction(param(0)) }
    }
}

// The home pane hands the default browse id to the browse command builder; another pane only stores it.
private val homeBrowseId = methods("paneDescriptorsWithHome") {
    strings("FEwhat_to_watch")
    returns(paneDescriptor.descriptor)
}.points { string("FEwhat_to_watch"); then { invokeStatic { params(Type.String) } } }
    .single()
    .previous { string("FEwhat_to_watch") }
    .captureAs("browseId", Type.String)

// The activity records that it handled the launch intent, so this is where the intent still is.
val launchIntent = method("launchIntent") {
    strings("has_handled_intent")
    params("android.content.Intent")
}
