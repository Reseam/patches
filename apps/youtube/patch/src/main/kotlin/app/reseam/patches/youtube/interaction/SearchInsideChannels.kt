// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.interaction

import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.redirectTo
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.youtube.YouTubePatchStrings
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.patches.youtube.internal.browsePageHook
import app.reseam.patches.youtube.internal.browsePageShown
import app.reseam.patches.youtube.internal.navigationBarHook
import app.reseam.patches.youtubecommon.lithoFilter
import app.reseam.patches.youtubecommon.registerLithoFilter
import app.reseam.youtube.hidelayout.bindings.ChannelSearch
import app.reseam.youtube.hidelayout.bindings.ChannelSearchFilter
import app.reseam.youtube.settings.ChannelSettings
import app.reseam.youtube.settings.YouTubeStrings

val searchInsideChannels = patch(YouTubePatchStrings.searchInsideChannels) {
    description(YouTubePatchStrings.searchInsideChannelsDescription)
    compatibleWith(YOUTUBE)
    dependsOn(lithoFilter, browsePageHook, navigationBarHook)
    settings(youTubeSettings, section(YouTubeSettingsPages.Channel, YouTubeStrings.sectionChannel, ChannelSettings.searchInsideChannels))

    execute {
        gate(ChannelSettings.searchInsideChannels) { browsePageShown.before { ChannelSearch.pageShown() } }
        searchFieldText.redirectTo(ChannelSearch.setQuery)
        registerLithoFilter(ChannelSearchFilter)
    }
}

// Opening search fills the field with the query it was opened for, empty for a new search.
private val searchFieldText = method("searchView") {
    params("android.view.LayoutInflater", "android.view.ViewGroup", "android.os.Bundle")
    returns(Type.View)
    calls { owner("android.widget.EditText"); name("setPrivateImeOptions") }
}.point("searchFieldText") {
    invokeVirtual { owner("android.widget.EditText"); name("setText"); params(Type.CharSequence) }
}
