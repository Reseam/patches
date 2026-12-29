// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.timeline

import app.reseam.patch.Type
import app.reseam.patch.appEntry
import app.reseam.patch.before
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.enabledWhile
import app.reseam.patch.settings.section
import app.reseam.patches.x.XPatchStrings
import app.reseam.patches.x.core.X
import app.reseam.patches.x.core.XSettingsPages
import app.reseam.patches.x.core.xApi
import app.reseam.patches.x.core.xSettings
import app.reseam.patches.x.featureswitches.featureSwitchOverrides
import app.reseam.x.postfilters.bindings.PostFilters
import app.reseam.x.settings.TimelineSettings
import app.reseam.x.settings.XStrings

val hideMutedWords = patch(XPatchStrings.hideMutedWords) {
    description(XPatchStrings.hideMutedWordsDescription)
    compatibleWith(X)
    dependsOn(xApi, featureSwitchOverrides)
    settings(xSettings, section(XSettingsPages.Home, XStrings.sectionTimeline, TimelineSettings.hideMutedWords, TimelineSettings.readPhotoText))

    execute {
        enabledWhile(TimelineSettings.readPhotoText, TimelineSettings.hideMutedWords)
        appEntry { PostFilters.hideMutedWords(application) }
        keepLoadingPages(TimelineSettings.hideMutedWords)
        // It has no parameters when its coroutine goes on.
        loadNestedQuote.before {
            whenNotNull(param(2)) { PostFilters.expectNestedQuote(param(2).fieldOfType(Type.Long)) }
        }
        implementPhotoText()
    }
}

private val loadNestedQuote = method("loadNestedQuote") { strings("NestedQuoteLazyFetcher") }
