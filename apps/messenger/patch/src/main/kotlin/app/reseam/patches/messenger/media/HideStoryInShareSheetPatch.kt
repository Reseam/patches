// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.media

import app.reseam.messenger.settings.MediaSettings
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.patch.after
import app.reseam.patch.dex.typeRef
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.IMMUTABLE_LIST
import app.reseam.patches.messenger.core.IMMUTABLE_LIST_BUILDER
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.emptyList
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.signatureCheck

val hideStoryInShareSheet = patch(MessengerPatchStrings.hideStoryInShareSheet) {
    description(MessengerPatchStrings.hideStoryInShareSheetDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck)
    settings(messengerSettings, section(MessengerSettingsPages.Media, MessengerStrings.sectionMedia, MediaSettings.hideStoryInShareSheet))

    execute {
        gate(MediaSettings.hideStoryInShareSheet) {
            storyRowSections.forEach { next { resultOf(IMMUTABLE_LIST) }.captureAs("rows").after { capture("rows").assign(emptyList()) } }
            storyRowAdd.skip()
        }
    }
}

// The Send to sheet's Your story row; its class keeps no name, its id does.
private val storyRow = method("storyRow") { strings("ADD_TO_STORY_ID"); name("getId") }

// Each Send to sheet composite builds its sections here; the ones with Your story wrap its row in a list of one.
private val storyRowSections = methods("shareSections") {
    strings("messaging.sharing.broadcastflow.mutation.loader.sectionsloader.BroadcastFlowSectionsLoaderInterfaceSpec", "addSectionModel")
    custom { instructions.any { it.typeRef == storyRow.owner } }
}.points { newInstance(storyRow.owner); then(within = 2) { invokeStatic { owner(IMMUTABLE_LIST); name("of") } } }

private val storyRowAdd = method("moreWaysToShare") {
    inClass(klass("com.facebook.messaging.sharing.broadcastflow.mutation.loader.plugins.sections.morewaystoshare.hoisted.BroadcastFlowHoistedMoreWaysToShareSectionsLoader"))
    custom { instructions.any { it.typeRef == storyRow.owner } }
}.point { newInstance(storyRow.owner) }.next { invokeVirtual { owner(IMMUTABLE_LIST_BUILDER); name("add") } }
