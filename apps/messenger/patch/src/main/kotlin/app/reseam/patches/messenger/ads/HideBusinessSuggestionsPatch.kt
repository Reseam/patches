// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.ads

import app.reseam.messenger.settings.AdSettings
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.pluginGates
import app.reseam.patches.messenger.core.signatureCheck

// Each suggestion feature has a composer watcher, a top sheet and a disclosure banner, each its own plugin.
private fun suggestionParts(feature: String, prefix: String) = listOf(
    "composerlifecyclewatcher.${prefix}ComposerLifecycleWatcher",
    "topsheetcontainer.${prefix}TopSheetContainerImplementation",
    "disclosure.${prefix}DisclosureBanner",
).map { "com.facebook.messaging.business.plugins.$feature.$it" }

val hideBusinessSuggestions = patch(MessengerPatchStrings.hideBusinessSuggestions) {
    description(MessengerPatchStrings.hideBusinessSuggestionsDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck)
    settings(messengerSettings, section(MessengerSettingsPages.Ads, MessengerStrings.sectionAds, AdSettings.hideReplySuggestions, AdSettings.hideTypingSuggestions))

    execute {
        gate(AdSettings.hideReplySuggestions) { suggestionParts("suggestedreply", "SuggestedReply").forEach { pluginGates(it).forEach { alwaysReturn(false) } } }
        gate(AdSettings.hideTypingSuggestions) { suggestionParts("suggestasyoutype", "SAYT").forEach { pluginGates(it).forEach { alwaysReturn(false) } } }
    }
}
