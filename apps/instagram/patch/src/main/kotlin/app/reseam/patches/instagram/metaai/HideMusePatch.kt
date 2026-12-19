// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.metaai

import app.reseam.instagram.settings.MetaAiSettings
import app.reseam.patch.Type
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.instagram.InstagramPatchStrings
import app.reseam.patches.instagram.core.INSTAGRAM
import app.reseam.patches.instagram.core.InstagramSettingsPages
import app.reseam.patches.instagram.core.USER_SESSION
import app.reseam.patches.instagram.core.instagramSettings
import app.reseam.patches.instagram.core.signatureCheck

val hideMuse = patch(InstagramPatchStrings.hideMuse) {
    description(InstagramPatchStrings.hideMuseDescription)
    compatibleWith(INSTAGRAM)
    dependsOn(signatureCheck)
    settings(instagramSettings, section(InstagramSettingsPages.MetaAi, MetaAiSettings.hideMuse))

    execute {
        gate(MetaAiSettings.hideMuse) {
            museInAppGate.alwaysReturn(false)
            museDecision.before { lastParam.assign(bool(true)) }
            museProfileChip.alwaysReturnNull()
        }
    }
}

// Off turns Muse inside Instagram into what accounts without it see.
private val museInAppGate = method("museInAppGate") {
    inClass(klass("com.instagram.hatch.IgHatchSession\$Companion"))
    params(USER_SESSION, Type.Boolean)
    returns(Type.Boolean)
}

// Decides for each place that offers Muse (profile button, inbox, DM search, share sheet, search results).
private val museEntryDecision = method("museEntryDecision") {
    strings("shared_profile_cache_fresh", "registration_cache_fresh", "snapshot_cache_state")
    hasParam(USER_SESSION)
}

// The decision's last field is true when the place must not offer Muse.
private val museDecision get() = klass(museEntryDecision.returnType).method("<init>")

private val museProfileChip = method("museProfileChip") { strings("tap_muse_banner", "impression_muse_banner") }
