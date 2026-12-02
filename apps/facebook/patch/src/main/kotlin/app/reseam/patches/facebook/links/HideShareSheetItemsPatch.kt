// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.links

import app.reseam.facebook.links.bindings.ShareSheet
import app.reseam.facebook.settings.FacebookStrings
import app.reseam.facebook.settings.ShareSheetSettings
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FB_USER_SESSION
import app.reseam.patches.facebook.core.FacebookSettingsPages
import app.reseam.patches.facebook.core.IMMUTABLE_LIST
import app.reseam.patches.facebook.core.facebookSettings
import app.reseam.patches.facebook.core.signatureCheck

val hideShareSheetItems = patch(FacebookPatchStrings.hideShareSheetItems) {
    description(FacebookPatchStrings.hideShareSheetItemsDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck)
    settings(
        facebookSettings,
        with(ShareSheetSettings) {
            section(
                FacebookSettingsPages.Sharing,
                FacebookStrings.sectionShareSheet,
                hideCopyLink, hideAddToStory, hideGroups, hideSuggestedPeople, hideMessenger, hideWhatsApp,
                hideInstagram, hideThreads, hideOtherApps, hideMetaAi, hideRemix, hideWatchTogether,
            )
        },
    )

    execute {
        shareSheetItems.after { returnValue(ShareSheet.items(result)) }
    }
}

// The enum builds its constants through a factory, so they are found by their names.
private val shareItem = klass("shareItem") { strings("com.imo.android.imous") }

// Decides which items a share sheet gets and in what order.
private val shareSheetItems = method("shareSheetItems") {
    returns(IMMUTABLE_LIST)
    hasParam(Type.Context)
    hasParam(FB_USER_SESSION)
    accesses { type(shareItem.descriptor) }
}
